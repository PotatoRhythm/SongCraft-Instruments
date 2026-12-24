package com.stump.songcraft_instruments.sound;

import com.mojang.blaze3d.audio.SoundBuffer;
import com.stump.songcraft_instruments.SCInstrumentMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.lwjgl.BufferUtils;

import javax.sound.sampled.AudioFormat;
import java.io.FileNotFoundException;
import java.nio.ByteBuffer;
import java.nio.ShortBuffer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Synth's Sine, Square, Saw and Triangle sounds, generated when they load rather than shipped as sound files.
 * <p>Their files are listed under {@code sounds/generated/synth_<wave>/<attack|hold>/<note>[.stereo].ogg},
 * but never read: the buffers are built here instead. Each note is the same recipe its old sound files were rendered
 * with ({@code D:\InstrumentSoundFiles\render_scripts\gen.py}):</p>
 * <ul>
 *     <li>A sum of the wave's harmonics up to 18 kHz, scaled to a fixed loudness (RMS) for every note.</li>
 *     <li>Mono is one voice in tune. Stereo is two voices detuned 5.4 cents down (left) and up (right),
 *     except for the sine, whose Stereo sound is its Mono voice in both channels.</li>
 *     <li>The attack fades in over 5 ms, then fades out linearly over 0.5 s.
 *     The hold is 3 s long and fades in and out linearly over 0.5 s, crossfading with the attack and with itself.</li>
 *     <li>Notes are at the level the old files shipped at, raised by {@link Wave#gain} where the volume
 *     balance needed more than a sounds.json volume of 1, and they keep those files' volume trims in sounds.json.</li>
 * </ul>
 */
@OnlyIn(Dist.CLIENT)
public final class GeneratedSynthSounds {
    private static final int SAMPLE_RATE = 48000;
    private static final double HARMONICS_CUTOFF = 18000;
    private static final double STEREO_DETUNE_CENTS = 5.4;

    private static final int ATTACK_FADE_IN = 240;
    private static final int ATTACK_LENGTH = 24000;
    private static final int HOLD_FADE = 24000;
    private static final int HOLD_LENGTH = 144000;

    /** The MIDI note of note 0, C1. Notes are the natural notes up from it */
    private static final int FIRST_NOTE = 24;
    public static final int NOTE_COUNT = 50;
    private static final int[] NATURAL_SEMITONES = {0, 2, 4, 5, 7, 9, 11};

    /**
     * The wave tables a note's voices are read from hold one period of the wave,
     * with at least this many points per period of its highest harmonic
     */
    private static final int TABLE_POINTS_PER_HARMONIC = 16;
    private static final int MIN_TABLE_LENGTH = 1024;

    private static final Pattern PATH = Pattern.compile("sounds/generated/synth_([a-z]+)/(attack|hold)/(\\d+)(\\.stereo)?\\.ogg");

    private enum Wave {
        SINE(-20, 15.56f, ""),
        SQUARE(-26, 7.00f,
            "attack/0=0.4 attack/0.stereo=0.4 attack/1=0.3 attack/1.stereo=0.3 attack/2=0.1 " +
            "attack/2.stereo=0.1 attack/3=0.3 attack/3.stereo=0.3 attack/4=0.3 attack/4.stereo=0.2 " +
            "attack/5=0.1 attack/5.stereo=0.1 attack/7=0.1 attack/7.stereo=0.1 attack/8=0.1 hold/0=0.3 " +
            "hold/0.stereo=0.3 hold/1=0.3 hold/1.stereo=0.3 hold/2=0.1 hold/2.stereo=0.1 hold/3=0.3 " +
            "hold/3.stereo=0.3 hold/4=0.2 hold/4.stereo=0.2 hold/5=0.2 hold/5.stereo=0.2 hold/7=0.1 " +
            "hold/7.stereo=0.1 hold/8=0.1 hold/8.stereo=0.1"),
        SAW(-26, 5.23f,
            "attack/0=0.2 attack/0.stereo=0.2 attack/1=0.1 attack/1.stereo=0.1 attack/2=0.1 " +
            "attack/2.stereo=0.1 attack/3=0.2 attack/3.stereo=0.2 attack/4=0.1 attack/4.stereo=0.1 " +
            "hold/0=0.2 hold/0.stereo=0.2 hold/1=0.2 hold/1.stereo=0.2 hold/3=0.2 hold/3.stereo=0.2 " +
            "hold/4=0.1 hold/4.stereo=0.1 hold/5=0.1 hold/5.stereo=0.1"),
        TRIANGLE(-17.5f, 7.01f, "");

        /** The loudness each voice is scaled to, in dBFS RMS */
        final float rms;
        /**
         * The gain the notes are generated with, in dB: the gain the old files were encoded with
         * (1.3 dB for the square and 1 dB for the saw, plus the 0.07 dB or so that Vorbis encoding added),
         * plus the volume balance that would have needed a sounds.json volume above 1
         */
        final float gain;
        /**
         * The extra gain some of the lowest notes' old files were encoded with, in dB, by file ("attack/0.stereo").
         * Their volume trims in sounds.json would have passed full volume, so they were made louder instead.
         */
        final Map<String, Float> lowNoteGains = new HashMap<>();

        Wave(final float rms, final float gain, final String lowNoteGains) {
            this.rms = rms;
            this.gain = gain;

            for (final String entry : lowNoteGains.split(" ")) {
                final int split = entry.indexOf('=');
                if (split > 0)
                    this.lowNoteGains.put(entry.substring(0, split), Float.parseFloat(entry.substring(split + 1)));
            }
        }

        double harmonic(final int k) {
            return switch (this) {
                case SINE -> (k == 1) ? 1 : 0;
                case SAW -> 1d / k;
                case SQUARE -> (k % 2 == 1) ? 1d / k : 0;
                case TRIANGLE -> (k % 2 == 1) ? ((((k - 1) / 2) % 2 == 0) ? 1d : -1d) / ((double) k * k) : 0;
            };
        }

        /**
         * @param file The sound file inside the wave's folder, as "attack/0.stereo"
         */
        double gainDb(final String file) {
            return gain + lowNoteGains.getOrDefault(file, 0f);
        }
    }

    private GeneratedSynthSounds() {}

    /**
     * @param soundFiles The sound files found in the loaded resource packs
     * @return The given files, plus every generated sound file.
     * Their resources open nothing: the buffers are made by {@link #generate}.
     */
    public static Map<ResourceLocation, Resource> withGeneratedSounds(final Map<ResourceLocation, Resource> soundFiles) {
        final Resource anyModFile = soundFiles.entrySet().stream()
            .filter(entry -> entry.getKey().getNamespace().equals(SCInstrumentMod.MODID))
            .map(Map.Entry::getValue)
            .findAny().orElse(null);
        if (anyModFile == null)
            return soundFiles;

        final Map<ResourceLocation, Resource> result = new HashMap<>(soundFiles);
        final Set<ResourceLocation> locations = new HashSet<>();

        for (final Wave wave : Wave.values())
            for (final String part : new String[] {"attack", "hold"})
                for (int note = 0; note < NOTE_COUNT; note++)
                    for (final String suffix : new String[] {"", ".stereo"}) {
                        final ResourceLocation location = new ResourceLocation(SCInstrumentMod.MODID,
                            "sounds/generated/synth_" + wave.name().toLowerCase() + "/" + part + "/" + note + suffix + ".ogg");
                        locations.add(location);

                        // A resource pack's own file is used instead, if it has one
                        result.putIfAbsent(location, new Resource(anyModFile.source(), () -> {
                            throw new FileNotFoundException("Generated sound " + location + " has no file");
                        }));
                    }

        // Those a resource pack ships are loaded from their files
        locations.removeIf(soundFiles::containsKey);
        generatedLocations = Set.copyOf(locations);
        return result;
    }

    private static volatile Set<ResourceLocation> generatedLocations = Set.of();

    public static boolean isGenerated(final ResourceLocation location) {
        return generatedLocations.contains(location);
    }

    public static SoundBuffer generate(final ResourceLocation location) {
        final Matcher matcher = PATH.matcher(location.getPath());
        if (!matcher.matches())
            throw new IllegalArgumentException("Not a generated synth sound: " + location);

        final Wave wave = Wave.valueOf(matcher.group(1).toUpperCase());
        final boolean attack = matcher.group(2).equals("attack");
        final int note = Integer.parseInt(matcher.group(3));
        final boolean stereo = matcher.group(4) != null;

        final int midiNote = FIRST_NOTE + (note / 7) * 12 + NATURAL_SEMITONES[note % 7];
        final double frequency = 440 * Math.pow(2, (midiNote - 69) / 12d);
        final String file = matcher.group(2) + "/" + note + (stereo ? ".stereo" : "");
        final double amplitude = Math.pow(10, (wave.rms + wave.gainDb(file)) / 20);

        final int length = attack ? ATTACK_LENGTH : HOLD_LENGTH;
        final float[] envelope = new float[length];
        for (int i = 0; i < length; i++)
            envelope[i] = (float) (attack
                ? Math.min(i / (double) ATTACK_FADE_IN, 1) * (1 - i / (double) ATTACK_LENGTH)
                : Math.min(Math.min(i, length - i) / (double) HOLD_FADE, 1));

        final int channels = stereo ? 2 : 1;
        final ByteBuffer samples = BufferUtils.createByteBuffer(length * channels * 2);
        final ShortBuffer out = samples.asShortBuffer();

        if (!stereo || wave == Wave.SINE) {
            final float[] voice = voice(wave, frequency, amplitude, envelope);
            for (final float sample : voice)
                for (int channel = 0; channel < channels; channel++)
                    out.put(toShort(sample));
        } else {
            final float[] left = voice(wave, frequency * Math.pow(2, -STEREO_DETUNE_CENTS / 1200), amplitude, envelope);
            final float[] right = voice(wave, frequency * Math.pow(2, STEREO_DETUNE_CENTS / 1200), amplitude, envelope);
            for (int i = 0; i < length; i++)
                out.put(toShort(left[i])).put(toShort(right[i]));
        }

        return new SoundBuffer(samples, new AudioFormat(SAMPLE_RATE, 16, channels, true, false));
    }

    /**
     * One voice of a note, read from a table holding one period of its wave
     */
    private static float[] voice(final Wave wave, final double frequency, final double amplitude, final float[] envelope) {
        final float[] table = waveTable(wave, frequency);
        final float[] result = new float[envelope.length];

        final int size = table.length, mask = size - 1;
        final double step = frequency / SAMPLE_RATE * size;
        double phase = 0;

        for (int i = 0; i < result.length; i++) {
            final int index = (int) phase;
            final double fraction = phase - index;
            final float a = table[index], b = table[(index + 1) & mask];

            result[i] = (float) ((a + (b - a) * fraction) * amplitude * envelope[i]);

            phase += step;
            if (phase >= size)
                phase -= size;
        }

        return result;
    }

    /**
     * One period of the wave's harmonics below {@link #HARMONICS_CUTOFF}, scaled to an RMS of 1.
     * Its length is a power of 2.
     */
    private static float[] waveTable(final Wave wave, final double frequency) {
        final int harmonics = (wave == Wave.SINE) ? 1 : Math.max(1, (int) Math.floor(HARMONICS_CUTOFF / frequency));
        final double[] weights = new double[harmonics + 1];
        double power = 0;
        for (int k = 1; k <= harmonics; k++) {
            weights[k] = wave.harmonic(k);
            power += weights[k] * weights[k] / 2;
        }
        final double scale = 1 / Math.sqrt(power);

        final int size = Math.max(MIN_TABLE_LENGTH, Integer.highestOneBit(harmonics * TABLE_POINTS_PER_HARMONIC - 1) << 1);
        final float[] table = new float[size];
        for (int i = 0; i < size; i++) {
            final double angle = 2 * Math.PI * i / size;
            final double twoCos = 2 * Math.cos(angle);

            // sin(k * angle), by the recurrence sin((k+1)x) = 2cos(x) sin(kx) - sin((k-1)x)
            double previous = 0, current = Math.sin(angle), sum = 0;
            for (int k = 1; k <= harmonics; k++) {
                sum += weights[k] * current;
                final double next = twoCos * current - previous;
                previous = current;
                current = next;
            }

            table[i] = (float) (sum * scale);
        }

        return table;
    }

    private static short toShort(final float sample) {
        return (short) Math.round(Math.max(-1, Math.min(1, sample)) * Short.MAX_VALUE);
    }
}
