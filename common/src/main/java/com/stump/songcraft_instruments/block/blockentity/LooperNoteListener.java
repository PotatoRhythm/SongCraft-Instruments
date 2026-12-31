package com.stump.songcraft_instruments.block.blockentity;

import com.stump.songcraft_instruments.block.blockentity.looper.LooperConnections;
import com.stump.songcraft_instruments.event.HeldNoteSoundPlayedEvent;
import com.stump.songcraft_instruments.event.InstrumentPlayedEvent;
import com.stump.songcraft_instruments.event.NoteSoundPlayedEvent;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldSoundPhase;
import com.stump.songcraft_instruments.sound.held.HeldNoteID;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Listens to instrument played events
 * and writes it to a matching looper.
 */
public class LooperNoteListener {

    public static void onNoteSoundPlayed(final NoteSoundPlayedEvent event) {
        getMatchingLooper(event, null).ifPresent(looperBE -> {
            int rgb = event.soundMeta().particleColor();
            looperBE.writer().writeNote(
                    event.sound(),
                    event.soundMeta(),
                    looperBE.getTicks(),
                    rgb,
                    getPlayer(event).getUUID()
            );
        });
    }

    public static void onHeldNoteSoundPlayed(final HeldNoteSoundPlayedEvent event) {
        getMatchingLooper(event, (event.phase == HeldSoundPhase.RELEASE) ? event.noteID() : null).ifPresent(looperBE -> {
            int rgb = event.soundMeta().particleColor();
            looperBE.writer().writeHeldNote(
                    event.noteID(),
                    event.phase,
                    event.soundMeta(),
                    looperBE.getTicks(),
                    rgb,
                    getPlayer(event).getUUID()
            );
        });
    }

    private static Player getPlayer(final InstrumentPlayedEvent<?> event) {
        return (Player) event.entityInfo().get().entity;
    }


    /**
     * @param released The held note that the event ends, if it does
     * @return The looper matching the provided event
     */
    private static Optional<LooperBlockEntity> getMatchingLooper(final InstrumentPlayedEvent<?> event,
                                                                 final @Nullable HeldNoteID released) {
        // Only get player events
        if (!event.isByPlayer())
            return Optional.empty();

        final Player player = (Player) event.entityInfo().get().entity;

        if (event.level().isClientSide)
            return Optional.empty();


        final Level level = player.level();

        // Participants are recorded on whichever instrument they play
        final Optional<LooperBlockEntity> groupLooper = LooperConnections.getGroupSessionLooper(player);
        if (groupLooper.isEmpty())
            return Optional.empty();

        final LooperBlockEntity looperBE = groupLooper.get();
        if (!looperBE.isWritable() || looperBE.writer().isCapped(level))
            return Optional.empty();

        if (released != null) {
            // Only the end of a recorded note is recorded: that of one started before the recording must not start it.
            // It is even when out of range by then, or the note would never end on the record
            if (!looperBE.writer().isHolding(released))
                return Optional.empty();
        } else if (!looperBE.session().isInRecordRange(player)) {
            // Out of range participants remain in the session, but are not recorded
            return Optional.empty();
        }

        return looperBE.session().acceptGroupNote() ? groupLooper : Optional.empty();
    }
}
