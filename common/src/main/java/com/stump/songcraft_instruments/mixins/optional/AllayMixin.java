package com.stump.songcraft_instruments.mixins.optional;

import com.stump.songcraft_instruments.entity.IMusicListener;
import com.stump.songcraft_instruments.entity.MusicListeners;
import com.stump.songcraft_instruments.entity.performer.AllayBand;
import com.stump.songcraft_instruments.entity.performer.IBandAllay;
import com.stump.songcraft_instruments.entity.performer.MobPerformers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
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
 * <p>Also keeps allays playing along with a looper in their place in its band, looking at nearby players
 * (see {@link AllayBand}), quiets their humming while they play, and has allays holding an instrument spin less often
 * while they dance. Allays in a band spin in sync, timed by the world's clock rather than by when each began dancing.</p>
 */
@Mixin(Allay.class)
public abstract class AllayMixin implements IBandAllay {

    @Shadow
    private BlockPos jukeboxPos;

    @Shadow
    private float dancingAnimationTicks;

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
            && listener.songcraft_instruments$hearsMusic(MusicListeners.ALLAY_DANCE_RANGE
                + (songcraft_instruments$dancesToMusic ? MusicListeners.STAY_MARGIN : 0));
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

    /** Whether the allay plays along with a looper, synced so clients spin band members together */
    @Unique
    private static final EntityDataAccessor<Boolean> songcraft_instruments$PLAYING_ALONG =
        SynchedEntityData.defineId(Allay.class, EntityDataSerializers.BOOLEAN);

    @Inject(method = "defineSynchedData()V", at = @At("TAIL"))
    private void songcraft_instruments$definePlayingAlong(CallbackInfo ci) {
        ((Allay) (Object) this).getEntityData().define(songcraft_instruments$PLAYING_ALONG, false);
    }

    @Override
    public boolean songcraft_instruments$playsAlong() {
        return ((Allay) (Object) this).getEntityData().get(songcraft_instruments$PLAYING_ALONG);
    }

    @Inject(method = "customServerAiStep()V", at = @At("TAIL"), require = 0)
    private void songcraft_instruments$stayWithBand(CallbackInfo ci) {
        final Allay allay = (Allay) (Object) this;
        AllayBand.stayWithBand(allay);
        // Only sent to clients when it changes
        allay.getEntityData().set(songcraft_instruments$PLAYING_ALONG, AllayBand.isPlayingAlong(allay));
    }

    /** How long a dance loop of an allay holding an instrument is, in ticks: it spins once a loop, less often than vanilla's 55 */
    @Unique
    private static final float songcraft_instruments$INSTRUMENT_DANCE_LOOP = 200;
    /** How long a spin lasts, in ticks, as vanilla has it */
    @Unique
    private static final float songcraft_instruments$SPIN_TICKS = 15;

    @Inject(method = "isSpinning()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void songcraft_instruments$spinLessWithInstrument(CallbackInfoReturnable<Boolean> cir) {
        final Allay allay = (Allay) (Object) this;
        if (!MobPerformers.holdsInstrument(allay))
            return;

        // The world's clock is the same for every allay, so a band spins together
        final float loopTicks = songcraft_instruments$playsAlong()
            ? allay.level().getGameTime() : dancingAnimationTicks;
        cir.setReturnValue(loopTicks % songcraft_instruments$INSTRUMENT_DANCE_LOOP < songcraft_instruments$SPIN_TICKS);
    }

    /** Allays playing along with a looper don't hum over the music; they're heard through their instruments */
    @Inject(method = "getAmbientSound()Lnet/minecraft/sounds/SoundEvent;", at = @At("HEAD"), cancellable = true, require = 0)
    private void songcraft_instruments$quietWhilePlaying(CallbackInfoReturnable<SoundEvent> cir) {
        final Allay allay = (Allay) (Object) this;
        if (!allay.level().isClientSide && AllayBand.isPlayingAlong(allay))
            cir.setReturnValue(null);
    }
}
