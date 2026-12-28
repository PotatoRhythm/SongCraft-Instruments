package com.stump.songcraft_instruments.mixins.fabric.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.stump.songcraft_instruments.client.ClientHooks;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Tells of streamed sounds once they started playing, on the sound thread
 */
@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {
    // The first plays sounds that aren't streamed
    @WrapOperation(method = "play", at = @At(value = "INVOKE", ordinal = 1, remap = false,
        target = "Ljava/util/concurrent/CompletableFuture;thenAccept(Ljava/util/function/Consumer;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Void> songcraft_instruments$onStream(final CompletableFuture<Object> stream, final Consumer<Object> play,
                                                                   final Operation<CompletableFuture<Void>> original,
                                                                   @Local(argsOnly = true) final SoundInstance sound,
                                                                   @Local final ChannelAccess.ChannelHandle channel) {
        return original.call(stream, (Consumer<Object>) (loaded) -> {
            play.accept(loaded);
            // Runs after what was just queued to play it
            channel.execute((source) -> ClientHooks.onStreamStarted(sound));
        });
    }
}
