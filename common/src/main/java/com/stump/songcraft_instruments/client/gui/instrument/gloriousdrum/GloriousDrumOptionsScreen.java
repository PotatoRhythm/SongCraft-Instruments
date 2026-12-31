package com.stump.songcraft_instruments.client.gui.instrument.gloriousdrum;

import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.label.INoteLabel;
import com.stump.songcraft_instruments.client.gui.options.partial.LabelOptionsScreen;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;

public class GloriousDrumOptionsScreen extends LabelOptionsScreen<GloriousDrumNoteLabel> {

    public GloriousDrumOptionsScreen(AratakisGreatAndGloriousDrumScreen screen) {
        super(screen);
    }
    

    @Override
    public INoteLabel[] getLabels() {
        return GloriousDrumNoteLabel.availableVals();
    }
    @Override
    protected EnumValue<GloriousDrumNoteLabel> labelConfig() {
        return ModClientConfigs.GLORIOUS_DRUM_LABEL_TYPE;
    }

    @Override
    protected GloriousDrumMidiOptionsScreen midiOptionsScreen() {
        return new GloriousDrumMidiOptionsScreen(MIDI_OPTIONS, this, instrumentScreen);
    }
}
