package com.stump.songcraft_instruments.client.gui.options.partial;

import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentScreen;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.label.INoteLabel;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;
import org.jetbrains.annotations.Nullable;

/**
 * The options of an instrument that has note labels of its own, saved in its own config
 */
public abstract class LabelOptionsScreen<T extends Enum<T> & INoteLabel> extends InstrumentOptionsScreen {

    public LabelOptionsScreen(final @Nullable InstrumentScreen screen) {
        super(screen);
    }

    /**
     * @return The config value storing the chosen label
     */
    protected abstract EnumValue<T> labelConfig();

    @Override
    public T getCurrentLabel() {
        return labelConfig().get();
    }

    @Override
    protected void saveLabel(final INoteLabel newLabel) {
        final Class<T> labelType = getCurrentLabel().getDeclaringClass();
        if (labelType.isInstance(newLabel))
            labelConfig().set(labelType.cast(newLabel));
    }
}
