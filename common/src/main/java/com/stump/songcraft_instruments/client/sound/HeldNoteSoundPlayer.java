package com.stump.songcraft_instruments.client.sound;

import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.event.HeldNoteSoundPlayedEvent;
import com.stump.songcraft_instruments.event.ModEvents;
import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldSoundPhase;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound.Phase;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * How {@link HeldNoteSound}s are played on the client. Kept out of that class because servers load it as well,
 * and would crash on the client's classes in here.
 */
public abstract class HeldNoteSoundPlayer {

    /**
     * Starts a held note as the player's own
     */
    public static void startAsLocalPlayer(HeldNoteSound note, int notePitch, int particleColor, float volume,
                                          ResourceLocation instrumentId) {
        final Player player = Minecraft.getInstance().player;
        new HeldNoteSoundInstance(
            note, Phase.ATTACK,
            notePitch, particleColor, volume, volume,
            player, null,
            InitiatorID.fromEntity(player), instrumentId
        ).queueAndAddInstance();
    }

    /**
     * Plays or releases a held note the server sent
     * @param initiatorId The ID of the entity who initiated the sound. Empty for when it wasn't an entity.
     * @param oInitiatorId The initiator ID of the non-player initiator.
     * @param meta Additional metadata of the Note Sound being played
     */
    public static void playFromServer(HeldNoteSound note, Optional<Integer> initiatorId, Optional<InitiatorID> oInitiatorId,
                                      NoteSoundMetadata meta, HeldSoundPhase phase) {
        final Player localPlayer = Minecraft.getInstance().player;
        final Level level = localPlayer.level();

        final InitiatorID _initiatorID = InitiatorID.getEither(level, initiatorId, oInitiatorId);

        if (initiatorId.isPresent()) {
            final Entity initiator = level.getEntity(initiatorId.get());

            // A note can be released after the entity holding it is gone, such as a mob that died mid-note
            if (initiator != null)
                ModEvents.post(
                    new HeldNoteSoundPlayedEvent(initiator, note, meta, phase, _initiatorID)
                );

            final boolean serverAudioEnabled = ModClientConfigs.SERVER_AUDIO.get();
            if (!serverAudioEnabled) {
                // Do not play for oneself.
                if (localPlayer.equals(initiator))
                    return;
            }
        }

        ModEvents.post(
            new HeldNoteSoundPlayedEvent(level, note, meta, phase, _initiatorID)
        );


        switch (phase) {
            case ATTACK -> attack(note, _initiatorID, meta);
            case RELEASE -> HeldNoteSounds.release(_initiatorID, note, meta.pitch());
        }
    }

    private static void attack(HeldNoteSound note, InitiatorID initiatorID, NoteSoundMetadata meta) {
        // Play as an entity, or as other
        final @Nullable Entity initiator = initiatorID.type().equals("entity")
            ? Minecraft.getInstance().level.getEntity(Integer.parseInt(initiatorID.identifier()))
            : null;
        final @Nullable BlockPos pos = (initiator == null) ? meta.pos() : null;
        if (initiator == null && initiatorID.type().equals("entity"))
            return;

        // Speakers relay held notes with their own initiator, so copies are matched by everything else
        NearestCopyFilter.offer(
            new RelayKey(note, meta.pitch(), meta.volume(), meta.particleColor(), meta.instrumentId()),
            HeldNoteSoundInstance.distFromSourceSqr(pos, initiator),
            initiatorID,
            (dropped) -> {
                final HeldNoteSoundInstance instance = new HeldNoteSoundInstance(
                    note, Phase.ATTACK,
                    meta.pitch(), meta.particleColor(), meta.volume() / 100f, meta.volume() / 100f,
                    initiator, pos,
                    initiatorID, meta.instrumentId()
                );
                // Releasing or dampening any of the dropped copies does so to the one played
                instance.addMergedInitiators(dropped);
                instance.queueAndAddInstance();
            }
        );
    }
    private record RelayKey(HeldNoteSound sound, int pitch, int volume, int particleColor,
                            ResourceLocation instrumentId) {}
}
