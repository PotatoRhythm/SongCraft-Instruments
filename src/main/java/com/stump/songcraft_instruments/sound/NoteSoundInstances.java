package com.stump.songcraft_instruments.sound;

import com.stump.songcraft_instruments.sound.held.InitiatorID;

import java.util.ArrayList;
import java.util.List;

public class NoteSoundInstances {

    private static final List<NoteSoundInstance> INSTANCES = new ArrayList<>();

    public static void add(NoteSoundInstance instance) {
        INSTANCES.add(instance);
    }

    public static void remove(NoteSoundInstance instance) {
        INSTANCES.remove(instance);
    }

    public static void dampenAll(final int initiatorId) {
        NearestCopyFilter.flush();
        for (NoteSoundInstance instance : new ArrayList<>(INSTANCES)) {
            if (instance.getInitiatorId().orElse(-1) == initiatorId) {
                instance.dampen();
            }
        }
    }

    public static void dampenAll(final InitiatorID initiatorId) {
        NearestCopyFilter.flush();
        for (NoteSoundInstance instance : new ArrayList<>(INSTANCES)) {
            if (instance.getOInitiatorId().map(initiatorId::equals).orElse(false)) {
                instance.dampen();
            }
        }
    }

    /**
     * Fades out the notes of the given sound and pitch played by an initiator, including speakers' relays of them
     * @param entityId The ID of the player who played them, or -1 if no player did
     * @param source Who played them; relays are played under this initiator
     */
    public static void release(final int entityId, final InitiatorID source, final NoteSound sound, final int pitch) {
        // A note arriving in the same frame as its release is still released
        NearestCopyFilter.flush();
        for (NoteSoundInstance instance : new ArrayList<>(INSTANCES)) {
            if ((instance.getNotePitch() != pitch) || !instance.getNoteSound().equals(sound))
                continue;

            final boolean byEntity = (entityId != -1) && (instance.getInitiatorId().orElse(-1) == entityId);
            if (byEntity || instance.getOInitiatorId().map(source::equals).orElse(false))
                instance.dampen();
        }
    }

    public static void clear() {
        NearestCopyFilter.discard();
        for (NoteSoundInstance instance : new ArrayList<>(INSTANCES)) {
            instance.stopNote();
        }

        INSTANCES.clear();
    }
}