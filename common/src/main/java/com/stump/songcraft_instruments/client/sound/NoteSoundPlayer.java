package com.stump.songcraft_instruments.client.sound;

import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.particle.ColorSetManager;
import com.stump.songcraft_instruments.client.particle.NoteParticleSource;
import com.stump.songcraft_instruments.client.util.ClientUtil;
import com.stump.songcraft_instruments.event.ModEvents;
import com.stump.songcraft_instruments.event.NoteSoundPlayedEvent;
import com.stump.songcraft_instruments.networking.buttonidentifier.NoteButtonIdentifier;
import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * How {@link NoteSound}s are played on the client. Kept out of that class because servers load it as well,
 * and would crash on the client's classes in here.
 */
public abstract class NoteSoundPlayer {

    /**
     * @return The position sounds are heard from
     */
    public static Vec3 listenerPos() {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
    }
    /**
     * Measured from the camera rather than the player's body, so how a note is played (Stereo, in the head, or positioned)
     * agrees with where it is heard from, even when the camera is detached from the body (third person, free camera mods).
     * @return The squared distance from where sounds are heard to the given position
     */
    public static double listenerDistSqr(final Vec3 pos) {
        return listenerPos().distanceToSqr(pos);
    }
    private static Optional<Integer> localPlayerId() {
        return Optional.of(Minecraft.getInstance().player.getId());
    }

    /**
     * Plays a note the server sent. Will also stop the client's background music per preference.
     * @param initiatorId The ID of the player who initiated the sound. Empty for when it wasn't a player.
     * @param meta Additional metadata of the Note Sound being played
     */
    public static void playFromServer(NoteSound note, Optional<Integer> initiatorId, Optional<InitiatorID> oInitiatorId,
                                      NoteSoundMetadata meta) {
        final Minecraft minecraft = Minecraft.getInstance();
        final Player player = minecraft.player;

        final Level level = minecraft.level;
        final Entity initiator = initiatorId.map(level::getEntity).orElse(null);

        final double playDistSqr = listenerDistSqr(meta.pos().getCenter());
        ClientUtil.stopMusicIfClose(playDistSqr);

        ModEvents.post(initiator == null
                ? new NoteSoundPlayedEvent(level, note, meta)
                : new NoteSoundPlayedEvent(initiator, note, meta)
        );

        if (initiator != null)
            NoteParticleSource.spawn(level, initiator, meta.particleColor());

        final boolean serverAudioEnabled = ModClientConfigs.SERVER_AUDIO.get();
        if (!serverAudioEnabled) {
            // Do not play for oneself.
            if (player.equals(initiator))
                return;
        }

        final float mcPitch = NoteSound.getPitchByNoteOffset(NoteSound.clampPlayPitch(meta.pitch()));

        // Relays of the note (by a looper's or player's speakers) share all but the position.
        // A player's own copy names them by entity ID, while relays name them by initiator ID
        final InitiatorID source = oInitiatorId.orElseGet(() ->
                new InitiatorID("entity", String.valueOf(initiatorId.orElse(-1))));
        NearestCopyFilter.offer(
                new RelayKey(note, meta.pitch(), meta.volume(), meta.instrumentId(), source),
                playDistSqr,
                source,
                (dropped) -> play(note, mcPitch, meta, playDistSqr, initiatorId, oInitiatorId)
        );
    }
    private record RelayKey(NoteSound sound, int pitch, int volume, ResourceLocation instrumentId,
                            InitiatorID source) {}

    /**
     * Plays the note locally. Treats the given {@code pitch} as a Minecraft pitch.
     */
    public static void play(NoteSound note, float pitch, NoteSoundMetadata meta, double playDistSqr,
            Optional<Integer> initiatorId, Optional<InitiatorID> oInitiatorId) {
        final Minecraft minecraft = Minecraft.getInstance();
        final SoundEvent sound = note.getByDistance(playDistSqr);

        if (sound == null)
            return;

        final NoteSoundInstance instance = new NoteSoundInstance(
                note,
                pitch,
                meta,
                playDistSqr,
                initiatorId,
                oInitiatorId
        );

        minecraft.getSoundManager().play(instance);
        instance.getMonoCrossfade().ifPresent(minecraft.getSoundManager()::play);
        NoteSoundInstances.add(instance);
    }

    /**
     * <p>Plays the note locally, as the player's own.</p>
     * Treats the given {@code notePitch} as a note offset pitch,
     * thus performs a conversion from note offset pitch to Minecraft pitch.
     * @see NoteSound#getPitchByNoteOffset
     */
    public static void playAsLocalPlayer(NoteSound note, int notePitch, float volume, BlockPos pos, double playDistSqr,
            ResourceLocation instrumentId, Optional<NoteButtonIdentifier> noteIdentifier) {
        final NoteSoundMetadata meta = new NoteSoundMetadata(
                pos,
                notePitch,
                (int)(volume * 100),
                ColorSetManager.getNoteRGB(note.gridIndex(), notePitch),
                instrumentId,
                noteIdentifier
        );

        final float mcPitch = NoteSound.getPitchByNoteOffset(NoteSound.clampPlayPitch(notePitch));
        play(note, mcPitch, meta, playDistSqr, localPlayerId(), Optional.empty());
    }

    /**
     * Plays the note locally, as the player's own. Treats the given {@code pitch} as a Minecraft pitch.
     */
    public static void playAsLocalPlayer(NoteSound note, float pitch, float volume, BlockPos pos) {
        final NoteSoundMetadata meta = new NoteSoundMetadata(
                pos,
                0,
                (int)(volume * 100),
                ColorSetManager.getNoteRGB(note.gridIndex(), 0),
                note.baseSoundLocation,
                Optional.empty()
        );

        play(note, pitch, meta, listenerDistSqr(pos.getCenter()), localPlayerId(), Optional.empty());
    }
}
