package com.stump.songcraft_instruments.mixins.required;

import com.stump.songcraft_instruments.client.sound.CrossfadeMonoSoundInstance;
import com.stump.songcraft_instruments.client.sound.HeldNoteSoundInstance;
import com.stump.songcraft_instruments.client.sound.NoteSoundInstance;
import com.stump.songcraft_instruments.client.sound.UnderwaterMuffling;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundEngineExecutor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Mixin(SoundEngine.class)
public class SoundEngineMixin {
    @Shadow
    @Final
    private Map<SoundInstance, ChannelAccess.ChannelHandle> instanceToChannel;
    @Shadow
    @Final
    private SoundEngineExecutor executor;

    /**
     * Lets notes play past the vanilla pitch range (0.5 to 2), up to what OpenAL allows.
     * The Mono copy that a Stereo note crossfades into with distance is included, so it plays at the note's pitch.
     * <p>Injects at HEAD: other mods' RETURN injections into this method (such as Citadel's) cancel it with the
     * vanilla clamped pitch, which would skip a RETURN injection of ours that comes after them.</p>
     */
    @Inject(
            method = "calculatePitch",
            at = @At("HEAD"),
            cancellable = true
    )
    private void songcraft_instruments$expandNoteSoundPitch(
            SoundInstance sound,
            CallbackInfoReturnable<Float> cir
    ) {
        if (sound instanceof NoteSoundInstance || sound instanceof HeldNoteSoundInstance
                || sound instanceof CrossfadeMonoSoundInstance) {
            cir.setReturnValue(sound.getPitch());
        }
    }

    /**
     * Fires once the sound's channel is created, but before it is set up and played
     * (on {@code instanceBySource.put(source, sound)}).
     */
    @ModifyArg(
            method = "play",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/google/common/collect/Multimap;put(Ljava/lang/Object;Ljava/lang/Object;)Z",
                    remap = false
            ),
            index = 1
    )
    private Object songcraft_instruments$trackMuffling(Object instance) {
        final SoundInstance sound = (SoundInstance) instance;
        UnderwaterMuffling.onSoundPlay(sound, instanceToChannel.get(sound));
        return instance;
    }

    @Inject(method = "tickNonPaused", at = @At("TAIL"))
    private void songcraft_instruments$updateMuffling(CallbackInfo ci) {
        UnderwaterMuffling.tick(instanceToChannel, executor);
    }
}
