package com.stump.songcraft_instruments.client.gui.instrument.ukulele;

import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.gui.options.partial.SingleButtonOptionsScreen;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

public class UkuleleOptionsScreen extends SingleButtonOptionsScreen {

    public UkuleleOptionsScreen(final UkuleleScreen screen) {
        super(screen);
    }

    private UkuleleScreen screen() {
        return (UkuleleScreen) instrumentScreen.get();
    }

    @Override
    protected AbstractButton constructButton() {
        return CycleButton.<Ukulele3rdOctaveType>builder((value) ->
            Component.translatable(value.key)
        )
            .withValues(Ukulele3rdOctaveType.values())
            .withInitialValue(screen().octaveType)
            .withTooltip((value) -> {
                if (value == Ukulele3rdOctaveType.TREBLE) {
                    return Tooltip.create(Component.translatable(value.key + ".tooltip"));
                }

                return null;
            })
            .create(0, 0,
                getBigButtonWidth(), getButtonHeight(),
                Component.translatable("button.songcraft_instruments.ukulele_3rd_octave"), this::onUkuleleOctaveChanged
            );
    }

    private void onUkuleleOctaveChanged(CycleButton<Ukulele3rdOctaveType> button, Ukulele3rdOctaveType value) {
        screen().octaveType = value;
        queueToSave("ukulele_3rd_octave_type", () -> ModClientConfigs.UKULELE_3RD_OCTAVE_TYPE.set(value));
    }
}