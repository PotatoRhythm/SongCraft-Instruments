package com.stump.songcraft_instruments.entity.performer;

import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.SCSounds;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound;
import com.stump.songcraft_instruments.sound.registrar.HeldNoteSoundRegistrar;
import com.stump.songcraft_instruments.sound.registrar.NoteSoundRegistrar;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;

import static com.stump.songcraft_instruments.entity.performer.BandSounds.DrumRole.*;

/**
 * <p>How allays playing along with a looper ({@link AllayBand}) read the notes of a track, and fit them to the sound
 * type they play. Server side.</p>
 * Sound types are pitched, drums or pads:
 * <ul>
 *     <li>Pitched notes are read as MIDI notes, from their sample's natural note on the grid and their pitch,
 *     and played from the nearest sample of the allay's sound type. Notes past its samples are folded by octaves,
 *     as MIDI's Fold setting does, so any pitched track fits any pitched sound type.</li>
 *     <li>Drum notes are read by the kind of hit they are ({@link DrumRole}), and played as the same kind of hit,
 *     or a close one, on the allay's drums.</li>
 *     <li>Pads whose notes have no known pitch (Sky's bells and krill horn) are only played by allays
 *     playing the same pads.</li>
 * </ul>
 */
final class BandSounds {
    private BandSounds() {}

    enum Kind {
        PITCHED, DRUM, PADS,
        /** Sounds that aren't (or no longer are) in the mod, which nothing plays */
        UNKNOWN
    }

    /**
     * The kinds of hit a drum plays, as the client's drum icons sort them
     */
    enum DrumRole {
        /** Kicks and other low, deep hits */
        BASS,
        /** Toms and other open, ringing hits */
        TONE,
        /** Snares and other sharp, bright hits */
        SLAP,
        /** Cymbals, hi-hats and other metallic sounds */
        METAL,
        /** Cross-sticks, rim shots and short clicks */
        RIM;

        /**
         * @return The hits that stand in for this one on drums that don't have it, closest first.
         * Nothing stands in for metal: a cymbal part played on skins is no longer the same part.
         */
        DrumRole[] substitutes() {
            return switch (this) {
                case BASS -> new DrumRole[] {TONE};
                case TONE -> new DrumRole[] {BASS, SLAP};
                case SLAP -> new DrumRole[] {RIM, TONE};
                case RIM -> new DrumRole[] {SLAP};
                case METAL -> new DrumRole[0];
            };
        }
    }


    //#region Sound types

    private static final int ROW_NOTES = 7;
    /** The semitones of the natural notes of a grid row above its C */
    private static final int[] NATURAL_NOTES = {0, 2, 4, 5, 7, 9, 11};

    /** The hits of each drum's sounds, by sound index */
    private static @Nullable Map<ResourceLocation, DrumRole[]> drumRoles;
    private static @Nullable Set<ResourceLocation> pads;

    private static Map<ResourceLocation, DrumRole[]> drumRoles() {
        if (drumRoles != null)
            return drumRoles;

        final Map<ResourceLocation, DrumRole[]> map = new HashMap<>();
        // The drumset's sounds, as its buttons show them: bass, snare, cross-stick, ghost, high tom, low tom,
        // bass 2, snare 2, ghost 2, mid tom, crash, ride, closed, open and foot hi-hat
        final DrumRole[] kit = {BASS, SLAP, RIM, SLAP, TONE, TONE, BASS, SLAP, SLAP, TONE, METAL, METAL, METAL, METAL, METAL};
        for (final NoteSound[] drumset : new NoteSound[][] {SCSounds.DRUMSET_STANDARD, SCSounds.DRUMSET_POWER,
                SCSounds.DRUMSET_ORCHESTRAL, SCSounds.DRUMSET_COZY, SCSounds.DRUMSET_GW2})
            put(map, drumset, kit);
        // Don and ka
        put(map, SCSounds.GLORIOUS_DRUM, BASS, RIM);
        // Its columns, from the left: bass, tone, slap and the 4th, which its icon calls metal
        put(map, SCSounds.DJEM_DJEM_DRUM, (index) -> new DrumRole[] {BASS, TONE, SLAP, METAL}[index % 4]);

        // The Drum's pads, as their icons show them (see the client's DrumSoundType)
        put(map, SCSounds.HEARTOPIA_CAJON, BASS, TONE, TONE, BASS, SLAP, TONE, TONE, SLAP);
        put(map, SCSounds.HEARTOPIA_CONGA_BONGOS, TONE, TONE, TONE, TONE, SLAP, SLAP, BASS, BASS);
        put(map, SCSounds.FF14_BONGO, BASS, BASS, BASS, BASS, TONE, TONE, TONE, TONE);
        put(map, SCSounds.SKY_DRUM, TONE, SLAP, SLAP, TONE, SLAP, RIM, RIM, SLAP);
        put(map, SCSounds.SKY_DUNDUN, BASS, TONE, TONE, BASS, TONE, SLAP, SLAP, TONE);
        put(map, SCSounds.SKY_FORTUNE_DRUM, BASS, BASS, TONE, TONE);
        put(map, SCSounds.FF14_DRUM_KIT, BASS, BASS, SLAP, SLAP, TONE, TONE, METAL, METAL);
        put(map, SCSounds.GW2_FRAME_DRUM, SLAP, BASS, BASS, BASS, SLAP, TONE, TONE, TONE, TONE, TONE);
        put(map, SCSounds.SKY_TR_909, BASS, SLAP, SLAP, BASS, TONE, METAL, METAL, TONE);
        put(map, SCSounds.SKY_DANCE, SLAP, TONE, SLAP, RIM, BASS, RIM);
        put(map, SCSounds.SKY_CYMBALS, METAL, METAL, METAL, METAL);
        // The bass drum, snare drum and cymbal, a row each from the bottom
        put(map, SCSounds.FF14_MARCHING_DRUMS, (index) -> new DrumRole[] {BASS, SLAP, METAL}[Math.min(index / ROW_NOTES, 2)]);

        // The note block's drums, each a whole grid of the same hit
        put(map, SCSounds.getNoteBlockSounds(NoteBlockInstrument.BASEDRUM), (index) -> BASS);
        put(map, SCSounds.getNoteBlockSounds(NoteBlockInstrument.SNARE), (index) -> SLAP);
        put(map, SCSounds.getNoteBlockSounds(NoteBlockInstrument.HAT), (index) -> RIM);

        return drumRoles = map;
    }
    private static void put(final Map<ResourceLocation, DrumRole[]> map, final NoteSound[] sounds, final DrumRole... roles) {
        map.put(sounds[0].baseSoundLocation, roles);
    }
    private static void put(final Map<ResourceLocation, DrumRole[]> map, final NoteSound[] sounds, final IntFunction<DrumRole> role) {
        final DrumRole[] roles = new DrumRole[sounds.length];
        for (int i = 0; i < roles.length; i++)
            roles[i] = role.apply(i);
        put(map, sounds, roles);
    }

