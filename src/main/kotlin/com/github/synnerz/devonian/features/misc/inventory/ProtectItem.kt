package com.github.synnerz.devonian.features.misc.inventory

import com.github.synnerz.devonian.Devonian
import com.github.synnerz.devonian.api.ChatUtils
import com.github.synnerz.devonian.api.ItemUtils
import com.github.synnerz.devonian.api.events.GuiCloseEvent
import com.github.synnerz.devonian.api.events.GuiKeyDownEvent
import com.github.synnerz.devonian.api.events.GuiKeyUpEvent
import com.github.synnerz.devonian.api.events.RenderSlotEvent
import com.github.synnerz.devonian.config.Config
import com.github.synnerz.devonian.features.Feature
import com.github.synnerz.devonian.mixin.accessor.AbstractContainerScreenAccessor
import com.github.synnerz.devonian.utils.StringUtils.colorCodes
import com.google.gson.JsonArray
import com.google.gson.JsonPrimitive
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.minecraft.client.KeyMapping
import net.minecraft.client.gui.screens.inventory.ContainerScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.world.item.ItemStack
import org.lwjgl.sdl.SDLKeycode
import java.awt.Color

object ProtectItem : Feature(
    "protectItem",
    "Protects an item, so you can no longer accidentally throw it away or sell it.",
    subcategory = "Inventory",
    searchTags = setOf("prevent"),
) {
    private const val KEY_NAME = "protectedItems"
    private val SETTING_USE_ITEM_ID = addSwitch(
        "useItemId",
        false,
        "Uses Skyblock ItemId as a fallback for items without UUID",
        "ProtectItem ID Fallback"
    )
    private var lockedList = mutableSetOf<String>()
    private val keybind = KeyMappingHelper.registerKeyMapping(
        KeyMapping(
            "key.devonian.protectItem",
            SDLKeycode.SDLK_UNKNOWN,
            Devonian.keybindCategory
        )
    )
    private val peekKeybind = KeyMappingHelper.registerKeyMapping(
        KeyMapping(
            "key.devonian.protectItem.peek",
            SDLKeycode.SDLK_UNKNOWN,
            Devonian.keybindCategory
        )
    )
    private val PROTECTED_COLOR = Color.CYAN.rgb
    private var once = false
    private var highlightSlots = false

    override fun initialize() {
        Config.set(KEY_NAME, JsonArray())

        Config.onAfterLoad {
            lockedList =
                Config.get<List<JsonPrimitive>>(KEY_NAME)?.map { it.asString }?.toMutableSet() ?: mutableSetOf()
        }

        Config.onPreSave {
            val array = JsonArray()

            lockedList.forEach { array.add(it) }

            Config.set(KEY_NAME, array)
        }

        on<GuiKeyDownEvent> { event ->
            if (peekKeybind.matches(event.event)) {
                highlightSlots = true
                return@on
            }

            if (!keybind.matches(event.event)) return@on
            if (once) return@on
            once = true

            if (event.screen !is ContainerScreen && event.screen !is InventoryScreen) return@on
            val screen = event.screen as? AbstractContainerScreenAccessor ?: return@on
            val stack = screen.dv_getHoveredSlot()?.slot()?.item ?: return@on

            var uuid = ItemUtils.uuid(stack)
            if (uuid == null && SETTING_USE_ITEM_ID.get()) uuid = ItemUtils.skyblockId(stack)
            if (uuid == null) return@on

            val msg = if (lockedList.contains(uuid)) "&cRemoved" else "&aAdded"

            if (lockedList.contains(uuid)) lockedList.remove(uuid)
            else lockedList.add(uuid)

            ChatUtils.sendMessage("&bProtect item $msg &b${stack.customName?.colorCodes() ?: stack.itemName.string}", true)
        }

        on<GuiKeyUpEvent> { event ->
            if (peekKeybind.matches(event.event)) {
                highlightSlots = false
                return@on
            }

            if (!keybind.matches(event.event)) return@on
            once = false
        }

        on<GuiCloseEvent> {
            once = false
        }

        on<PreventItem.SlotEvent> { event ->
            if (!event.losesItem) return@on

            if (!isLocked(event.item)) return@on

            event.cancel("ProtectItem")
        }

        on<RenderSlotEvent> { event ->
            if (!highlightSlots) return@on
            val slot = event.slot
            val item = slot.item

            if (!isLocked(item)) return@on

            event.ctx.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, PROTECTED_COLOR)
        }.prio = 30
    }

    private fun isLocked(itemStack: ItemStack?): Boolean {
        if (itemStack == null) return false
        if (itemStack.isEmpty) return false
        var uuid = ItemUtils.uuid(itemStack)
        if (uuid == null && SETTING_USE_ITEM_ID.get()) uuid = ItemUtils.skyblockId(itemStack)
        if (uuid == null) return false
        return lockedList.contains(uuid)
    }
}