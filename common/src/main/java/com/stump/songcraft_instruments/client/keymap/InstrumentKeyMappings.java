package com.stump.songcraft_instruments.client.keymap;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.gui.instrument.partial.grid.GridInstrumentScreen;
import com.stump.songcraft_instruments.client.platform.ClientServices;
import com.stump.songcraft_instruments.util.Lazy;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Map;

public class InstrumentKeyMappings {
    public static final String CATEGORY = SCInstrumentMod.MODID+".keymaps";

    /**
     * @return A key mapping only in use on an instrument's screen
     */
    private static KeyMapping mapping(final String name, final int key, final String category) {
        return ClientServices.CLIENT.createInstrumentKeyMapping(name, InputConstants.Type.KEYSYM, key, category);
    }

    public static final Lazy<KeyMapping> VOLUME_UP = Lazy.of(
            () -> mapping(CATEGORY+".volume_up", GLFW.GLFW_KEY_UP, CATEGORY)
    );
    public static final Lazy<KeyMapping> VOLUME_DOWN = Lazy.of(
            () -> mapping(CATEGORY+".volume_down", GLFW.GLFW_KEY_DOWN, CATEGORY)
    );

    public static final Lazy<KeyMapping> TRANSPOSE_UP_MODIFIER = Lazy.of(
        () -> mapping(CATEGORY+".transpose_up_modifier", GLFW.GLFW_KEY_LEFT_SHIFT, CATEGORY)
    );
    public static final Lazy<KeyMapping> TRANSPOSE_DOWN_MODIFIER = Lazy.of(
        () -> mapping(CATEGORY+".transpose_down_modifier", GLFW.GLFW_KEY_LEFT_ALT, CATEGORY)
    );

    public static final Lazy<KeyMapping>
        INSTRUMENT_TYPE_MODIFIER = Lazy.of(
            () -> mapping(CATEGORY+".instrument_type_modifier", GLFW.GLFW_KEY_RIGHT_ALT, CATEGORY)
        ),
        RECORD = Lazy.of(
            () -> mapping(CATEGORY+".record", GLFW.GLFW_KEY_GRAVE_ACCENT, CATEGORY)
        ),

        OPEN_CHAT = Lazy.of(
            () -> mapping(CATEGORY+".open_chat", GLFW.GLFW_KEY_ENTER, CATEGORY)
        ),

        DAMPEN = Lazy.of(
                () -> mapping(CATEGORY + ".dampen", GLFW.GLFW_KEY_SPACE, CATEGORY)
        );

