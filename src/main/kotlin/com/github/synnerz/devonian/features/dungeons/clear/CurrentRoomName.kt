package com.github.synnerz.devonian.features.dungeons.clear

import com.github.synnerz.devonian.api.dungeon.DungeonScanner
import com.github.synnerz.devonian.api.dungeon.DungeonStages
import com.github.synnerz.devonian.api.events.RenderOverlayEvent
import com.github.synnerz.devonian.api.events.TickEvent
import com.github.synnerz.devonian.config.Categories
import com.github.synnerz.devonian.hud.texthud.TextHudFeature
import com.github.synnerz.devonian.utils.BasicState

object CurrentRoomName : TextHudFeature(
    "currentRoomName",
    "Displays the current dungeon room name you are in",
    Categories.DUNGEONS,
    "catacombs",
    subcategory = "HUD",
) {
    override fun createRequirements(): List<BasicState<Boolean>?> {
        return super.createRequirements() + listOf(DungeonStages.Clear.hasFinishedState.map(Boolean::not))
    }

    private val SETTING_DISPLAY_ROOM = addSwitch(
        "displayRoom",
        true,
        "Whether to display the \"Room:\" part on the hud",
        "Display \"Room:\"",
    )

    override fun initialize() {
        on<TickEvent> {
            val currentRoom = DungeonScanner.currentRoom ?: return@on
            setLine("${if (SETTING_DISPLAY_ROOM.get()) "&bRoom&f: " else ""}&a${currentRoom.name?.replace("\u200B", "") ?: "Unknown"}")
        }

        on<RenderOverlayEvent> {
            draw(it.ctx)
        }
    }

    override fun getEditText(): List<String> = listOf("${if (SETTING_DISPLAY_ROOM.get()) "&bRoom&f: " else ""}&aEntrance")
}