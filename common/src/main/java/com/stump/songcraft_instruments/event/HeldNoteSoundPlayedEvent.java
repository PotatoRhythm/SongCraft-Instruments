package com.stump.songcraft_instruments.event;

import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldSoundPhase;
import com.stump.songcraft_instruments.sound.held.HeldNoteID;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * An event fired when a {@link HeldNoteSound} has been produced.
 * Listened to through {@link ModEvents}
 */
public class HeldNoteSoundPlayedEvent extends InstrumentPlayedEvent<HeldNoteSound> {
    public final HeldSoundPhase phase;
    /**
     * The ID of the sound initiator.
     * Can be used to access held sound instances from
     * {@link com.stump.songcraft_instruments.client.sound.HeldNoteSounds}.
     */
    public final InitiatorID initiatorID;

    public HeldNoteSoundPlayedEvent(Level level, HeldNoteSound sound, NoteSoundMetadata soundMeta,
                                    HeldSoundPhase phase, InitiatorID initiatorID) {
        super(level, sound, soundMeta);
        this.phase = phase;
        this.initiatorID = initiatorID;
    }
    public HeldNoteSoundPlayedEvent(Entity initiator, HeldNoteSound sound, NoteSoundMetadata soundMeta,
                                    HeldSoundPhase phase, InitiatorID initiatorID) {
        super(initiator, sound, soundMeta);
        this.phase = phase;
        this.initiatorID = initiatorID;
    }

    public HeldNoteID noteID() {
        return new HeldNoteID(initiatorID, sound(), soundMeta().pitch());
    }
}
