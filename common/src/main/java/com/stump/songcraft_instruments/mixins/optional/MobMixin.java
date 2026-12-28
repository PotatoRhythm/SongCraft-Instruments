package com.stump.songcraft_instruments.mixins.optional;

import com.stump.songcraft_instruments.entity.IMusicListener;
import com.stump.songcraft_instruments.entity.ListeningReaction;
import com.stump.songcraft_instruments.entity.MusicListeners;
import com.stump.songcraft_instruments.entity.performer.AllayBand;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets mobs hear the notes played around them (see {@link MusicListeners}),
 * and has those listening stand still, turn their heads to the music, and react to it (see {@link ListeningReaction}).
 * <p>This is done right before the look control applies the look, after the mob's goals and brain chose where to look
 * and go, so it works the same for goal and brain mobs. Movement was already handed to the move control by then,
 * so it's stopped there too. Should another mod change that call, mobs just don't listen.</p>
 */
@Mixin(Mob.class)
public abstract class MobMixin extends LivingEntity implements IMusicListener {

    protected MobMixin(EntityType<? extends LivingEntity> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    @Shadow
    protected LookControl lookControl;

    @Unique
    private @Nullable Entity songcraft_instruments$performer;
    @Unique
    private @Nullable Vec3 songcraft_instruments$musicSource;
    @Unique
    private long songcraft_instruments$hearMusicUntil;

    /**
     * When the mob's attention runs out while listening, or -1 when it isn't listening,
     * and until when it ignores music once it got bored
     */
    @Unique
    private long songcraft_instruments$attentionEnd = -1, songcraft_instruments$boredUntil;

    /** Whether the mob is listening, and when it last did with nothing else coming up */
    @Unique
    private boolean songcraft_instruments$listening;
    @Unique
    private long songcraft_instruments$listenedAt;

    /** What the mob does while listening, or null if it never listened or has no reaction */
    @Unique
    private @Nullable ListeningReaction<?> songcraft_instruments$reaction;

    @Override
    public void songcraft_instruments$hearNote(final @Nullable Entity performer, final Vec3 source) {
        if (songcraft_instruments$hearsNearer(performer, source))
            return;
        songcraft_instruments$performer = performer;
        songcraft_instruments$musicSource = source;
        songcraft_instruments$hearMusicUntil = level().getGameTime() + MusicListeners.LISTEN_TICKS;
    }

    /**
     * @return Whether the mob already hears music from nearer by than a source out of its listening range,
     * which then doesn't draw it away
     */
    @Unique
    private boolean songcraft_instruments$hearsNearer(final @Nullable Entity performer, final Vec3 source) {
        if (((performer != null) && (performer == songcraft_instruments$performer))
                || source.closerThan(position(), MusicListeners.LISTEN_RANGE))
            return false;
        final Vec3 current = songcraft_instruments$musicSource();
        return (current != null) && (current.distanceToSqr(position()) < source.distanceToSqr(position()));
    }

    @Override
    public @Nullable Vec3 songcraft_instruments$musicSource() {
        if (songcraft_instruments$musicSource == null)
            return null;

        if (level().getGameTime() >= songcraft_instruments$hearMusicUntil) {
            songcraft_instruments$musicSource = null;
            songcraft_instruments$performer = null;
            return null;
        }

        final Entity performer = songcraft_instruments$performer;
        if ((performer != null) && !performer.isRemoved() && (performer.level() == level()))
            return performer.position();
        return songcraft_instruments$musicSource;
    }

    @Override
    public boolean songcraft_instruments$isListening() {
        return songcraft_instruments$listening;
    }

    /** @return Whether the mob listens to music this tick */
    @Unique
    private boolean songcraft_instruments$listens(final Mob self) {
        // Cheap way out for the many mobs that heard no music: every check below would return false without changing anything
        if ((songcraft_instruments$musicSource == null) && (songcraft_instruments$attentionEnd < 0))
            return false;
        if (songcraft_instruments$mustStop(self))
            return false;
        if (songcraft_instruments$musicSource() == null) {
            songcraft_instruments$attentionEnd = -1;
            return false;
        }

        // Anything else the mob is doing comes first too: following, other mods' AI...
        final boolean hasOtherGoal = MusicListeners.hasOtherGoal(self);
        final boolean isNear = songcraft_instruments$hearsMusic(
            MusicListeners.LISTEN_RANGE + (songcraft_instruments$listening ? MusicListeners.STAY_MARGIN : 0));
        final long now = level().getGameTime();
        if (!hasOtherGoal && isNear) {
            songcraft_instruments$listenedAt = now;
            return songcraft_instruments$paysAttention();
        }
        // But if that's over soon and doesn't take the mob anywhere, it goes on listening meanwhile
        if (songcraft_instruments$listening && !(hasOtherGoal && songcraft_instruments$isOnItsWay(self))
                && (now - songcraft_instruments$listenedAt < MusicListeners.INTERRUPTION_TICKS))
            return true;
        if (!isNear)
            songcraft_instruments$attentionEnd = -1;
        return false;
    }

    /** @return Whether the mob is up to something that ends its listening at once */
    @Unique
    private boolean songcraft_instruments$mustStop(final Mob self) {
        // Allays playing in a looper's band are performing, not listening: they face their audience (see AllayBand),
        // rather than turning to each bandmate who plays a note
        if (AllayBand.isPlayingAlong(self))
            return true;
        if (MusicListeners.isHostile(self) || (self.getTarget() != null) || isSleeping())
            return true;
        // Fleeing comes first: mobs hurt in the last 5 seconds (vanilla forgets the attacker then)
        if (getLastHurtByMob() != null)
            return true;
        if ((self instanceof AbstractVillager villager) && villager.isTrading())
            return true;
        // Working, going to bed, admiring gold...
        return MusicListeners.isBusy(self);
    }

    /** @return Whether the mob's goals have it go somewhere, other than wander about */
    @Unique
    private boolean songcraft_instruments$isOnItsWay(final Mob self) {
        return (!self.getNavigation().isDone() || (xxa != 0) || (zza != 0)) && !MusicListeners.isWandering(self);
    }

    /**
     * Mobs listen for a while, then get bored and go about their business for a while before music draws them in again,
     * so music can't keep them still for good
     * @return Whether the mob still pays attention to the music it hears
     */
    @Unique
    private boolean songcraft_instruments$paysAttention() {
        final long now = level().getGameTime();
        if (now < songcraft_instruments$boredUntil)
            return false;

        if (songcraft_instruments$attentionEnd < 0) {
            songcraft_instruments$attentionEnd = now + Mth.nextInt(getRandom(),
                MusicListeners.MIN_ATTENTION_TICKS, MusicListeners.MAX_ATTENTION_TICKS);
        } else if (now >= songcraft_instruments$attentionEnd) {
            songcraft_instruments$attentionEnd = -1;
            songcraft_instruments$boredUntil = now + Mth.nextInt(getRandom(),
                MusicListeners.MIN_BORED_TICKS, MusicListeners.MAX_BORED_TICKS);
            return false;
        }
        return true;
    }

    @Inject(
        method = "serverAiStep()V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/control/LookControl;tick()V"),
        require = 0
    )
    private void songcraft_instruments$listenToMusic(CallbackInfo ci) {
        final Mob self = (Mob) (Object) this;
        final boolean listening = songcraft_instruments$listens(self);
        songcraft_instruments$listening = listening;

        if (listening)
            songcraft_instruments$listen(self);

        if (listening && (songcraft_instruments$reaction == null))
            songcraft_instruments$reaction = ListeningReaction.of(self);
        if (songcraft_instruments$reaction != null)
            songcraft_instruments$reaction.tick(listening);
    }

    /** Has the mob stand still and look at the music */
    @Unique
    private void songcraft_instruments$listen(final Mob self) {
        // Stands still to listen, unless it's riding or ridden, or led on a lead
        if (!isPassenger() && !isVehicle() && !self.isLeashed()) {
            self.getNavigation().stop();
            setSpeed(0);
            self.setXxa(0);
            self.setYya(0);
            self.setZza(0);
        }

        final Entity performer = songcraft_instruments$performer;
        if ((performer != null) && !performer.isRemoved() && (performer.level() == level()))
            lookControl.setLookAt(performer);
        else
            lookControl.setLookAt(songcraft_instruments$musicSource);
    }
}
