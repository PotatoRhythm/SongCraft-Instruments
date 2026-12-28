package com.stump.songcraft_instruments.mixins.required;

import com.mojang.blaze3d.audio.Library;
import com.stump.songcraft_instruments.client.sound.UnderwaterMuffling;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Library.class)
public abstract class LibraryMixin {
    @Shadow
    private long currentDevice;

    @Inject(method = "init", at = @At("TAIL"))
    private void songcraft_instruments$setUpUnderwaterMuffling(@Nullable String deviceSpecifier, boolean enableHrtf, CallbackInfo ci) {
        UnderwaterMuffling.onLibraryInit(currentDevice);
    }

    @Inject(method = "cleanup", at = @At("HEAD"))
    private void songcraft_instruments$clearUnderwaterMuffling(CallbackInfo ci) {
        UnderwaterMuffling.onLibraryCleanup();
    }
}
