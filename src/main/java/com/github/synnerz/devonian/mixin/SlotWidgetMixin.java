package com.github.synnerz.devonian.mixin;

import com.github.synnerz.devonian.features.misc.DisableGlassPaneHighlight;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;

@Mixin(SlotWidget.class)
public class SlotWidgetMixin {
    @Unique
    private final Set<Item> panes = Set.of(
        Items.GLASS_PANE,
        Items.STAINED_GLASS_PANE.white(),
        Items.STAINED_GLASS_PANE.orange(),
        Items.STAINED_GLASS_PANE.magenta(),
        Items.STAINED_GLASS_PANE.lightBlue(),
        Items.STAINED_GLASS_PANE.yellow(),
        Items.STAINED_GLASS_PANE.lime(),
        Items.STAINED_GLASS_PANE.pink(),
        Items.STAINED_GLASS_PANE.gray(),
        Items.STAINED_GLASS_PANE.lightGray(),
        Items.STAINED_GLASS_PANE.cyan(),
        Items.STAINED_GLASS_PANE.purple(),
        Items.STAINED_GLASS_PANE.blue(),
        Items.STAINED_GLASS_PANE.brown(),
        Items.STAINED_GLASS_PANE.green(),
        Items.STAINED_GLASS_PANE.red(),
        Items.STAINED_GLASS_PANE.black()
    );

    @WrapOperation(
            method = "extractWidgetRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/inventory/SlotWidget;extractSlotHighlight(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;)V"
            )
    )
    private void devonian$onSlotHighlight(SlotWidget instance, GuiGraphicsExtractor graphics, Identifier highlightSprite, Operation<Void> original) {
        if (DisableGlassPaneHighlight.INSTANCE.isEnabled()) {
            var itemStack = instance.slot().getItem();
            if (panes.contains(itemStack.getItem()) || itemStack.getHoverName().getString().isBlank()) return;
        }

        original.call(instance, graphics, highlightSprite);
    }
}