    // Key mappings for octave mode
    private static final String OCTAVE_CATEGORY = "songcraft_instruments.keymaps.octave_mode";
    public static final Lazy<KeyMapping> OCTAVE_DOWN = Lazy.of(
            () -> mapping(OCTAVE_CATEGORY + ".octave_down", GLFW.GLFW_KEY_O, OCTAVE_CATEGORY)
    );
    public static final Lazy<KeyMapping> OCTAVE_UP = Lazy.of(
            () -> mapping(OCTAVE_CATEGORY + ".octave_up", GLFW.GLFW_KEY_P, OCTAVE_CATEGORY)
    );
    public static final Lazy<KeyMapping>
            NOTE_C = Lazy.of(() -> mapping(OCTAVE_CATEGORY + ".note_c", GLFW.GLFW_KEY_Q, OCTAVE_CATEGORY)),
            NOTE_CS = Lazy.of(() -> mapping(OCTAVE_CATEGORY + ".note_csharp", GLFW.GLFW_KEY_2, OCTAVE_CATEGORY)),
            NOTE_D = Lazy.of(() -> mapping(OCTAVE_CATEGORY + ".note_d", GLFW.GLFW_KEY_W, OCTAVE_CATEGORY)),
            NOTE_DS = Lazy.of(() -> mapping(OCTAVE_CATEGORY + ".note_dsharp", GLFW.GLFW_KEY_3, OCTAVE_CATEGORY)),
            NOTE_E = Lazy.of(() -> mapping(OCTAVE_CATEGORY + ".note_e", GLFW.GLFW_KEY_E, OCTAVE_CATEGORY)),
            NOTE_F = Lazy.of(() -> mapping(OCTAVE_CATEGORY + ".note_f", GLFW.GLFW_KEY_R, OCTAVE_CATEGORY)),
            NOTE_FS = Lazy.of(() -> mapping(OCTAVE_CATEGORY + ".note_fsharp", GLFW.GLFW_KEY_5, OCTAVE_CATEGORY)),
            NOTE_G = Lazy.of(() -> mapping(OCTAVE_CATEGORY + ".note_g", GLFW.GLFW_KEY_T, OCTAVE_CATEGORY)),
            NOTE_GS = Lazy.of(() -> mapping(OCTAVE_CATEGORY + ".note_gsharp", GLFW.GLFW_KEY_6, OCTAVE_CATEGORY)),
            NOTE_A = Lazy.of(() -> mapping(OCTAVE_CATEGORY + ".note_a", GLFW.GLFW_KEY_Y, OCTAVE_CATEGORY)),
            NOTE_AS = Lazy.of(() -> mapping(OCTAVE_CATEGORY + ".note_asharp", GLFW.GLFW_KEY_7, OCTAVE_CATEGORY)),
            NOTE_B = Lazy.of(() -> mapping(OCTAVE_CATEGORY + ".note_b", GLFW.GLFW_KEY_U, OCTAVE_CATEGORY)),
            NOTE_HIGH_C = Lazy.of(() -> mapping(OCTAVE_CATEGORY + ".note_high_c", GLFW.GLFW_KEY_I, OCTAVE_CATEGORY));
    public static final Map<KeyMapping, Integer> HOTKEY_TO_PITCH = Map.ofEntries(
            Map.entry(NOTE_C.get(), 0),
            Map.entry(NOTE_CS.get(), 1),
            Map.entry(NOTE_D.get(), 2),
            Map.entry(NOTE_DS.get(), 3),
            Map.entry(NOTE_E.get(), 4),
            Map.entry(NOTE_F.get(), 5),
            Map.entry(NOTE_FS.get(), 6),
            Map.entry(NOTE_G.get(), 7),
            Map.entry(NOTE_GS.get(), 8),
            Map.entry(NOTE_A.get(), 9),
            Map.entry(NOTE_AS.get(), 10),
            Map.entry(NOTE_B.get(), 11),
            Map.entry(NOTE_HIGH_C.get(), 12)
    );

    /**
     * Every key mapping of the mod, in the order they're shown in the controls menu's categories
     */
    public static final List<KeyMapping> MAPPINGS = List.of(
        VOLUME_UP.get(),
        VOLUME_DOWN.get(),
        TRANSPOSE_UP_MODIFIER.get(),
        TRANSPOSE_DOWN_MODIFIER.get(),
        INSTRUMENT_TYPE_MODIFIER.get(),
        RECORD.get(),
        OPEN_CHAT.get(),

        OCTAVE_DOWN.get(),
        OCTAVE_UP.get(),
        NOTE_C.get(),
        NOTE_CS.get(),
        NOTE_D.get(),
        NOTE_DS.get(),
        NOTE_E.get(),
        NOTE_F.get(),
        NOTE_FS.get(),
        NOTE_G.get(),
        NOTE_GS.get(),
        NOTE_A.get(),
        NOTE_AS.get(),
        NOTE_B.get(),
        NOTE_HIGH_C.get(),

        DAMPEN.get()
    );

    public static final KeyMapping[] DRUMSET_MAPPINGS = {
            NOTE_C.get(),
            NOTE_E.get(),
            NOTE_G.get(),
            NOTE_A.get(),
            NOTE_HIGH_C.get(),
            OCTAVE_UP.get(),

            NOTE_D.get(),
            NOTE_F.get(),
            NOTE_B.get(),
            OCTAVE_DOWN.get(),

            NOTE_CS.get(),
            NOTE_DS.get(),
            NOTE_FS.get(),
            NOTE_GS.get(),
            NOTE_AS.get()
    };

    /* --------------- Builtin Keys --------------- */