    /**
     * Drums of one instrument that make up a whole set together, played as one by allays on any of them:
     * each drum alone has only some of a drumset's hits. A drum may be in several kits.
     */
    private static @Nullable List<List<ResourceLocation>> kits;

    private static List<List<ResourceLocation>> kits() {
        if (kits == null)
            kits = List.of(
                // Marching band: bass, snare and cymbals, with the fortune drum's toms
                kit(SCSounds.FF14_MARCHING_DRUMS, SCSounds.SKY_FORTUNE_DRUM, SCSounds.SKY_CYMBALS),
                // Hand drums, with cymbals
                kit(SCSounds.HEARTOPIA_CAJON, SCSounds.HEARTOPIA_CONGA_BONGOS, SCSounds.FF14_BONGO, SCSounds.SKY_DRUM,
                    SCSounds.SKY_DUNDUN, SCSounds.GW2_FRAME_DRUM, SCSounds.SKY_CYMBALS),
                // Drum machines
                kit(SCSounds.SKY_TR_909, SCSounds.SKY_DANCE),
                // The note block's drums
                kit(SCSounds.getNoteBlockSounds(NoteBlockInstrument.BASEDRUM),
                    SCSounds.getNoteBlockSounds(NoteBlockInstrument.SNARE),
                    SCSounds.getNoteBlockSounds(NoteBlockInstrument.HAT))
            );
        return kits;
    }
    private static List<ResourceLocation> kit(final NoteSound[]... drums) {
        return Arrays.stream(drums).map((sounds) -> sounds[0].baseSoundLocation).toList();
    }

    /** @return The kits the drum sound type is in, the others of a kit in the order they're listed */
    static List<List<ResourceLocation>> kitsWith(final ResourceLocation soundType) {
        return kits().stream().filter((kit) -> kit.contains(soundType)).toList();
    }

    private static Set<ResourceLocation> pads() {
        if (pads == null)
            pads = Set.of(SCSounds.SKY_BELLS[0].baseSoundLocation, SCSounds.SKY_SMALL_BELL[0].baseSoundLocation,
                SCSounds.SKY_KRILL_HORN[0].baseSoundLocation);
        return pads;
    }

    static Kind kind(final @Nullable ResourceLocation soundType) {
        if (soundType == null)
            return Kind.UNKNOWN;
        if (drumRoles().containsKey(soundType))
            return Kind.DRUM;
        if (pads().contains(soundType))
            return Kind.PADS;
        return ((NoteSoundRegistrar.getSounds(soundType) != null) || (HeldNoteSoundRegistrar.getSounds(soundType) != null))
            ? Kind.PITCHED : Kind.UNKNOWN;
    }

    /** @return The hits of the given drum's sounds, by sound index, or null if it's no drum */
    static @Nullable DrumRole[] roles(final ResourceLocation soundType) {
        return drumRoles().get(soundType);
    }

