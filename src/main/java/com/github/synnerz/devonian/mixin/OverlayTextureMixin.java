package com.github.synnerz.devonian.mixin;

import com.github.synnerz.devonian.features.dungeons.m7.RecolorDragons;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OverlayTexture.class)
public class OverlayTextureMixin {
    @Inject(
        method = "<init>",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/NativeImage;writeToGpuTexture(Lcom/mojang/renderpearl/api/commands/CommandEncoder;Lcom/mojang/renderpearl/api/textures/GpuTexture;)V")
    )
    private void devonian$recolorDragons(CallbackInfo ci, @Local(name = "pixels") NativeImage img) {
        int[] cols = RecolorDragons.INSTANCE.getCOLORS();
        assert img != null;
        for (int i = 0; i < cols.length; i++) {
            img.setPixel(15 - cols.length + i, 12, cols[i]);
        }
    }
}
