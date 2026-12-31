package com.github.synnerz.devonian.api.dungeon

import com.github.synnerz.devonian.Devonian
import com.github.synnerz.devonian.api.ChatUtils
import com.github.synnerz.devonian.api.Location
import com.github.synnerz.devonian.api.Party
import com.github.synnerz.devonian.api.WorldUtils
import com.github.synnerz.devonian.api.dungeon.mapEnums.CheckmarkTypes
import com.github.synnerz.devonian.api.dungeon.mapEnums.DoorTypes
import com.github.synnerz.devonian.api.dungeon.mapEnums.RoomTypes
import com.github.synnerz.devonian.api.events.ActionbarEvent
import com.github.synnerz.devonian.api.events.EventBus
import com.github.synnerz.devonian.api.events.TickEvent
import com.github.synnerz.devonian.commands.DevonianCommand
import com.github.synnerz.devonian.features.WebsocketClient
import com.github.synnerz.devonian.features.dungeons.map.DungeonMap
import com.google.gson.Gson
import net.minecraft.tags.FluidTags
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.SlabBlock
import net.minecraft.world.level.block.state.BlockState

@Suppress("MemberVisibilityCanBePrivate")
object DungeonScanner {
    data class RoomData(
        val name: String,
        val type: String,
        val secrets: Int,
        val cores: List<Int>,
        val trappedChests: Int,
        val roomID: Int,
        val clear: String?,
        val crypts: Int,
        val clearScore: Int?,
        val secretScore: Int?,
        val shape: String
    ) {
        override fun toString(): String {
            return "RoomData[name=\"$name\", type=\"$type\", secrets=\"$secrets\"," +
            " cores=\"$cores\", roomId=\"$roomID\"" +
            ", clear=\"$clear\", crypts=\"$crypts\", clearScore=\"$clearScore\"," +
            " secretScore=\"$secretScore\", shape=\"$shape\"]"
        }
    }

    val roomsData = Gson().fromJson(
        this::class.java.getResourceAsStream("/assets/devonian/dungeons/rooms.json")
            ?.bufferedReader()
            .use { it?.readText() },
        Array<RoomData>::class.java
    ).toList()

    var lastIdx: Int? = null
    var currentRoom: DungeonRoom? = null
    var rooms = MutableList<DungeonRoom?>(36) { null }
    var doors = MutableList<DungeonDoor?>(60) { null }
    var availablePos = findAvailablePos()
    private var worldChangeCooldown = 20
    private var foundEntrance = 20
    private var wasInEntrance = false

    private val secretRegex = "\\b(\\d+)/(\\d+) Secrets".toRegex()
    private val roomSecretsRegex = "^RoomSecrets\\[(\\d+)/(\\d+), (\\d+)]$".toRegex()

    private fun findAvailablePos(): MutableList<WorldComponentPosition> {
        val pos = mutableListOf<WorldComponentPosition>()

        for (z in 0 .. 10) {
            for (x in 0 .. 10) {
                if (x % 2 != 0 && z % 2 != 0) continue

                pos.add(ComponentPosition(x, z).withWorld())
            }
        }

        return pos
    }

    fun getHighestY(x: Int, z: Int): Int {
        WorldUtils.world ?: return -1
        var height = 0

        for (idx in 256 downTo 0) {
            val blockState = WorldUtils.getBlockState(x, idx, z)
            val block = blockState?.block ?: continue

            if (blockState.isAir || block == Blocks.GOLD_BLOCK) continue

            height = idx
            break
        }

        return height
    }

    private fun getLegacyId(blockState: BlockState, debug: Boolean = false): Int? {
        val block = blockState.block
        var registryName = WorldUtils.registryName(block)
        val fluidState = blockState.fluidState
        if (!fluidState.isEmpty) {
            if (fluidState.`is`(FluidTags.WATER))
                return if (fluidState.isSource) 9 else 8
            if (fluidState.`is`(FluidTags.LAVA))
                return if (fluidState.isSource) 11 else 10
        }

        if (block is SlabBlock)
            registryName += "[type=${blockState.getValue(SlabBlock.TYPE).name.lowercase()}]"
        val result = LegacyRegistry.BLOCKS[registryName]

        // TODO: either remove or make it part of debug tools
        if (result == null) println("Devonian\$DungeonScanner[state=\"Could not find registry\", name=\"$registryName\"]")
        if (debug) println("Devonian\$DebugScanner[registry=\"$registryName\"]")

        return result
    }

