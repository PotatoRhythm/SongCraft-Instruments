package com.stump.songcraft_instruments.client.sound;

import com.stump.songcraft_instruments.client.particle.NoteParticleSource;
import com.stump.songcraft_instruments.client.util.ClientUtil;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound.Phase;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public class HeldNoteSoundInstance extends AbstractTickableSoundInstance
        implements DampenableSoundInstance, WorldOriginSoundInstance {
    /**
     * How much longer the release of a short note is, compared to what {@link HeldNoteSound#fullHoldFadeoutTime} alone
     * would make it. Notes held long enough for their full fade out are not affected.
     */
    private static final float QUICK_RELEASE_STRETCH = 1.44f;

    public final HeldNoteSound heldSoundContainer;
    public final HeldNoteSound.Phase phase;
    private int particleTimer = 10;

    public final ResourceLocation instrumentId;

    public final Optional<Entity> initiator;
    public final InitiatorID initiatorId;
    /**
     * The initiators of other copies of this note that were dropped in favor of this one, see {@link NearestCopyFilter}.
     * The note is also stored under these, so their releases and dampens reach it.
     */
    private final Set<InitiatorID> mergedInitiators = new HashSet<>();

    /**
     * The origin of the sound. May be empty
     * for the initiator's position.
     */
    public final Optional<BlockPos> soundOrigin;
    public final int notePitch;
    public final int particleColor;
    private final float startVolume;

    private boolean released;
    private boolean dampened;
    /**
     * Whether this note was already released, and still ringing, when it was dampened
     */
    private boolean releasedBeforeDampen;

    /**
     * A positioned Mono sound this Stereo sound crossfades into with distance.
     * Null when this sound is not Stereo.
     */
    private @Nullable CrossfadeMonoSoundInstance monoCrossfade;
    private Vec3 crossfadePos;
    /**
     * The distance-based volume multiplier of this sound, applied on top of {@link #volume}
     */
    private float distanceGain = 1;

    /**
     * @param initiator The initiator of the sound. Empty for a non-player initiator.
     *                  Value must be present if {@code soundOrigin} is empty.
     * @param soundOrigin The block position of where the sound was originated from.
     *                    Value must be present if {@code initiator} is empty.
     */
    protected HeldNoteSoundInstance(HeldNoteSound heldSoundContainer, HeldNoteSound.Phase phase,
                                    int notePitch, int particleColor, float startVolume, float volume,
                                    @Nullable Entity initiator, @Nullable BlockPos soundOrigin,
                                    InitiatorID initiatorId, ResourceLocation instrumentId,
                                    int timeAlive, boolean released) {
        super(
            heldSoundContainer.getSound(phase).getByDistance(distFromSourceSqr(soundOrigin, initiator)),
            NoteSound.INSTRUMENT_SOUND_SOURCE,
            SoundInstance.createUnseededRandom()
        );

        this.initiatorId = initiatorId;
        this.instrumentId = instrumentId;

        this.heldSoundContainer = heldSoundContainer;
        this.phase = phase;
        this.overallTimeAlive = timeAlive;

        this.initiator = Optional.ofNullable(initiator);
        this.soundOrigin = Optional.ofNullable(soundOrigin);

        this.startVolume = startVolume;
        this.volume = volume;
        this.notePitch = notePitch;
        this.particleColor = particleColor;
        this.pitch = NoteSound.getPitchByNoteOffset(notePitch);

        this.released = released;


        final NoteSound sound = heldSoundContainer.getSound(phase);
        if (sound.usesStereo(distFromSourceSqr())) {
            // Stereo plays in the listener's head, and crossfades into a positioned Mono with distance
            attenuation = Attenuation.NONE;
            relative = true;
            x = y = z = 0;

            monoCrossfade = new CrossfadeMonoSoundInstance(sound.getMono(), this, pitch);
            crossfadePos = getSourcePos();
            updateCrossfade();
        } else if (distFromSourceSqr() < Mth.square(NoteSound.LOCAL_RANGE)) {
            // Very close; play relative
            attenuation = Attenuation.NONE;
            relative = true;
            x = y = z = 0;
        } else {
            // Not close; play local
            attenuation = Attenuation.LINEAR;
            relative = false;

            this.soundOrigin.ifPresentOrElse(
                (loc) -> {
                    x = loc.getX();
                    y = loc.getY();
                    z = loc.getZ();
                },
                this::toInitiatorPos
            );
        }
    }

    /**
     * A held note sound instance for 3rd party trigger
     * @param initiator The initiator of the sound. Empty for a non-player initiator.
     *                  Value must be present if {@code soundOrigin} is empty.
     * @param soundOrigin The block position of where the sound was originated from.
     *                    Value must be present if {@code initiator} is empty.
     */
    public HeldNoteSoundInstance(HeldNoteSound heldSoundContainer, HeldNoteSound.Phase phase,
                                 int notePitch, int particleColor, float startVolume, float volume,
                                 @Nullable Entity initiator, @Nullable BlockPos soundOrigin,
                                 InitiatorID initiatorId, ResourceLocation instrumentId) {
        this(
            heldSoundContainer,
            phase, notePitch, particleColor, startVolume, volume,
            initiator, soundOrigin, initiatorId, instrumentId,
            0, false
        );
    }


    public void queueAndAddInstance() {
        Minecraft.getInstance().getSoundManager().queueTickingSound(this);
        if (monoCrossfade != null)
            Minecraft.getInstance().getSoundManager().queueTickingSound(monoCrossfade);
        ClientUtil.stopMusicIfClose(
            soundOrigin.orElseGet(initiator.map(Entity::blockPosition)::get)
        );
        addSoundInstance();
    }

    /**
     * Adds a new held sound to the cached held sounds.
     * Its identifier will either be the initiator's UUID
     * or the block position string.
     */
    public void addSoundInstance() {
        HeldNoteSounds.put(initiatorId, heldSoundContainer, notePitch, this);
        mergedInitiators.forEach((merged) -> HeldNoteSounds.put(merged, heldSoundContainer, notePitch, this));
    }
    protected void removeSoundInstance() {
        HeldNoteSounds.release(initiatorId, heldSoundContainer, notePitch, this);
        mergedInitiators.forEach((merged) -> HeldNoteSounds.release(merged, heldSoundContainer, notePitch, this));
    }

    /**
     * Also stores this note under the given initiators. Must be called before {@link #queueAndAddInstance()}
     */
    public void addMergedInitiators(final Set<InitiatorID> initiators) {
        mergedInitiators.addAll(initiators);
    }

    /**
     * Marks this held sound as being released
     */
    public void setReleased() {
        if (released)
            return;

        this.released = true;
        HeldNoteSounds.addFading(this);

        // Play release sound, if applicable.
        // Only a 'hold' sound type may play a release.
        if (phase == Phase.HOLD) {

            if (heldSoundContainer.release() != null) {
                final Vec3 pos = getSourcePos();

                NoteSoundPlayer.playAsLocalPlayer(
                    heldSoundContainer.release(), pitch, volume,
                    new BlockPos((int) pos.x, (int) pos.y, (int) pos.z)
                );
            }

        }
    }

    @Override
    public void dampen() {
        if (dampened)
            return;

        // A released note is still ringing, so it can be dampened too
        releasedBeforeDampen = released;
        dampened = true;
        released = true;
    }

    /**
     * @return Whether this note was played by the given initiator, or stands in for a copy that was
     */
    public boolean isFrom(final InitiatorID initiatorId) {
        return this.initiatorId.equals(initiatorId) || mergedInitiators.contains(initiatorId);
    }

    /**
     * @return The squared distance from the camera (where sounds are heard) to the sound's source
     * @see NoteSoundPlayer#listenerDistSqr
     */
    public static double distFromSourceSqr(@Nullable BlockPos soundOrigin, @Nullable Entity initiator) {
        return NoteSoundPlayer.listenerDistSqr(getSourcePos(soundOrigin, initiator));
    }
    public double distFromSourceSqr() {
        return NoteSoundPlayer.listenerDistSqr(getSourcePos());
    }

    protected static Vec3 getSourcePos(@Nullable BlockPos soundOrigin, @Nullable Entity initiator) {
        return (soundOrigin == null) ? initiator.position() : soundOrigin.getCenter();
    }
    protected Vec3 getSourcePos() {
        return getSourcePos(soundOrigin.orElse(null), initiator.orElse(null));
    }

    @Override
    public @Nullable Entity getOriginEntity() {
        return soundOrigin.isEmpty() ? initiator.orElse(null) : null;
    }

    @Override
    public Vec3 getWorldOrigin() {
        if (!relative)
            return new Vec3(x, y, z);

        // A released Stereo sound stays where it was "blown", same as its crossfade
        return (crossfadePos != null) ? crossfadePos : getSourcePos();
    }


    protected int timeAlive = 0, overallTimeAlive;
    @Override
    public void tick() {
        toInitiatorPos();

        handleChainHolding();

        if (released) {
            float fadeOutMultiplier = 1;
            float fhft = heldSoundContainer.fullHoldFadeoutTime() * 20;

            // Lesser the significance of hold in the first FULL_HOLD_FADE_OUT_TIME ticks
            // Basically fade in the fade out
            if (overallTimeAlive < fhft) {
                fadeOutMultiplier = (phase == Phase.HOLD)
                    ? Math.max(1, fhft / (overallTimeAlive + 1) / QUICK_RELEASE_STRETCH)
                    : (1 / QUICK_RELEASE_STRETCH);
            }

            float fadeOut = heldSoundContainer.releaseFadeOut() * fadeOutMultiplier;
            if (dampened) {
                // Same length as non-held notes, but never slower than a release that already began
                final float dampenFadeOut = startVolume / (NoteSoundInstance.FADE_TIME * 20);
                fadeOut = releasedBeforeDampen ? Math.max(fadeOut, dampenFadeOut) : dampenFadeOut;
            }

            volume -= fadeOut;
            if (volume <= 0) {
                stopHeld();
                return;
            }
        } else {
            if (phase == Phase.HOLD) {
                if (++particleTimer >= 10) {
                    particleTimer = 0;
                    spawnNoteParticle();
                }
            }
        }

        updateCrossfade();

        timeAlive++;
        overallTimeAlive++;
    }

    /**
     * Fades the Stereo sound with distance, and hands the rest of the volume to the Mono crossfade
     */
    protected void updateCrossfade() {
        if (monoCrossfade == null)
            return;

        // Same as toInitiatorPos: a released sound stays where it was "blown"
        if (!released)
            crossfadePos = getSourcePos();

        final double dist = NoteSoundPlayer.listenerPos().distanceTo(crossfadePos);
        distanceGain = NoteSound.stereoGain(dist);
        monoCrossfade.update(crossfadePos, volume * NoteSound.crossfadeMonoGain(dist));
    }

    protected boolean chainedHolding = false;
    protected void handleChainHolding() {
        if (chainedHolding || (pitch == 0)) // if, for some reason, ig
            return;

        switch (phase) {
            case ATTACK: {
                // Attack wants to chain the first hold:
                if (timeAlive == (int)(heldSoundContainer.holdDelay() * 20)) {
                    queueHoldPhase(false);
                    chainedHolding = true;
                }
                break;
            }
            case HOLD: {
                // Hold wants to chain the next hold:
                if ((timeAlive * pitch) >= (int)((heldSoundContainer.holdDuration() + heldSoundContainer.chainedHoldDelay()) * 20)) {
                    queueHoldPhase(heldSoundContainer.decay() > 0);
                    chainedHolding = true;

                    // We now don't need to cache it anymore.
                    removeSoundInstance();
                }
                break;
            }
        }
    }

    protected void queueHoldPhase(final boolean decreaseVol) {
        float decay = decreaseVol ? (heldSoundContainer.decay() * startVolume) : 0;
        float nextVolume = volume - decay;
        if (nextVolume <= 0)
            return;

        final HeldNoteSoundInstance next = new HeldNoteSoundInstance(
            heldSoundContainer, Phase.HOLD, notePitch, particleColor, startVolume, nextVolume,
            initiator.orElse(null), soundOrigin.orElse(null),
            initiatorId, instrumentId,
            overallTimeAlive, released
        );
        next.addMergedInitiators(mergedInitiators);
        next.dampened = dampened;
        next.releasedBeforeDampen = releasedBeforeDampen;
        if (released)
            HeldNoteSounds.addFading(next);
        next.queueAndAddInstance();
    }

    protected void toInitiatorPos() {
        if (relative)
            return;
        if (soundOrigin.isPresent() || initiator.isEmpty())
            return;
        // "Blown air" at the same location
        if (released)
            return;

        x = initiator.get().getX();
        y = initiator.get().getY();
        z = initiator.get().getZ();
    }

    /**
     * A Stereo note is silent once the camera moves out of Stereo range, and the engine skips a sound that starts silent.
     * A skipped note never ticks, so it would never chain its hold and only its attack would be heard (through the Mono crossfade).
     * <p>Only a note silenced by distance starts: a muted one (its volume or sound category at 0) is still skipped,
     * so it takes no channel (nor any Sound Physics processing).</p>
     */
    @Override
    public boolean canStartSilent() {
        return (monoCrossfade != null) && (volume > 0)
            && (Minecraft.getInstance().options.getSoundSourceVolume(getSource()) > 0);
    }

    // The parent applies the volume defined in sounds.json, which balances instruments and notes
    @Override
    public float getVolume() {
        return super.getVolume() * distanceGain;
    }
    /**
     * @return The volume of this note, without any distance-based fading
     */
    public float getBaseVolume() {
        return volume;
    }
    @Override
    public float getPitch() {
        return pitch;
    }

    // For some reason 'stop' is final...
    public void stopHeld() {
        stop();
        removeSoundInstance();
        HeldNoteSounds.removeFading(this);
    }

    private void spawnNoteParticle() {
        if (initiator.isEmpty())
            return;

        var level = Minecraft.getInstance().level;
        if (level == null)
            return;

        NoteParticleSource.spawn(level, initiator.get(), particleColor);
    }
}
