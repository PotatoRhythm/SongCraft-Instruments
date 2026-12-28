package com.stump.songcraft_instruments.mixins.fabric.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.stump.songcraft_instruments.client.ClientHooks;
import com.stump.songcraft_instruments.fabric.client.GuiLayers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Shadow
    protected abstract <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T widget);

    /**
     * Whenever a screen's widgets were made. Fabric's own event also comes when they were only moved, and doesn't
     * come when they were made anew.
     */
    @Inject(method = {"init(Lnet/minecraft/client/Minecraft;II)V", "rebuildWidgets"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;init()V", shift = At.Shift.AFTER))
    private void songcraft_instruments$onInit(final CallbackInfo ci) {
        ClientHooks.onScreenInit((Screen) (Object) this, this::addRenderableWidget);
    }

    @WrapOperation(method = "onClose", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"))
    private void songcraft_instruments$closeLayer(final Minecraft minecraft, final Screen next, final Operation<Void> original) {
        if (GuiLayers.isEmpty())
            original.call(minecraft, next);
        else
            GuiLayers.pop();
    }
}
