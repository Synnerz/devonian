package com.github.synnerz.devonian.features.debug

import com.github.synnerz.devonian.api.ChatUtils
import com.github.synnerz.devonian.api.events.GuiKeyDownEvent
import com.github.synnerz.devonian.config.Categories
import com.github.synnerz.devonian.config.json.JsonDataObject
import com.github.synnerz.devonian.features.Feature
import com.github.synnerz.devonian.mixin.accessor.AbstractContainerScreenAccessor
import com.github.synnerz.devonian.utils.Serializer
import com.github.synnerz.devonian.utils.StringUtils.colorCodes
import com.google.gson.JsonArray
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import org.lwjgl.sdl.SDLClipboard
import org.lwjgl.system.MemoryUtil

object CopyItem : Feature(
    "copyItem",
    "Ctrl-C when hovering over an item to copy it to the clipboard.",
    Categories.DEBUG,
    subcategory = "Utils",
    searchTags = setOf("nbt", "debug"),
) {
    private val SETTING_INCLUDE_INVENTORY = addSwitch(
        "includeInventory",
        true,
        "",
        "Include Inventory",
    )

    override fun initialize() {
        on<GuiKeyDownEvent> { event ->
            if (event.key != InputConstants.KEY_C) return@on

            val isCtrlDown = InputConstants.isKeyDown(InputConstants.KEY_LCONTROL)
            if (!isCtrlDown) return@on

            val screen = minecraft.gui.screen() as? AbstractContainerScreen<*> ?: return@on
            val screenAcc = minecraft.gui.screen() as? AbstractContainerScreenAccessor ?: return@on
            event.cancel()

            val slot = screenAcc.dv_getHoveredSlot()?.slot()
            if (slot == null) {
                val obj = JsonDataObject()
                obj.set("name", screen.title.colorCodes())
                obj.set("name_", screen.title.string)
                obj.set(
                    "type",
                    try {
                        BuiltInRegistries.MENU.getKey(screen.menu.type).toString()
                    } catch (_: Exception) {
                        "UNKNOWN"
                    }
                )
                obj.set("id", screen.menu.containerId)
                val items = JsonArray()
                val playerInv = minecraft.player?.inventory
                screen.menu.slots.forEach { slot ->
                    if (!SETTING_INCLUDE_INVENTORY.get() && slot.container === playerInv) return@forEach
                    val o = JsonDataObject()
                    o.set("index", slot.index)
                    o.set("containerSlot", slot.containerSlot)
                    o.set("container", slot.container::class.java.name)
                    val stack = slot.item
                    if (!stack.isEmpty) o.set("item", Serializer.serializeItem(stack))
                    items.add(o.json)
                }
                obj.set("items", items)
                clipboard(obj.toString())
                ChatUtils.sendMessage(
                    Component.literal("§aCopied ")
                        .append(screen.title.colorCodes())
                        .append(Component.literal("§r§a to clipboard."))
                )
                return@on
            }

            if (!slot.hasItem()) {
                ChatUtils.sendMessage("No item to copy.")
                return@on
            }

            val stack = slot.item

            minecraft.keyboardHandler.clipboard = Serializer.serializeItem(stack).toString()
            ChatUtils.sendMessage(
                Component.literal("§aCopied ")
                    .append(stack.displayName)
                    .append(Component.literal("§r§a to clipboard."))
            )
        }
    }

    private fun clipboard(string: String) {
        // mojang is like garbage so if you try to copy large amount of data
        // it will OOM
        val encoded = MemoryUtil.memUTF8(string)

        val res = runCatching catch@{
            if (SDLClipboard.SDL_SetClipboardText(encoded)) return@catch
            println("Devonian\$CopyItem failed to set clipboard data")
        }
        res.onFailure {
            println("Devonian\$CopyItem error")
            it.printStackTrace()
        }

        MemoryUtil.memFree(encoded)
    }
}