    /** @return The hit the given drum's sound plays, or null if it's no drum */
    static @Nullable DrumRole role(final ResourceLocation soundType, final int index) {
        final DrumRole[] roles = roles(soundType);
        return ((roles == null) || (index < 0) || (index >= roles.length)) ? null : roles[index];
    }

    /**
     * @return The hit that plays the given one on the given drums: itself, or else its closest stand-in;
     * null if they have neither
     */
    static @Nullable DrumRole playedAs(final DrumRole role, final DrumRole[] drums, final boolean exactOnly) {
        if (contains(drums, role))
            return role;
        if (!exactOnly)
            for (final DrumRole substitute : role.substitutes())
                if (contains(drums, substitute))
                    return substitute;
        return null;
    }
    private static boolean contains(final DrumRole[] roles, final DrumRole role) {
        for (final DrumRole r : roles)
            if (r == role)
                return true;
        return false;
    }

    //#endregion


    //#region Pitches

    /**
     * @return The recorded note's sound: the attack of a held note. Null if its sound type or index no longer exists.
     */
    static @Nullable NoteSound recordedSound(final ResourceLocation soundType, final int index, final boolean held) {
        if (held) {
            final HeldNoteSound[] sounds = HeldNoteSoundRegistrar.getSounds(soundType);
            return ((sounds == null) || (index < 0) || (index >= sounds.length)) ? null : sounds[index].attack();
        }
        final NoteSound[] sounds = NoteSoundRegistrar.getSounds(soundType);
        return ((sounds == null) || (index < 0) || (index >= sounds.length)) ? null : sounds[index];
    }

    /** @return The MIDI note the sample sounds at: its natural note on the grid, from the grid's base note */
    static int sampleNote(final NoteSound sound) {
        final int gridIndex = sound.gridIndex();
        return sound.gridBaseNote + Math.floorDiv(gridIndex, ROW_NOTES) * 12
            + NATURAL_NOTES[Math.floorMod(gridIndex, ROW_NOTES)];
    }

    /** The first of the ukulele's chord samples, which sit atop its sound array where a 3rd octave would */
    private static final int UKULELE_CHORDS = 2 * ROW_NOTES;
    /** The roots of the ukulele's chords above C: C, Dm, Em, F, G, Am and G7 */
    private static final int[] UKULELE_CHORD_ROOTS = {0, 2, 4, 5, 7, 9, 7};
    private static final int[][] UKULELE_CHORD_TONES = {
        {0, 4, 7}, {0, 3, 7}, {0, 3, 7}, {0, 4, 7}, {0, 4, 7}, {0, 3, 7}, {0, 4, 7, 10}
    };

    private static boolean isUkulele(final ResourceLocation soundType) {
        return SCSounds.UKULELE[0].baseSoundLocation.equals(soundType);
    }

    /**
     * @return The MIDI notes a recorded pitched note sounds: one, or the notes of a ukulele chord
     */
    static int[] recordedNotes(final NoteSound sound, final int pitch) {
        if (isUkulele(sound.baseSoundLocation) && (sound.index >= UKULELE_CHORDS)) {
            final int chord = Math.min(sound.index - UKULELE_CHORDS, UKULELE_CHORD_ROOTS.length - 1);
            final int root = sound.gridBaseNote + UKULELE_CHORD_ROOTS[chord] + pitch;
            final int[] tones = UKULELE_CHORD_TONES[chord].clone();
            for (int i = 0; i < tones.length; i++)
                tones[i] += root;
            return tones;
        }
        return new int[] {sampleNote(sound) + pitch};
    }

    /**
     * @return How many of the sound type's samples play single notes, from the start:
     * all but the ukulele's chords
     */
    static int noteSamples(final MobPerformers.SoundSet sounds) {
        return isUkulele(sounds.location()) ? Math.min(UKULELE_CHORDS, sounds.length()) : sounds.length();
    }

    /**
     * Fits a MIDI note to the sound type's samples, as MIDI's Fold setting does: notes more than an octave past
     * the samples move by octaves to within that, then play from the nearest sample
     * @return The sample's index and the pitch to play it at
     */
    static int[] fit(final MobPerformers.SoundSet sounds, final int midiNote) {
        final int count = noteSamples(sounds);
        final int lowest = sampleNote(sounds.attack(0)), highest = sampleNote(sounds.attack(count - 1));
        final int note = foldIntoRange(midiNote, lowest - 12, highest + 12);

        int closest = 0, closestDistance = Integer.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            final int distance = Math.abs(note - sampleNote(sounds.attack(i)));
            if (distance < closestDistance) {
                closest = i;
                closestDistance = distance;
            }
        }

        final int pitch = foldIntoRange(note - sampleNote(sounds.attack(closest)),
            NoteSound.MIN_PLAY_PITCH, NoteSound.MAX_PLAY_PITCH);
        return new int[] {closest, pitch};
    }

    private static int foldIntoRange(int pitch, final int min, final int max) {
        while (pitch < min)
            pitch += 12;
        while (pitch > max)
            pitch -= 12;
        return Mth.clamp(pitch, min, max);
    }

    //#endregion
}