    @JvmOverloads
    fun hashCeil(x: Int, z: Int, debug: Boolean = false): Int {
        var str = ""

        for (idx in 140 downTo 12) {
            val blockState = WorldUtils.getBlockState(x, idx, z) ?: continue
            val block = blockState.block
            val blockId = getLegacyId(blockState, debug) ?: continue
            if (block == Blocks.IRON_BARS || block == Blocks.CHEST) {
                str += "0"
                continue
            }
            str += blockId
        }

        return str.hashCode()
    }

    private fun checkDoorState() {
        for (door in doors) {
            if (door == null || door.opened) continue

            door.check()
        }
    }

    private fun checkRoomState() {
        for (room in rooms) {
            if (room == null) continue
            if (room.rotation != -1) continue

            room.findRotation()
        }
    }

    init {
        rooms.fill(null)
        doors.fill(null)

        EventBus.on<TickEvent> {
            if (--worldChangeCooldown >= 0) return@on
            if (Dungeons.inBoss.value) return@on
            val player = Devonian.minecraft.player ?: return@on
            if (!WorldUtils.isChunkLoaded(player.x, player.z)) return@on
            val comp = WorldPosition(player.x.toInt(), player.z.toInt()).toComponent()
            if (!comp.isInBounds()) return@on
            val jdx = comp.getRoomIdx()

            if (jdx !in 0..35) return@on

            var updateMap = scan()

            val newRoom = rooms[jdx]
            if (!wasInEntrance) {
                if (newRoom?.type == RoomTypes.ENTRANCE) wasInEntrance = true
                else if (foundEntrance > 0) return@on
            }

            checkRoomState()
            checkDoorState()

            // Will trigger for each component of the room
            // perhaps hold the current room's name and match
            // it with that, so we can be sure it's not the same room
            if (lastIdx != null && lastIdx != jdx)
                DungeonEvent.RoomLeave(currentRoom, lastIdx!!).post()

            val room = rooms[jdx]
            currentRoom = room
            if (room != null) {
                if (!room.clientExplored && !room.explored) {
                    if (room.roomID != null && !Dungeons.foundRoomsAdded.contains(room.roomID!!)) {
                        Dungeons.totalRoomSecrets.value += room.totalSecrets
                        Dungeons.foundRoomsAdded.add(room.roomID!!)
                    }
                    room.clientExplored = true
                    room.explored = true
                    room.lastClient = EventBus.serverTicks(true) + 10
                    updateMap = true
                }
                if (room.checkmark == CheckmarkTypes.UNEXPLORED) {
                    DungeonEvent.RoomUpdateEvent(
                        room,
                        room.checkmark,
                        CheckmarkTypes.NONE,
                        true
                    ).post()
                    room.checkmark = CheckmarkTypes.NONE
                    updateMap = true
                }
            }

            if (updateMap) DungeonMap.redrawMap(rooms.toList(), doors.toList())

            Dungeons.inBloodRush.value = room?.doors?.any { it.type == DoorTypes.WITHER || it.type == DoorTypes.BLOOD } ?: false

            if (lastIdx == jdx) return@on
            lastIdx = jdx
            if (currentRoom != null) {
                DungeonEvent.RoomEnter(currentRoom!!, jdx).post()
                Dungeons.currentRoom.value = currentRoom
            }
        }.setEnabled(Location.stateInArea("catacombs"))

        var lastRoom: DungeonRoom? = null
        EventBus.on<ActionbarEvent> { event ->
            val room = currentRoom ?: return@on
            if (room != lastRoom) {
                lastRoom = room
                return@on
            }
            val match = secretRegex.find(event.message) ?: return@on

            val found = match.groupValues.getOrNull(1)?.toInt() ?: return@on
            val total = match.groupValues.getOrNull(2)?.toInt() ?: return@on

            if (found > room.totalSecrets || total != room.totalSecrets) {
                println("Devonian\$DungeonScanner SecretsMisMatch[room=\"${room.name}\", total=\"$total\", found=\"$found\", roomTotal=\"${room.totalSecrets}\"]")
                return@on
            }
            DungeonEvent.SecretPreUpdateEvent(found, total, room).post()
            room.secretsCompleted = found
            DungeonEvent.SecretUpdateEvent(found, total, room).post()
        }.setEnabled(Location.stateInArea("catacombs"))

        EventBus.on<WebsocketClient.MessageEvent> { event ->
            val match = event.matches(roomSecretsRegex) ?: return@on
            if (Dungeons.timeElapsed.value <= 0) return@on
            val current = match.getOrNull(0)?.toIntOrNull() ?: return@on
            val total = match.getOrNull(1)?.toIntOrNull() ?: return@on
            val roomId = match.getOrNull(2)?.toIntOrNull() ?: return@on
            if (roomId == -1) return@on
            val room = rooms.find { it?.roomID == roomId } ?: return@on
            if (!room.explored) return@on
            if (total != room.totalSecrets || current !in 0..room.totalSecrets) return@on

            room.secretsCompleted = current
        }.setEnabled(WebsocketClient.configSwitch.state.zip(Location.stateInArea("catacombs"), Boolean::and))

        EventBus.on<DungeonEvent.SecretPreUpdateEvent> { event ->
            if (!Party.inParty) return@on
            if (event.current > event.room.totalSecrets || event.current == event.room.secretsCompleted) return@on
            WebsocketClient.send("RoomSecrets[${event.current}/${event.total}, ${event.room.roomID ?: -1}]")
        }.setEnabled(WebsocketClient.configSwitch.state.zip(Location.stateInArea("catacombs"), Boolean::and))
    }

