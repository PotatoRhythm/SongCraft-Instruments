package com.stump.songcraft_instruments.client.gui.instrument.gloriousdrum;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentScreen;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentThemeLoader;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.NoteButton;
import com.stump.songcraft_instruments.client.gui.options.partial.InstrumentOptionsScreen;
import com.stump.songcraft_instruments.client.midi.InstrumentMidiReceiver;
import com.mojang.blaze3d.platform.InputConstants.Key;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.layouts.LinearLayout.Orientation;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public class AratakisGreatAndGloriousDrumScreen extends InstrumentScreen {
    public static final ResourceLocation INSTRUMENT_ID = new ResourceLocation(SCInstrumentMod.MODID, "glorious_drum");

    @Override
    public ResourceLocation getInstrumentId() {
        return INSTRUMENT_ID;
    }

    
    /**
     * Maps keycodes to their respected note button
     */
    private final HashMap<Key, NoteButton> notes = new HashMap<>();
    @Override
    public Map<Key, NoteButton> getNoteMap() {
        return notes;
    }

    @Override
    protected InstrumentOptionsScreen initInstrumentOptionsScreen() {
        return new GloriousDrumOptionsScreen(this);
    }


    @Override
    protected void init() {
        initControlBar(height/2 + 20);

        final LinearLayout layout1 = createRow(GloriousDrumButtonType.DON, 2f),
            layout2 = createRow(GloriousDrumButtonType.KA, 1.3f);

        // Make layout magic
        layout1.arrangeElements();
        layout2.arrangeElements();

        layout1.setPosition((width - layout1.getWidth()) / 2, (int)(height * .8f));
        layout2.setPosition((width - layout2.getWidth()) / 2, layout1.getY() - layout1.getHeight()/2);

        layout1.arrangeElements();
        layout2.arrangeElements();

        
        layout1.visitWidgets(this::addRenderableWidget);
        layout2.visitWidgets(this::addRenderableWidget);

        // Initialize all the notes
        notesIterable().forEach(NoteButton::init);

        super.init();
    }

    private LinearLayout createRow(GloriousDrumButtonType type, float widthPercent) {
        final LinearLayout layout = new LinearLayout(
            0, 0,
            (int)(width/widthPercent), getNoteSize(),
            Orientation.HORIZONTAL
        );

        createButton(type, layout, false);
        createButton(type, layout, true);

        return layout;
    }
    private GloriousDrumNoteButton createButton(GloriousDrumButtonType btnType, LinearLayout container, boolean isRight) {
        final GloriousDrumNoteButton btn = new GloriousDrumNoteButton(btnType, isRight, this);

        container.addChild(btn);
        notes.put(btn.getKey(), btn);

        return btn;
    }

    public static final InstrumentThemeLoader THEME_LOADER = new InstrumentThemeLoader(INSTRUMENT_ID);
    @Override
    public InstrumentThemeLoader getThemeLoader() {
        return THEME_LOADER;
    }
    

    @Override
    public InstrumentMidiReceiver initMidiReceiver() {
        return new InstrumentMidiReceiver(this) {
            
            private static boolean donRight = false, kaRight = false;

            // Drum hits ring out whatever the pedal does
            @Override
            protected boolean usesSustainPedal() {
                return false;
            }

            @Override
            protected @Nullable NoteButton handleMidiPress(int note, int key) {
                final boolean isKa = (ddt() == DominantGloriousDrumType.KA) || ((ddt() == DominantGloriousDrumType.BOTH) && (note >= 12));

                setPitch(note - (isKa ? 19 : 2));

                for (final NoteButton noteButton : notesIterable()) {
                    final GloriousDrumNoteButton dnb = (GloriousDrumNoteButton) noteButton;
                    if (dnb.btnType != (isKa ? GloriousDrumButtonType.KA : GloriousDrumButtonType.DON))
                        continue;
                    
                    // Toggle between left/right keys
                    // just visually fun stuff
                    if (isKa) {
                        if (dnb.isRight == kaRight) {
                            kaRight = !kaRight;
                            return dnb;
                        }
                    } else {
                        if (dnb.isRight == donRight) {
                            donRight = !donRight;
                            return dnb;
                        }
                    }
                }

                return null;
            }

            @Override
            protected NoteButton getLowestNote() {
                // Get the first don
                return notes.values().stream()
                    .map((btn) -> ((GloriousDrumNoteButton)btn))
                    .filter((btn) -> btn.btnType == getDrumTypeOf(GloriousDrumButtonType.DON))
                    .findFirst().get();
            }
            @Override
            protected NoteButton getHighestNote() {
                // Get the first ka
                return notes.values().stream()
                    .map((btn) -> ((GloriousDrumNoteButton)btn))
                    .filter((btn) -> btn.btnType == getDrumTypeOf(GloriousDrumButtonType.KA))
                    .findFirst().get();
            }

            /**
             * @param btnType The preferred button type
             * @return The preferred button type if {@code ddt} is {@link DominantGloriousDrumType#BOTH both},
             * or the other when forced to.
             */
            private GloriousDrumButtonType getDrumTypeOf(GloriousDrumButtonType btnType) {
                DominantGloriousDrumType ddt = ddt();

                return (ddt == DominantGloriousDrumType.BOTH)
                    ? btnType
                    : ((ddt == DominantGloriousDrumType.DON)
                        ? GloriousDrumButtonType.DON
                        : GloriousDrumButtonType.KA
                    )
                ;
            }


            @Override
            protected int minMidiNote() {
                return ((ddt() == DominantGloriousDrumType.BOTH) || ddt() == DominantGloriousDrumType.DON) ? -10 : 7;
            }
            @Override
            protected int maxMidiNote() {
                return ((ddt() == DominantGloriousDrumType.BOTH) || ddt() == DominantGloriousDrumType.KA) ? 32 : 15;
            }
        };
    }

    

    /**
     * Shorthand for {@code ModClientConfigs.DOMINANT_DRUM_TYPE.get()}
     */
    private static DominantGloriousDrumType ddt() {
        return ModClientConfigs.DOMINANT_DRUM_TYPE.get();
    }
}