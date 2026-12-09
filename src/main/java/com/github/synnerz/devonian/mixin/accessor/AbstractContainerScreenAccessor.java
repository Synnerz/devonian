package com.github.synnerz.devonian.mixin.accessor;

import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Invoker("getHoveredSlot")
    @Nullable SlotWidget dv_getHoveredSlot();

    @Accessor("leftPos")
    int dv_getLeftPos();

    @Accessor("topPos")
    int dv_getTopPos();

    @Accessor("leftPos")
    void dv_setLeftPos(int pos);

    @Accessor("topPos")
    void dv_setTopPos(int pos);

    @Accessor("slotGroups")
    List<SlotGroup> dv_getSlotGroups();
}
