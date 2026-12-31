package com.stump.songcraft_instruments.sound;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.platform.registry.Registrar;
import com.stump.songcraft_instruments.sound.held.HeldNoteSound;
import com.stump.songcraft_instruments.sound.registrar.HeldNoteSoundRegistrar;
import com.stump.songcraft_instruments.sound.registrar.NoteSoundRegistrar;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;

import java.util.HashMap;
import java.util.function.Function;

public class SCSounds {
    
    /** MIDI notes of the C a grid's bottom-left note sounds at, for {@code baseNote}. Grids start at C3 (48) by default */
    private static final int C1 = 24, C2 = 36, C3 = 48, C4 = 60, C5 = 72;

    public static final Registrar<SoundEvent> SOUNDS = Registrar.create(Registries.SOUND_EVENT);
    public static void register() {
        SOUNDS.register();
    }

    /** The sounds of every drum set, in the order of their pads */
    private static final String[] DRUMSET_PADS = {
        "bass", "snare", "cross_stick", "ghost", "high_tom", "low_tom",
        "bass2", "snare2", "ghost2", "mid_tom",
        "crash_cymbal", "ride_cymbal", "hi-hat_closed", "hi-hat_open", "hi-hat_foot"
    };

    public static final NoteSound[]
        WINDSONG_LYRE_NOTE_SOUNDS = nsr("windsong_lyre").stereo().registerGrid(),
        VINTAGE_LYRE_NOTE_SOUNDS = nsr("vintage_lyre").registerGrid(),

        ZITHER_NEW_NOTE_SOUNDS = nsr("floral_zither_new").registerGrid(),
        ZITHER_OLD_NOTE_SOUNDS = nsr("floral_zither_old").registerGrid(),

        UKULELE = nsr("ukulele").baseNote(C4).registerGrid(),
        DJEM_DJEM_DRUM = nsr("djem_djem_drum").registerGrid(2, 4),

        KEYBOARD_GW2 = nsr("keyboard_gw2").stereo().registerGrid(),
        // Every natural note of an 88 key piano from C1 to C8; A0 and B0 are pitched from C1
        KEYBOARD_YAMAHA_C5 = nsr("keyboard_yamaha_c5").stereo().registerExtendedGrid(2, 50),
        HEARTOPIA = nsr("keyboard_heartopia").stereo().registerGrid(),
        KEYBOARD_ELECTRIC = nsr("keyboard_electric").stereo().registerExtendedGrid(2, 50),
        KEYBOARD_HARPSICHORD = nsr("keyboard_harpsichord").stereo().registerExtendedGrid(2, 50),

        // Heartopia instrument (the piano is HEARTOPIA above)
        HEARTOPIA_HARP = nsr("heartopia_harp").stereo().registerGrid(),
        HEARTOPIA_KALIMBA = nsr("heartopia_kalimba").baseNote(C4).stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        HEARTOPIA_LYRE = nsr("heartopia_lyre").stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        HEARTOPIA_HANG = nsr("heartopia_hang").baseNote(C4).stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        HEARTOPIA_ACOUSTIC_BASS = nsr("heartopia_acoustic_bass").baseNote(C2).stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        HEARTOPIA_LUTE = nsr("heartopia_lute").stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        HEARTOPIA_CAJON = nsr("heartopia_cajon").stereo().registerGrid(2, 4),
        HEARTOPIA_CONGA_BONGOS = nsr("heartopia_conga_bongos").stereo().registerGrid(2, 4),