    fun init() {
        // TODO: remove this whenever finished (or impl in debug tools)

        DevonianCommand.command.subcommand("getcore") { _, _ ->
            val player = Devonian.minecraft.player ?: return@subcommand 0
            val comp = WorldPosition(player.x.toInt(), player.z.toInt()).toComponent()
            val room = rooms.getOrNull(comp.getRoomIdx()) ?: return@subcommand 0
            for (comp in room.comps) {
                val x = comp.wx
                val z = comp.wz
                ChatUtils.sendMessage("hash: ${hashCeil(x, z, true)}")
            }
            1
        }
//
//        DevonianCommand.command.subcommand("getpuzzledata") { _, _ ->
//            rooms.forEach {
//                if (it == null || it.type != RoomTypes.PUZZLE) return@forEach
//                ChatUtils.sendMessage("&dPuzzle[name=&b\"${it.name}\"&d, rotation=&b\"${it.rotation}\"&d]")
//            }
//            1
//        }

    }

    fun mergeRooms(comp1: ComponentPosition, comp2: ComponentPosition): Boolean {
        val i1 = comp1.getRoomIdx()
        val i2 = comp2.getRoomIdx()
        val r1 = rooms[comp1.getRoomIdx()]
        val r2 = rooms[comp2.getRoomIdx()]

        if (r1 != null && r2 != null) {
            if (i1 < i2) mergeRooms(r1, r2)
            else mergeRooms(r2, r1)
            return true
        }
        if (r1 == null && r2 == null) return false
        val r: DungeonRoom
        val c: ComponentPosition
        if (r1 == null) {
            r = r2!!
            c = comp1
        } else {
            r = r1
            c = comp2
        }

        r.addComponent(c)
        addRoom(c, r)
        return true
    }

    fun mergeRooms(room1: DungeonRoom, room2: DungeonRoom) {
        if (room1 === room2) return

        if (room1.type == RoomTypes.ENTRANCE || room2.type == RoomTypes.ENTRANCE) return

        for (comp in room2.comps) {
            val c = comp.toComponent()
            room1.addComponent(c, false)

            addRoom(c, room1, true)
        }

        room1.update()
        if (room2.explored) room1.explored = true

        room2.doors.forEach { it.rooms.remove(room2) }
    }

