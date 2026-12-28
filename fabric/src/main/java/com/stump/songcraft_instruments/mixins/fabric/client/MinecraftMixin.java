package com.stump.songcraft_instruments.mixins.fabric.client;

import com.stump.songcraft_instruments.client.ClientHooks;
import com.stump.songcraft_instruments.fabric.client.GuiLayers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    private static final String CLEAR_LEVEL = "clearLevel(Lnet/minecraft/client/gui/screens/Screen;)V";

    @Shadow
    public @Nullable Screen screen;
    @Shadow
    public @Nullable ClientLevel level;


    @Inject(method = "setScreen", at = @At("HEAD"))
    private void songcraft_instruments$clearLayers(final Screen next, final CallbackInfo ci) {
        GuiLayers.clear();
    }
    @Inject(method = "setScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;removed()V"))
    private void songcraft_instruments$onScreenClosing(final Screen next, final CallbackInfo ci) {
        if (next != screen)
            ClientHooks.onScreenClosing(screen);
    }
    @Inject(method = "resizeDisplay", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/client/gui/screens/Screen;resize(Lnet/minecraft/client/Minecraft;II)V"))
    private void songcraft_instruments$resizeLayers(final CallbackInfo ci) {
        GuiLayers.resize((Minecraft) (Object) this);
    }


    @Inject(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;render(FJZ)V"))
    private void songcraft_instruments$onFrameStart(final CallbackInfo ci) {
        ClientHooks.onFrameStart();
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void songcraft_instruments$onLevelReplaced(final CallbackInfo ci) {
        if (level != null)
            ClientHooks.onLevelUnload();
    }
    @Inject(method = CLEAR_LEVEL, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;resetData()V"))
    private void songcraft_instruments$onLoggingOut(final CallbackInfo ci) {
        ClientHooks.onLoggingOut();
    }
    @Inject(method = CLEAR_LEVEL, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/client/Minecraft;updateScreenAndTick(Lnet/minecraft/client/gui/screens/Screen;)V"))
    private void songcraft_instruments$onLevelCleared(final CallbackInfo ci) {
        if (level != null)
            ClientHooks.onLevelUnload();
    }
}
