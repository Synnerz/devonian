package com.github.synnerz.devonian.api

import com.github.synnerz.devonian.Devonian
import com.github.synnerz.devonian.mixin.accessor.AbstractContainerScreenAccessor
import com.github.synnerz.devonian.utils.render.Render2D
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.gui.screens.inventory.ContainerScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.world.inventory.ContainerInput
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack

object ScreenUtils {
    @JvmOverloads
    fun click(slot: Int, shift: Boolean = false, button: String = "LEFT") {
        val minecraft = Devonian.minecraft
        val screen = minecraft.gui.screen() ?: return
        val windowId = (screen as AbstractContainerScreen<*>).menu.containerId
        val clickMode = when {
            button == "MIDDLE" -> ContainerInput.CLONE
            shift -> ContainerInput.QUICK_MOVE
            else -> ContainerInput.PICKUP
        }
        val clickButton = when (button) {
            "LEFT" -> 0
            "RIGHT" -> 1
            "MIDDLE" -> 2
            else -> 0
        }

        minecraft.player?.let {
            minecraft.gameMode?.handleContainerInput(
                windowId,
                slot, clickButton, clickMode, it
            )
        }
    }

    fun cursorStack(screen: Screen): ItemStack? = cursorSlot(screen)?.item

    fun cursorSlot(screen: Screen): Slot? {
        if (!(screen is InventoryScreen || screen is ContainerScreen)) return null

        return slotAtPos(
            Render2D.Mouse.x,
            Render2D.Mouse.y,
            screen,
        )
    }

    fun slotAtPos(mx: Double, my: Double)
        = Devonian.minecraft.gui.screen()?.let { slotAtPos(mx, my, it) }

    fun slotAtPos(mx: Double, my: Double, screen: Screen): Slot? {
        val acc = screen as? AbstractContainerScreenAccessor ?: return null
        val slotGroups = acc.dv_getSlotGroups()

        slotGroups.forEach { slotGroup ->
            slotGroup.children().forEach { slotWidget ->
                if (!slotWidget.isMouseOver(mx, my)) return@forEach

                return slotWidget.slot()
            }
        }

        return null
    }
}