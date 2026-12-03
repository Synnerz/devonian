package com.github.synnerz.devonian.features.dungeons.clear

import com.github.synnerz.devonian.api.Ping
import com.github.synnerz.devonian.api.Scheduler
import com.github.synnerz.devonian.api.dungeon.DungeonEvent
import com.github.synnerz.devonian.api.dungeon.DungeonRoom
import com.github.synnerz.devonian.api.dungeon.DungeonScanner
import com.github.synnerz.devonian.api.dungeon.Dungeons
import com.github.synnerz.devonian.api.dungeon.DungeonStages
import com.github.synnerz.devonian.api.dungeon.mapEnums.RoomTypes
import com.github.synnerz.devonian.api.events.*
import com.github.synnerz.devonian.config.Categories
import com.github.synnerz.devonian.features.Feature
import com.github.synnerz.devonian.utils.BasicState
import com.github.synnerz.devonian.utils.render.Render3DImmediate
import com.google.gson.Gson
import java.awt.Color
import java.util.*
import kotlin.math.abs

object DungeonWaypoints : Feature(
    "dungeonWaypoints",
    "Highlights chest/items/bat/levers spots where they would spawn at.",
    Categories.DUNGEON_WAYPOINTS,
    "catacombs",
    searchTags = setOf("secrets"),
) {
    override fun createRequirements(): List<BasicState<Boolean>?> {
        return super.createRequirements() + listOf(DungeonStages.Clear.hasFinishedState.map(Boolean::not))
    }

    private val SETTING_DISPLAY_TEXT = addSwitch(
        "displayText",
        false,
        "Whether to display a text at the location of the waypoint.",
        "Text",
    )
    private val SETTING_LINE_WIDTH = addSlider(
        "lineWidth",
        2.0,
        0.0, 10.0,
        "",
        "Line Width",
    )
    private val SETTING_CHEST_OUTLINE = addColorPicker(
        "chestOutline",
        Color(0, 255, 0, 255).rgb,
        "The color of the highlight outline for chest waypoints.",
        "Chest Outline",
    )
    private val SETTING_CHEST_FILLED = addColorPicker(
        "chestFilled",
        Color(0, 255, 0, 80).rgb,
        "The color of the highlight filled for chest waypoints.",
        "Chest Filled",
    )
    private val SETTING_ITEM_OUTLINE = addColorPicker(
        "itemOutline",
        Color(0, 0, 255, 255).rgb,
        "The color of the highlight outline for item waypoints.",
        "Item Outline",
    )
    private val SETTING_ITEM_FILLED = addColorPicker(
        "itemFilled",
        Color(0, 0, 255, 80).rgb,
        "The color of the highlight filled for item waypoints.",
        "Item Filled",
    )
    private val SETTING_ESSENCE_OUTLINE = addColorPicker(
        "essenceOutline",
        Color(255, 0, 255, 255).rgb,
        "The color of the highlight outline for essence waypoints.",
        "Essence Outline",
    )
    private val SETTING_ESSENCE_FILLED = addColorPicker(
        "essenceFilled",
        Color(255, 0, 255, 80).rgb,
        "The color of the highlight filled for essence waypoints.",
        "Essence Filled",
    )
    private val SETTING_BAT_OUTLINE = addColorPicker(
        "batOutline",
        Color(0, 255, 150, 255).rgb,
        "The color of the highlight outline for bat waypoints.",
        "Bat Outline",
    )
    private val SETTING_BAT_FILLED = addColorPicker(
        "batFilled",
        Color(0, 255, 150, 80).rgb,
        "The color of the highlight filled for bat waypoints.",
        "Bat Filled",
    )
    private val SETTING_REDSTONE_OUTLINE = addColorPicker(
        "redstoneOutline",
        Color(255, 0, 0, 255).rgb,
        "The color of the highlight outline for redstone key waypoints.",
        "Redstone Outline",
    )
    private val SETTING_REDSTONE_FILLED = addColorPicker(
        "redstoneFilled",
        Color(255, 0, 0, 80).rgb,
        "The color of the highlight filled for redstone key waypoints.",
        "Redstone Filled",
    )
    private val SETTING_LEVER_OUTLINE = addColorPicker(
        "leverOutline",
        Color(0, 150, 255, 255).rgb,
        "The color of the highlight outline for lever waypoints",
        "Lever Outline"
    )
    private val SETTING_LEVER_FILLED = addColorPicker(
        "leverFilled",
        Color(0, 150, 255, 80).rgb,
        "The color of the highlight filled for lever waypoints",
        "Lever Filled"
    )
    private val SETTING_PRINCE_OUTLINE = addColorPicker(
        "princeOutline",
        Color(255, 255, 255, 255).rgb,
        "The color of the highlight outline for prince waypoints",
        "Prince Outline"
    )
    private val SETTING_PRINCE_FILLED = addColorPicker(
        "princeFilled",
        Color(255, 255, 255, 80).rgb,
        "The color of the highlight filled for prince waypoints",
        "Prince Filled"
    )
    private val SETTING_ONLY_RARE_ROOMS = addSwitch(
        "onlyRareRooms",
        false,
        "Only shows waypoints whenever inside a rare room",
        "Only Rare Rooms",
    )
    val waypointsData = Gson().fromJson(
        this::class.java.getResourceAsStream("/assets/devonian/dungeons/DungeonWaypoints.json")
            ?.bufferedReader()
            .use { it?.readText() },
        Array<WaypointsDataJSON>::class.java
    ).toList().map { WaypointsData(it) }.let { old ->
        val arr = arrayOfNulls<WaypointsData>(old.maxOf { it.roomID } + 1)
        old.forEach { arr[it.roomID] = it }
        arr
    }
    private var roomID: Int? = null
    private val waypoints = arrayOfNulls<MutableMap<WaypointType, MutableList<IntTriple>>?>(waypointsData.size)
    private var waitingRoom: DungeonRoom? = null
    private var lastChestOp: Triple<MutableList<IntTriple>, IntTriple, Int>? = null
    private var readdLockCD = 0

    private fun getWaypoints(id: Int? = roomID): MutableMap<WaypointType, MutableList<IntTriple>>? {
        val id = id ?: return null
        return waypoints.getOrNull(id)
    }

    enum class WaypointType(val key: String) {
        CHEST("chest"),
        ITEM("item"),
        ESSENCE("essence"),
        BAT("bat"),
        REDSTONE("redstone"),
        LEVER("lever"),
        PRINCE("prince"),
        UNKNOWN("unknown");

        companion object {
            fun from(key: String) = entries.find { it.key == key } ?: UNKNOWN
        }
    }

    data class IntTriple(val x: Int, val y: Int, val z: Int)

    data class WaypointsDataJSON(val name: String, val waypoints: Map<String, List<List<Int>>>, val roomID: Int)
    data class WaypointsData(val waypoints: Map<WaypointType, List<IntTriple>>, val roomID: Int) {
        constructor(old: WaypointsDataJSON) : this(
            EnumMap(
                old.waypoints.entries.associate { (k, v) ->
                    WaypointType.from(k) to v.map { IntTriple(it[0], it[1], it[2]) }
                }
            ),
            old.roomID
        )
    }

    private fun addSecretsForRoom(room: DungeonRoom): Boolean {
        val id = room.roomID ?: return false
        val waypointData = waypointsData.getOrNull(id) ?: return true

        if (!room.hasRotation()) return false
        val currentWaypoints = waypoints.getOrElse(id) { return true }.let{
            if (it == null) {
                val map = EnumMap<WaypointType, MutableList<IntTriple>>(WaypointType::class.java)
                waypoints[id] = map
                map
            } else it
        }
        waypointData.waypoints.forEach {
            val k = it.key
            val v = it.value

            v.forEach { pos ->
                val roomPos = room.fromComp(pos.x, pos.z) ?: return false

                currentWaypoints
                    .getOrPut(k) { mutableListOf() }
                    .add(IntTriple(roomPos.first, pos.y, roomPos.second))
            }
        }
        return true
    }

    override fun initialize() {
        on<DungeonEvent.RoomEnter> { event ->
            val room = event.room
            val id = room.roomID ?: return@on
            if (SETTING_ONLY_RARE_ROOMS.get() && room.type != RoomTypes.RARE) return@on
            roomID = id

            if (getWaypoints(id) != null) return@on
            if (!addSecretsForRoom(room)) waitingRoom = room
        }

        on<ChatEvent> { event ->
            when (event.message) {
                "You found a Secret Redstone Key!" -> {
                    getWaypoints()?.get(WaypointType.REDSTONE)?.clear()
                }

                "That chest is locked!" -> {
                    val op = lastChestOp ?: return@on
                    val t = EventBus.serverTicks()
                    if (op.third < t) return@on

                    readdLockCD = t + 11

                    lastChestOp = null
                    op.first.add(op.second)
                }
            }
        }

        on<DungeonEvent.SecretClicked> { event ->
            val key = when {
                event.isSkull && event.isRedstone -> WaypointType.REDSTONE
                event.isSkull -> WaypointType.ESSENCE
                event.isLever -> WaypointType.LEVER
                else -> WaypointType.CHEST
            }

            if (key == WaypointType.CHEST && readdLockCD > EventBus.serverTicks()) return@on

            val waypoints = getWaypoints()?.get(key) ?: return@on
            val idx = waypoints.indexOfFirst {
                it.x == event.x.toInt() && it.y == event.y.toInt() && it.z == event.z.toInt()
            }
            if (idx < 0) return@on
            val removed = waypoints.removeAt(idx)

            if (key == WaypointType.CHEST) {
                lastChestOp = Triple(
                    waypoints,
                    removed,
                    EventBus.serverTicks() + (Ping.getMedianPing() / 50.0).toInt() + 10,
                )
            }
        }

        on<DungeonEvent.SecretPickup> { event ->
            getWaypoints()?.get(WaypointType.ITEM)?.removeIf {
                abs(it.x - event.x.toInt()) + abs(it.z - event.z.toInt()) < 8
            }
        }

        on<DungeonEvent.SecretBat> { event ->
            Scheduler.scheduleTask {
                getWaypoints()?.get(WaypointType.BAT)?.removeIf {
                    abs(it.x - event.x.toInt()) + abs(it.z - event.z.toInt()) < 10
                }
            }
        }

        on<DungeonEvent.RoomLeave> {
            roomID = null
        }

        on<RenderWorldEvent> {
            val id = roomID ?: return@on
            val currentRoom = DungeonScanner.currentRoom ?: return@on
            if (id != currentRoom.roomID) return@on

            val waypoints = getWaypoints(id) ?: return@on
            for (data in waypoints) {
                // TODO: maybe make this check a setting instead
                if (data.key == WaypointType.PRINCE && Dungeons.princeKilled.value) continue

                val outlineColor = when (data.key) {
                    WaypointType.CHEST -> SETTING_CHEST_OUTLINE.getColor()
                    WaypointType.ITEM -> SETTING_ITEM_OUTLINE.getColor()
                    WaypointType.ESSENCE -> SETTING_ESSENCE_OUTLINE.getColor()
                    WaypointType.BAT -> SETTING_BAT_OUTLINE.getColor()
                    WaypointType.REDSTONE -> SETTING_REDSTONE_OUTLINE.getColor()
                    WaypointType.LEVER -> SETTING_LEVER_OUTLINE.getColor()
                    WaypointType.PRINCE -> SETTING_PRINCE_OUTLINE.getColor()
                    WaypointType.UNKNOWN -> SETTING_REDSTONE_OUTLINE.getColor()
                }
                val filledColor = when (data.key) {
                    WaypointType.CHEST -> SETTING_CHEST_FILLED.getColor()
                    WaypointType.ITEM -> SETTING_ITEM_FILLED.getColor()
                    WaypointType.ESSENCE -> SETTING_ESSENCE_FILLED.getColor()
                    WaypointType.BAT -> SETTING_BAT_FILLED.getColor()
                    WaypointType.REDSTONE -> SETTING_REDSTONE_FILLED.getColor()
                    WaypointType.LEVER -> SETTING_LEVER_FILLED.getColor()
                    WaypointType.PRINCE -> SETTING_PRINCE_FILLED.getColor()
                    WaypointType.UNKNOWN -> Color.YELLOW
                }
                data.value.forEach { pos ->
                    Render3DImmediate.renderWireframeBox(
                        pos.x.toDouble(), pos.y.toDouble(), pos.z.toDouble(),
                        1.0, 1.0,
                        outlineColor,
                        phase = true,
                        lineWidth = SETTING_LINE_WIDTH.get(),
                    )
                    Render3DImmediate.renderFilledBox(
                        pos.x.toDouble(), pos.y.toDouble(), pos.z.toDouble(),
                        1.0, 1.0,
                        filledColor,
                        phase = true
                    )
                    if (SETTING_DISPLAY_TEXT.get()) {
                        Render3DImmediate.renderString(
                            data.key.key.replaceFirstChar { it.uppercaseChar() },
                            pos.x + 0.5, pos.y + 1.0, pos.z + 0.5,
                            scale = 2f, maxDist = 20.0,
                            phase = true
                        )
                    }
                }
            }
        }

        on<TickEvent> {
            val room = waitingRoom ?: return@on
            if (addSecretsForRoom(room)) waitingRoom = null
        }
    }

    override fun onWorldChange(event: WorldChangeEvent) {
        roomID = null
        waypoints.fill(null)
        waitingRoom = null
        lastChestOp = null
        readdLockCD = 0
    }
}