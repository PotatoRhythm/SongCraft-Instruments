package com.stump.songcraft_instruments.event;

import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import com.stump.songcraft_instruments.sound.NoteSound;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * An event fired when a {@link NoteSound} has been produced.
 * Listened to through {@link ModEvents}
 */
public class NoteSoundPlayedEvent extends InstrumentPlayedEvent<NoteSound> {
    public NoteSoundPlayedEvent(Level level, NoteSound sound, NoteSoundMetadata soundMeta) {
        super(level, sound, soundMeta);
    }

    public NoteSoundPlayedEvent(Entity initiator, NoteSound sound, NoteSoundMetadata soundMeta) {
        super(initiator, sound, soundMeta);
    }
}
