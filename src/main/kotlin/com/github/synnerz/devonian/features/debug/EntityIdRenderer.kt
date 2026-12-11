package com.github.synnerz.devonian.features.debug

import com.github.synnerz.devonian.api.ChatUtils
import com.github.synnerz.devonian.api.Location
import com.github.synnerz.devonian.api.events.EntityJoinEvent
import com.github.synnerz.devonian.api.events.EventBus
import com.github.synnerz.devonian.api.events.PostExtractRenderEntityEvent
import com.github.synnerz.devonian.api.events.WorldChangeEvent
import com.github.synnerz.devonian.config.Categories
import com.github.synnerz.devonian.features.Feature
import com.github.synnerz.devonian.utils.BasicState
import net.minecraft.world.phys.Vec3

object EntityIdRenderer : Feature(
    "entityIdRenderer",
    "adds *EVERY(some exceptions) entity's ID in their nametag",
    Categories.DEBUG,
    subcategory = "Renderers",
) {
    override fun createRequirements(): List<BasicState<Boolean>?> {
        return super.createRequirements() + listOf(Location.stateInSkyblock)
    }

    private val SETTING_SHOW_EMPTY = addSwitch(
        "showEmpty",
        false,
        "Shows the entity ID on entities that have no nametag to begin with",
        "Show On Empty Nametag"
    )
    private val SETTING_SHOW_SERVER_TICKS = addSwitch(
        "showServerTicks",
        false,
        "Displays the server ticks when the entity was added to your client",
        "Show Server Ticks",
    )
    private val damageTagRegex = "^.?\\d[\\d,.]+.*?$".toRegex()
    private val mobTicks = mutableMapOf<Int, Int>()

    override fun initialize() {
        on<PostExtractRenderEntityEvent> { event ->
            val entity = event.entity
            val _nametag = event.state.nameTag
            val nametag =
                if (SETTING_SHOW_EMPTY.get())
                    _nametag ?: ChatUtils.literal("")
                else
                    _nametag ?: return@on
            if (nametag.string.matches(damageTagRegex)) return@on
            val entityId = entity.id
            if (event.state.nameTagAttachment == null)
                event.state.nameTagAttachment = Vec3(0.0, 1.8, 0.0)
            val ticks =
                if (SETTING_SHOW_SERVER_TICKS.get())
                    mobTicks[entityId]
                else
                    null

            event.state.nameTag =
                nametag
                    .copy()
                    .append(
                        ChatUtils.literal(
                            " &f[&eID&f: &6$entityId&f${if (ticks != null) " &3T&f: &b${ticks}t&f" else ""}]"
                        )
                    )
        }

        on<EntityJoinEvent> { event ->
            mobTicks[event.entity.id] = EventBus.serverTicks()
        }
    }

    override fun onWorldChange(event: WorldChangeEvent) {
        mobTicks.clear()
    }
}