        // Sky instrument
        SKY_PIANO = nsr("sky_piano").stereo().registerGrid(),
        SKY_GRAND_PIANO = nsr("sky_grand_piano").stereo().registerGrid(),
        SKY_WINTER_PIANO = nsr("sky_winter_piano").baseNote(C4).stereo().registerGrid(),
        SKY_GUITAR = nsr("sky_guitar").stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_TOY_UKULELE = nsr("sky_toy_ukulele").stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_PIPA = nsr("sky_pipa").stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_KALIMBA = nsr("sky_kalimba").baseNote(C4).stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_XYLOPHONE = nsr("sky_xylophone").baseNote(C5).stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_CONTRABASS = nsr("sky_contrabass").baseNote(C1).stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_BIRD_CALL = nsr("sky_bird_call").baseNote(C4).stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_CRAB_CALL = nsr("sky_crab_call").stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_FISH_CALL = nsr("sky_fish_call").stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_JELLY_CALL = nsr("sky_jelly_call").stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_MANTA_CALL = nsr("sky_manta_call").stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_SPIRIT_MANTA_CALL = nsr("sky_spirit_manta_call").stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_MOTH_CALL = nsr("sky_moth_call").stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_BELLS = nsr("sky_bells").stereo().registerGrid(2, 4),

        // Easter egg voices of the microphone, see MicrophoneEasterEggs.
        // Unlike its other voices, these are short one-shots rather than held notes.
        MICROPHONE_CAT = nsr("microphone_cat").baseNote(C4).registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        MICROPHONE_DOG = nsr("microphone_dog").registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_SMALL_BELL = nsr("sky_small_bell").stereo().registerGrid(2, 4),
        SKY_HANDPAN = nsr("sky_handpan").stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_TRIUMPH_HANDPAN = nsr("sky_triumph_handpan").stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_KRILL_HORN = nsr("sky_krill_horn").stereo().registerGrid(2, 4),
        SKY_DRUM = nsr("sky_drum").stereo().registerGrid(2, 4),
        SKY_DUNDUN = nsr("sky_dundun").stereo().registerGrid(2, 4),
        SKY_FORTUNE_DRUM = nsr("sky_fortune_drum").stereo().registerGrid(2, 2),
        SKY_CYMBALS = nsr("sky_cymbals").stereo().registerGrid(2, 2),
        SKY_BASS_SYNTH = nsr("sky_bass_synth").baseNote(C1).stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_CHIME_SYNTH = nsr("sky_chime_synth").baseNote(C5).stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        SKY_TR_909 = nsr("sky_tr_909").stereo().registerGrid(2, 4),
        SKY_DANCE = nsr("sky_dance").stereo().registerGrid(2, 3),

        FF14_HARP = nsr("ff14_harp").registerGrid(),
        FF14_PIANO = nsr("ff14_piano").baseNote(C4).registerGrid(),
        FF14_LUTE = nsr("ff14_lute").baseNote(C2).registerGrid(),
        FF14_FIDDLE = nsr("ff14_fiddle").baseNote(C2).registerGrid(),
        FF14_TIMPANI = nsr("ff14_timpani").registerGrid(),
        FF14_BONGO = nsr("ff14_bongo").registerGrid(2, 4),
        // The bass drum, snare drum and cymbal, a row each from the bottom
        FF14_MARCHING_DRUMS = nsr("ff14_marching_drums").registerGrid(),
        FF14_DRUM_KIT = nsr("ff14_drum_kit").registerGrid(2, 4),
        FF14_MUTED_GUITAR = nsr("ff14_muted_guitar").baseNote(C2).registerGrid(),
        FF14_SPECIAL_GUITAR = nsr("ff14_special_guitar").registerGrid(),

