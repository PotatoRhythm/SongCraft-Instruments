package com.stump.songcraft_instruments.mixins.fabric.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.stump.songcraft_instruments.fabric.client.GuiLayers;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screens/Screen;renderWithTooltip(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
    private void songcraft_instruments$renderLayers(final Screen screen, final GuiGraphics gui, final int mouseX, final int mouseY,
                                                    final float partialTick, final Operation<Void> original) {
        GuiLayers.render(screen, gui, partialTick, () -> original.call(screen, gui, mouseX, mouseY, partialTick));
    }
}
