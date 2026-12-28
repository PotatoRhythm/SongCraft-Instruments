package com.stump.songcraft_instruments.client.sound;

import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.held.InitiatorID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;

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

    /**
     * Forgets the notes that rang out or were stopped by the game, which would otherwise be kept,
     * along with the level of whoever played them
     */
    public static void onClientTick() {
        final SoundManager sounds = Minecraft.getInstance().getSoundManager();
        INSTANCES.removeIf((instance) -> !sounds.isActive(instance)
            && instance.getMonoCrossfade().filter(sounds::isActive).isEmpty());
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
}