package com.stump.songcraft_instruments.sound.held;

import com.stump.songcraft_instruments.sound.InstrumentSoundSet;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.registrar.HeldNoteSoundRegistrar;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * A container for {@link NoteSound}s that act together
 * as a holdable note sound.
 * <p>The attack sound plays once at the beginning, and the hold
 * sound is held and repeated until released.</p>
 */
public record HeldNoteSound (
    ResourceLocation baseSoundLocation, int index,
    NoteSound attack,
    NoteSound hold,
    @Nullable NoteSound release,

    float holdDuration,
    float holdDelay,
    float chainedHoldDelay,
    float decay,
    float releaseFadeOut,
    float fullHoldFadeoutTime
) implements InstrumentSoundSet {

    public NoteSound getSound(final Phase phase) {
        return switch (phase) {
            case HOLD -> hold;
            case ATTACK -> attack;
            case RELEASE -> release;
        };
    }

    public static NoteSound[] getSounds(final HeldNoteSound[] sounds, final Phase phase) {
        return Arrays.stream(sounds)
            .map((sound) -> sound.getSound(phase))
            .toArray(NoteSound[]::new);
    }


    public void writeToNetwork(final FriendlyByteBuf buf) {
        buf.writeResourceLocation(baseSoundLocation);
        buf.writeInt(index);
    }
    public static HeldNoteSound readFromNetwork(final FriendlyByteBuf buf) {
        return HeldNoteSoundRegistrar.getSounds(buf.readResourceLocation())[buf.readInt()];
    }


    public enum Phase {
        ATTACK, HOLD, RELEASE
    }

}