        WWM_1 = nsr("wwm_1").stereo().registerGrid(),
        WWM_2 = nsr("wwm_2").stereo().registerGrid(),
        WWM_3 = nsr("wwm_3").stereo().registerGrid(),
        WWM_6 = nsr("wwm_6").baseNote(C2).stereo().registerGrid(),
        WWM_7 = nsr("wwm_7").baseNote(C4).stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),


        GUITAR = nsr("guitar").baseNote(C2).registerGrid(),
        GUITAR_STEEL = nsr("guitar_steel").baseNote(C2).stereo().registerGrid(),

        GUITAR_CLEAN = nsr("guitar_clean").stereo().registerExtendedGrid(1, 28),
        GUITAR_HARMONICS = nsr("guitar_harmonics").baseNote(C4).stereo().registerGrid(),

        BASS_ACOUSTIC = nsr("bass_acoustic").baseNote(C1).stereo().registerGrid(),
        BASS_FINGER = nsr("bass_finger").baseNote(C1).stereo().registerGrid(),
        BASS_SLAP = nsr("bass_slap").baseNote(C1).stereo().registerGrid(),
        BASS_PICKED = nsr("bass_picked").baseNote(C1).stereo().registerGrid(),

        SHAMISEN = nsr("shamisen").baseNote(C2).stereo().registerGrid(),
        KOTO = nsr("koto").registerGrid(),

        PIPA_REGULAR = nsr("pipa_regular").baseNote(C2).registerGrid(),
        PIPA_TREMOLO = nsr("pipa_tremolo").baseNote(C2).registerGrid(),

        VIOLIN_PIZZICATO = nsr("violin_pizzicato").stereo().registerGrid(),

        GW2_BASS = nsr("gw2_bass").baseNote(C1).stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        GW2_BELL = nsr("gw2_bell").baseNote(C5).registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2),
        GW2_HARP = nsr("gw2_harp").stereo().registerGrid(),
        GW2_LUTE = nsr("gw2_lute").stereo().registerGrid(),
        GW2_MINSTREL = nsr("gw2_minstrel").stereo().registerGrid(),
        GW2_PELL = nsr("gw2_pell").baseNote(C4).stereo().registerGrid(),
        GW2_FRAME_DRUM = nsr("gw2_frame_drum").stereo().registerGrid(2, 5),

        GLORIOUS_DRUM = nsr("glorious_drum")
                .chain(loc("glorious_drum_don")).add()
                .chain(loc("glorious_drum_ka")).stereo().add()
                .registerAll(),

        DRUMSET_GW2 = drumset("drumset_gw2", "drumset_"),

        DRUMSET_STANDARD = drumset("drumset_standard", "drumset_standard_"),

        DRUMSET_POWER = drumset("drumset_power", "drumset_power_"),

        DRUMSET_ORCHESTRAL = drumset("drumset_orchestral", "drumset_orchestral_"),

        DRUMSET_COZY = drumset("drumset_cozy", "drumset_cozy_")
    ;
    
    private static final float
        HOLD_DURATION = 3f,
        FADE_TIME = .25f
    ;

    public static final HeldNoteSound[]
        NIGHTWIND_HORN = held("nightwind_horn", C3, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),

        IRINA_BROCHIN = held("microphone_irina_brochin", C3, SCSounds::threeOctaveSoundBuilder)
            .releaseFadeOut(FADE_TIME / 8)
            .register(HOLD_DURATION),
        BASS_CHOIR = held("microphone_bass_choir", C2, SCSounds::threeOctaveSoundBuilder)
            .releaseFadeOut(FADE_TIME / 8)
            .register(HOLD_DURATION),
        NOT_MIKU = held("microphone_not_miku", C3, SCSounds::threeOctaveSoundBuilder)
            .releaseFadeOut(FADE_TIME / 6)
            .register(HOLD_DURATION),
        NOT_TETO = held("microphone_not_teto", C3, SCSounds::threeOctaveSoundBuilder)
            .releaseFadeOut(FADE_TIME / 6)
            .register(HOLD_DURATION),
        NOT_TETO_SNEAKY = held("microphone_not_teto_sneaky", C3, SCSounds::threeOctaveSoundBuilder)
            .releaseFadeOut(FADE_TIME / 6)
            .register(HOLD_DURATION),

        // Easter egg voice of the microphone, see MicrophoneEasterEggs
        MICROPHONE_MEATBALL_MAN = held("microphone_meatball_man", C3, SCSounds::threeOctaveSoundBuilder)
            .releaseFadeOut(FADE_TIME / 5)
            .register(HOLD_DURATION),
        SAXOPHONE_BARITONE = held("saxophone_baritone", C2, SCSounds::threeOctaveSoundBuilder).register(HOLD_DURATION),
        SAXOPHONE_TENOR = held("saxophone_tenor", C3, SCSounds::threeOctaveSoundBuilder).register(HOLD_DURATION),
        TRUMPET_WESTGATE_STUDIOS = held("trumpet_westgate_studios", C3, SCSounds::threeOctaveSoundBuilder)
            .releaseFadeOut(FADE_TIME / 8)
            .register(HOLD_DURATION),
        TROMBONE_PHGM = held("trombone_phgm", C3, extendedSoundBuilder(1, 28))
            .releaseFadeOut(FADE_TIME / 8)
            .register(HOLD_DURATION),

        GW2_HORN = held("gw2_horn", C3, SCSounds::threeOctaveSoundBuilder).register(2.5f),
        GW2_FLUTE = held("gw2_flute", C4, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        GW2_VERDARACH = held("gw2_verdarach", C1, SCSounds::threeOctaveSoundBuilder).register(1f),
        GW2_ORGAN = held("gw2_organ", C2, SCSounds::threeOctaveSoundBuilder).register(2.5f),
        GW2_QUAGGAN_ORGAN = held("gw2_quaggan_organ", C2, SCSounds::threeOctaveSoundBuilder).register(HOLD_DURATION),

        GUITAR_DISTORTION = held("guitar_distortion", C3, extendedSoundBuilder(1, 28))
            // 1.6 s to fade out from full volume when released, however short the note was:
            // speeding it up for short notes leaves only their pick, which sounds plucky when playing fast
            .releaseFadeOut(FADE_TIME / 8)
            .fullHoldFadeoutTime(0)
            .register(HOLD_DURATION),

        HEARTOPIA_BAGPIPES = held("heartopia_bagpipes", C4, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        HEARTOPIA_CELLO = held("heartopia_cello", C2, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        HEARTOPIA_VIOLIN = held("heartopia_violin", C4, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        HEARTOPIA_OCARINA = held("heartopia_ocarina", C4, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        HEARTOPIA_SOPRANO_RECORDER = held("heartopia_soprano_recorder", C5, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        HEARTOPIA_SAX = held("heartopia_sax", C3, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        HEARTOPIA_CONCERTINA = held("heartopia_concertina", C4, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        HEARTOPIA_XIAO = held("heartopia_xiao", C4, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        HEARTOPIA_CONCH_SHELLS = held("heartopia_conch_shells", C4, SCSounds::oneOctaveSoundBuilder).register(HOLD_DURATION),
        SKY_CELLO = held("sky_cello", C2, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        SKY_VIOLIN = held("sky_violin", C4, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        SKY_TRANSVERSE_FLUTE = held("sky_transverse_flute", C4, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        SKY_SAXOPHONE = held("sky_saxophone", C3, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        SKY_AURORA = held("sky_aurora", C4, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        SKY_FLUTE = held("sky_flute", C4, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        SKY_PANFLUTE = held("sky_panflute", C4, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        SKY_OCARINA = held("sky_ocarina", C4, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        SKY_MANTA_OCARINA = held("sky_manta_ocarina", C4, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        SKY_HORN = held("sky_horn", C2, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        SKY_TRUMPET = held("sky_trumpet", C4, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),
        SKY_HARMONICA = held("sky_harmonica", C4, SCSounds::twoOctaveSoundBuilder).register(HOLD_DURATION),

        // Generated in game rather than shipped as files (see GeneratedSynthSounds)
        SYNTH_SINE = held("synth_sine", C4, extendedSoundBuilder(3, 50))
            // About 0.5 s to fade out from full volume when released
            .releaseFadeOut(FADE_TIME / 2.5f)
            .register(HOLD_DURATION),

        // Generated in game rather than shipped as files (see GeneratedSynthSounds)
        SYNTH_SQUARE = held("synth_square", C3, extendedSoundBuilder(2, 50))
            // About 0.5 s to fade out from full volume when released
            .releaseFadeOut(FADE_TIME / 2.5f)
            .register(HOLD_DURATION),

        // Generated in game rather than shipped as files (see GeneratedSynthSounds)
        SYNTH_SAW = held("synth_saw", C3, extendedSoundBuilder(2, 50))
            // About 0.5 s to fade out from full volume when released
            .releaseFadeOut(FADE_TIME / 2.5f)
            .register(HOLD_DURATION),

        // Generated in game rather than shipped as files (see GeneratedSynthSounds)
        SYNTH_TRIANGLE = held("synth_triangle", C3, extendedSoundBuilder(2, 50))
            // About 0.5 s to fade out from full volume when released
            .releaseFadeOut(FADE_TIME / 2.5f)
            .register(HOLD_DURATION),


        FF14_FLUTE = held("ff14_flute", C4, SCSounds::threeOctaveMonoSoundBuilder).register(HOLD_DURATION),
        FF14_OBOE = held("ff14_oboe", C4, SCSounds::threeOctaveMonoSoundBuilder).register(HOLD_DURATION),
        FF14_CLARINET = held("ff14_clarinet", C3, SCSounds::threeOctaveMonoSoundBuilder).register(HOLD_DURATION),
        FF14_FIFE = held("ff14_fife", C5, SCSounds::threeOctaveMonoSoundBuilder).register(HOLD_DURATION),
        FF14_PANPIPES = held("ff14_panpipes", C4, SCSounds::threeOctaveMonoSoundBuilder).register(HOLD_DURATION),
        FF14_TRUMPET = held("ff14_trumpet", C3, SCSounds::threeOctaveMonoSoundBuilder).register(HOLD_DURATION),
        FF14_TROMBONE = held("ff14_trombone", C2, SCSounds::threeOctaveMonoSoundBuilder).register(HOLD_DURATION),
        FF14_TUBA = held("ff14_tuba", C1, SCSounds::threeOctaveMonoSoundBuilder).register(HOLD_DURATION),
        FF14_HORN = held("ff14_horn", C2, SCSounds::threeOctaveMonoSoundBuilder).register(HOLD_DURATION),
        FF14_SAXOPHONE = held("ff14_saxophone", C3, SCSounds::threeOctaveMonoSoundBuilder).register(HOLD_DURATION),
        FF14_VIOLIN = held("ff14_violin", C3, SCSounds::threeOctaveMonoSoundBuilder).register(HOLD_DURATION),
        FF14_VIOLA = held("ff14_viola", C3, SCSounds::threeOctaveMonoSoundBuilder).register(HOLD_DURATION),
        FF14_CELLO = held("ff14_cello", C2, SCSounds::threeOctaveMonoSoundBuilder).register(HOLD_DURATION),
        FF14_DOUBLE_BASS = held("ff14_double_bass", C1, SCSounds::threeOctaveMonoSoundBuilder).register(HOLD_DURATION),
        // Sky's Electric Guitar
        SKY_LIGHT_GUITAR = held("sky_light_guitar", C3, SCSounds::twoOctaveSoundBuilder)
            // Fades out like the distortion guitar when released
            .releaseFadeOut(FADE_TIME / 8)
            .fullHoldFadeoutTime(0)
            .register(HOLD_DURATION),
        FF14_CLEAN_GUITAR = held("ff14_clean_guitar", C2, SCSounds::threeOctaveMonoSoundBuilder)
            // Fades out like the distortion guitar when released
            .releaseFadeOut(FADE_TIME / 8)
            .fullHoldFadeoutTime(0)
            .register(HOLD_DURATION),
        FF14_OVERDRIVEN_GUITAR = held("ff14_overdriven_guitar", C2, SCSounds::threeOctaveMonoSoundBuilder)
            // Fades out like the distortion guitar when released
            .releaseFadeOut(FADE_TIME / 8)
            .fullHoldFadeoutTime(0)
            .register(HOLD_DURATION),
        FF14_POWER_CHORDS_GUITAR = held("ff14_power_chords_guitar", C1, SCSounds::threeOctaveMonoSoundBuilder)
            // Fades out like the distortion guitar when released
            .releaseFadeOut(FADE_TIME / 8)
            .fullHoldFadeoutTime(0)
            .register(HOLD_DURATION),

        WWM_4 = held("wwm_4", C4, SCSounds::threeOctaveSoundBuilder).register(HOLD_DURATION),

        WWM_5 = held("wwm_5", C4, SCSounds::threeOctaveSoundBuilder).register(HOLD_DURATION)
    ;

    private static NoteSound[] oneOctaveSoundBuilder(final NoteSoundRegistrar builder) {
        return builder.stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 1);
    }

    private static NoteSound[] twoOctaveSoundBuilder(final NoteSoundRegistrar builder) {
        return builder.stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 2);
    }

    private static NoteSound[] threeOctaveSoundBuilder(final NoteSoundRegistrar builder) {
        return builder.stereo().registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 3);
    }

    /**
     * For sounds that only come in mono, such as the FF14 instruments'
     */
    private static NoteSound[] threeOctaveMonoSoundBuilder(final NoteSoundRegistrar builder) {
        return builder.registerGrid(NoteSoundRegistrar.DEF_COLUMNS, 3);
    }

    /**
     * Builds a 3-octave grid whose samples reach past it: {@code count} natural notes,
     * starting {@code lowerRows} octaves below the grid's bottom row
     * @see NoteSoundRegistrar#registerExtendedGrid
     */
    private static Function<NoteSoundRegistrar, NoteSound[]> extendedSoundBuilder(final int lowerRows, final int count) {
        return (builder) -> builder.stereo().registerExtendedGrid(lowerRows, count);
    }

    /**
     * Shorthand for {@code new ResourceLocation(SCInstrumentMod.MODID, name)}
     */
    private static ResourceLocation loc(final String name) {
        return new ResourceLocation(SCInstrumentMod.MODID, name);
    }
    /**
     * Shorthand for {@code new NoteSoundRegistrar(SOUNDS, loc(name))}
     */
    private static NoteSoundRegistrar nsr(final String name) {
        return new NoteSoundRegistrar(SOUNDS, loc(name));
    }

    /**
     * Prepares a held sound with the settings nearly all of them share.
     * Those that need others set them on the returned registrar.
     * @param baseNote The MIDI note of the C the grid's bottom-left note sounds at
     * @param builder Registers the sounds of the hold phase, and those of the attack phase
     */
    private static HeldNoteSoundRegistrar held(final String name, final int baseNote,
                                               final Function<NoteSoundRegistrar, NoteSound[]> builder) {
        return new HeldNoteSoundRegistrar(SOUNDS, loc(name))
            .baseNote(baseNote)
            .holdBuilder(builder)
            .attackBuilder(builder)
            .holdDelay(.03f)
            .chainedHoldDelay(-FADE_TIME * 2)
            .releaseFadeOut(FADE_TIME / 10)
            .fullHoldFadeoutTime(2)
            .decays(7);
    }

    /**
     * Registers a drum set, with a sound for each of the {@link #DRUMSET_PADS}
     * @param padPrefix What the names of its pads' sounds start with
     */
    private static NoteSound[] drumset(final String name, final String padPrefix) {
        final NoteSoundRegistrar registrar = nsr(name);
        for (final String pad : DRUMSET_PADS)
            registrar.chain(loc(padPrefix + pad)).stereo().add();

        return registrar.registerAll();
    }

    private static final HashMap<NoteBlockInstrument, NoteSound[]> NOTE_BLOCK_SOUNDS = registerNoteBlockSounds();
    /**
     * @return The 3 octave grid of the given note block sound, starting on C
     */
    public static NoteSound[] getNoteBlockSounds(final NoteBlockInstrument instrument) {
        return NOTE_BLOCK_SOUNDS.get(instrument);
    }

    /**
     * Registers a 3 octave grid for every tunable note block sound.
     * Their sounds.json entries pitch the vanilla sound files; see {@code SoundJsonGenerator#registerNoteBlockSounds}.
     */
    private static HashMap<NoteBlockInstrument, NoteSound[]> registerNoteBlockSounds() {
        final HashMap<NoteBlockInstrument, NoteSound[]> result = new HashMap<>();

        for (final NoteBlockInstrument instrument : NoteBlockInstrument.values()) {
            if (!instrument.isTunable())
                continue;

            result.put(instrument,
                threeOctaveMonoSoundBuilder(nsr("note_block_" + instrument.getSerializedName()))
            );
        }

        return result;
    }
}
