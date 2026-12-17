package com.stump.songcraft_instruments.mixins.optional;

import com.stump.songcraft_instruments.entity.IMusicListener;
import com.stump.songcraft_instruments.entity.MusicListeners;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.allay.Allay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Has allays dance to music played near them, as they do to a jukebox.
 * Dancing is the allay's own synced state, so it can be duplicated with an amethyst shard while dancing to music too.
 * <p>A jukebox that starts playing takes over the dance, so the allay keeps dancing to it once the music stops.</p>
 */
@Mixin(Allay.class)
public abstract class AllayMixin {

    @Shadow
    private BlockPos jukeboxPos;

    @Shadow
    public abstract boolean isDancing();
    @Shadow
    public abstract void setDancing(boolean pDancing);

    /** Whether the allay dances to music rather than to a jukebox */
    @Unique
    private boolean songcraft_instruments$dancesToMusic;

    @Unique
    private boolean songcraft_instruments$hearsMusic() {
        // Allays only hear music through MobMixin, which another mod may keep from applying
        return ((Object) this instanceof IMusicListener listener)
            && listener.songcraft_instruments$hearsMusic(MusicListeners.ALLAY_DANCE_RANGE);
    }

    @Inject(method = "aiStep()V", at = @At("HEAD"), require = 0)
    private void songcraft_instruments$danceToMusic(CallbackInfo ci) {
        if (((Allay) (Object) this).level().isClientSide || isDancing() || (jukeboxPos != null))
            return;

        if (songcraft_instruments$hearsMusic()) {
            setDancing(true);
            songcraft_instruments$dancesToMusic = isDancing();
        }
    }

    @Inject(method = "shouldStopDancing()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void songcraft_instruments$keepDancingToMusic(CallbackInfoReturnable<Boolean> cir) {
        if (!songcraft_instruments$dancesToMusic)
            return;

        if (songcraft_instruments$hearsMusic())
            cir.setReturnValue(false);
        else
            songcraft_instruments$dancesToMusic = false;
    }

    @Inject(method = "setJukeboxPlaying(Lnet/minecraft/core/BlockPos;Z)V", at = @At("HEAD"), require = 0)
    private void songcraft_instruments$jukeboxTakesOver(BlockPos pJukeboxPos, boolean pJukeboxPlaying, CallbackInfo ci) {
        // The allay is already dancing, so the jukebox would not be remembered otherwise
        if (pJukeboxPlaying && songcraft_instruments$dancesToMusic) {
            songcraft_instruments$dancesToMusic = false;
            jukeboxPos = pJukeboxPos;
        }
    }
}