    fun addDoor(door: DungeonDoor) {
        val comp = door.comp.toComponent()
        val idx = comp.getDoorIdx()
        if (idx !in 0 .. 59) return

        doors[idx] = door
        comp.getNeighboringRooms().forEach {
            rooms.getOrNull(it.getRoomIdx())?.also {
                it.doors.add(door)
                door.rooms.add(it)
            }
        }
    }

    fun addRoom(comp: ComponentPosition, room: DungeonRoom, force: Boolean = false) {
        val idx = comp.getRoomIdx()
        if (idx !in 0 .. 35) return
        if (!force) {
            rooms[idx]?.also {
                if (room.name == null) mergeRooms(it, room)
                else mergeRooms(room, it)
                return
            }
        }
        rooms[idx] = room

        comp.getNeighboringDoors().forEach {
            doors.getOrNull(it.getDoorIdx())?.also {
                it.rooms.add(room)
                room.doors.add(it)
            }
        }
    }

    fun reset() {
        worldChangeCooldown = 5
        foundEntrance = 5
        wasInEntrance = false
        rooms.fill(null)
        doors.fill(null)
        lastIdx = null
        currentRoom = null
        availablePos = findAvailablePos().asReversed()
    }

    fun scan(): Boolean {
        foundEntrance--
        if (availablePos.isEmpty()) return false

        val startLen = availablePos.size
        availablePos.removeIf { pos ->
            val (wx, wz, cx, cz) = pos
            val comp = pos.toComponent()
            if (!WorldUtils.isChunkLoaded(wx, wz)) return@removeIf false

            val roofHeight = getHighestY(wx, wz)
            if (roofHeight < 0) return@removeIf true

            // Door scan
            if (comp.isValidDoor()) {
                if (roofHeight != 0 && roofHeight < 85) {
                    val door = DungeonDoor(pos)
                    if (cz % 2 == 1) door.rotation = 0

                    addDoor(door)
                }
                return@removeIf true
            }
            if (roofHeight <= 0) return@removeIf true

            var room = DungeonRoom(mutableListOf(pos), roofHeight).scan()
            addRoom(comp, room)
            if (room.type == RoomTypes.ENTRANCE) {
                room.explored = true
                room.checkmark = CheckmarkTypes.NONE
                foundEntrance = 0
            } else if (foundEntrance > 0) return@removeIf false

            comp.getNeighbors().forEach { (posRoom, posDoor) ->
                val worldPos = posDoor.withWorld()
                val nx0 = worldPos.wx
                val nz0 = worldPos.wz

                val heightBlock = WorldUtils.getBlockState(nx0, roofHeight, nz0) ?: return@forEach
                val aboveHeightBlock = WorldUtils.getBlockState(nx0, roofHeight + 1, nz0) ?: return@forEach
                val heightBlockId = WorldUtils.getBlockId(heightBlock.block)
                val aboveHeightId = WorldUtils.getBlockId(aboveHeightBlock.block)

                if (room.type == RoomTypes.ENTRANCE && heightBlockId != 0) {
                    val block1Id = WorldUtils.getBlockState(nx0, 76, nz0) ?: return@forEach
                    if (block1Id.isAir) return@forEach
                    val doorIdx = posDoor.getDoorIdx()
                    if (doorIdx in 0 .. 60) {
                        val door = DungeonDoor(worldPos)
                        door.type = DoorTypes.ENTRANCE
                        addDoor(door)
                    }
                    return@forEach
                }

                if (heightBlockId == 0 || aboveHeightId != 0) return@forEach

                val ndx = posRoom.getRoomIdx()
                if (ndx !in 0 .. 35) return@forEach

                val nroom = rooms[ndx]
                if (nroom == null) {
                    room.addComponent(posRoom)
                    addRoom(posRoom, room)
                    return@forEach
                }

                if (nroom.type == RoomTypes.ENTRANCE || nroom == room) return@forEach

                mergeRooms(nroom, room)
                room = nroom
            }
            return@removeIf true
        }

        return availablePos.size != startLen
    }
}