    public static final Map<Integer, Integer> HEARTOPIA_KEY_TO_PITCH = Map.ofEntries(
            Map.entry(GLFW.GLFW_KEY_COMMA,        0),  // C
            Map.entry(GLFW.GLFW_KEY_L,            1),  // C#
            Map.entry(GLFW.GLFW_KEY_PERIOD,       2),  // D
            Map.entry(GLFW.GLFW_KEY_SEMICOLON,    3),  // D#
            Map.entry(GLFW.GLFW_KEY_SLASH,        4),  // E
            Map.entry(GLFW.GLFW_KEY_O,            5),  // F
            Map.entry(GLFW.GLFW_KEY_0,            6),  // F#
            Map.entry(GLFW.GLFW_KEY_P,            7),  // G
            Map.entry(GLFW.GLFW_KEY_MINUS,        8),  // G#
            Map.entry(GLFW.GLFW_KEY_LEFT_BRACKET, 9),  // A
            Map.entry(GLFW.GLFW_KEY_EQUAL,       10),  // A#
            Map.entry(GLFW.GLFW_KEY_RIGHT_BRACKET,11), // B

            Map.entry(GLFW.GLFW_KEY_Z,  12), // C
            Map.entry(GLFW.GLFW_KEY_S,  13), // C#
            Map.entry(GLFW.GLFW_KEY_X,  14), // D
            Map.entry(GLFW.GLFW_KEY_D,  15), // D#
            Map.entry(GLFW.GLFW_KEY_C,  16), // E
            Map.entry(GLFW.GLFW_KEY_V,  17), // F
            Map.entry(GLFW.GLFW_KEY_G,  18), // F#
            Map.entry(GLFW.GLFW_KEY_B,  19), // G
            Map.entry(GLFW.GLFW_KEY_H,  20), // G#
            Map.entry(GLFW.GLFW_KEY_N,  21), // A
            Map.entry(GLFW.GLFW_KEY_J,  22), // A#
            Map.entry(GLFW.GLFW_KEY_M,  23), // B

            Map.entry(GLFW.GLFW_KEY_Q,  24), // C
            Map.entry(GLFW.GLFW_KEY_2,  25), // C#
            Map.entry(GLFW.GLFW_KEY_W,  26), // D
            Map.entry(GLFW.GLFW_KEY_3,  27), // D#
            Map.entry(GLFW.GLFW_KEY_E,  28), // E
            Map.entry(GLFW.GLFW_KEY_R,  29), // F
            Map.entry(GLFW.GLFW_KEY_5,  30), // F#
            Map.entry(GLFW.GLFW_KEY_T,  31), // G
            Map.entry(GLFW.GLFW_KEY_6,  32), // G#
            Map.entry(GLFW.GLFW_KEY_Y,  33), // A
            Map.entry(GLFW.GLFW_KEY_7,  34), // A#
            Map.entry(GLFW.GLFW_KEY_U,  35), // B
            Map.entry(GLFW.GLFW_KEY_I,  36)  // high C
    );

    public static final Key[][] GENSHIN_INSTRUMENT_MAPPINGS = createInstrumentMaps(new int[][] {
        {81, 87, 69, 82, 84, 89, 85, 73},
        {65, 83, 68, 70, 71, 72, 74, 75},
        {90, 88, 67, 86, 66, 78, 77, 44}
    });

    // Glorious drum
    public static final GloriousDrumKeys
        DON = new GloriousDrumKeys(83, 75),
        KA = new GloriousDrumKeys(65, 76)
    ;

    public static final class GloriousDrumKeys {
        public final Key left, right;

        private GloriousDrumKeys(final int left, final int right) {
            this.left = create(left);
            this.right = create(right);
        }

        public Key getKey(final boolean isRight) {
            return isRight ? right : left;
        }
    }



    /**
     * Creates a grid of keys.
     * used by {@link GridInstrumentScreen} for managing keyboard input.
     * @param keyCodes A 2D array representing a key grid. Each cell should correspond to a note.
     * @return A 2D key array as described in {@code keyCodes}.
     */
    public static Key[][] createInstrumentMaps(final int[][] keyCodes) {
        final int columns = keyCodes[0].length, rows = keyCodes.length;

        final Key[][] result = new Key[rows][columns];
        for (int i = 0; i < rows; i++)
            for (int j = 0; j < columns; j++)
                result[i][j] = create(keyCodes[i][j]);

        return result;
    }

    private static Key create(final int keyCode) {
        return Type.KEYSYM.getOrCreate(keyCode);
    }

}
