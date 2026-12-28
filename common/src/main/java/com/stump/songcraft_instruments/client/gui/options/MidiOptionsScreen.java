package com.stump.songcraft_instruments.client.gui.options;

import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.config.enums.MidiOutOfRangeType;
import com.stump.songcraft_instruments.client.config.enums.SustainPedalMode;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentScreen;
import com.stump.songcraft_instruments.client.gui.options.partial.AbstractInstrumentOptionsScreen;
import com.stump.songcraft_instruments.client.gui.widget.SliderButton;
import com.stump.songcraft_instruments.client.midi.MidiController;
import com.stump.songcraft_instruments.client.util.ClientUtil;
import com.stump.songcraft_instruments.util.CommonUtil;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.GridLayout.RowHelper;
import net.minecraft.client.gui.layouts.SpacerElement;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import org.jetbrains.annotations.Nullable;

import javax.sound.midi.MidiDevice;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

public class MidiOptionsScreen extends AbstractInstrumentOptionsScreen {
    public static final int
        MIN_OCTAVE_SHIFT = -5, MAX_OCTAVE_SHIFT = 5,
        MIN_MIDI_CHANNEL = 0, MAX_MIDI_CHANNEL = 15
    ;

    public MidiOptionsScreen(Component pTitle, Screen prevScreen, Optional<InstrumentScreen> instrumentScreen) {
        super(pTitle, instrumentScreen, prevScreen);
    }


    @Override
    protected void init() {

        final GridLayout grid = new GridLayout();
        grid.defaultCellSetting()
            .padding(ClientUtil.GRID_HORZ_PADDING, ClientUtil.GRID_VERT_PADDING)
            .alignVertically(.5f)
            .alignHorizontallyCenter();

        initOptionsGrid(grid, grid.createRowHelper(2));
        ClientUtil.alignGrid(grid, width, height);
        grid.visitWidgets(this::addRenderableWidget);
        
        
        final Button doneBtn = Button.builder(CommonComponents.GUI_DONE, (btn) -> onClose())
            .width(150)
            .pos((width - 150)/2, ClientUtil.lowerButtonsY(grid.getY(), grid.getHeight(), height))
            .build();

        addRenderableWidget(doneBtn);

    }


    /** The devices this screen was made with */
    private List<String> shownDevices = List.of();
    /** The name of the chosen device, if it was unplugged when this screen was made */
    private @Nullable String unpluggedDevice;

    // Keep the list of devices up to date as they're plugged in and out
    @Override
    public void tick() {
        super.tick();
        if (!shownDevices.equals(MidiController.getKnownDevices()))
            rebuildWidgets();
    }

    protected void initDeviceSection(final GridLayout grid, final RowHelper rowHelper) {
        final CycleButton<Boolean> midiEnabled = CycleButton.booleanBuilder(CommonComponents.OPTION_ON, CommonComponents.OPTION_OFF)
            .withInitialValue(ModClientConfigs.MIDI_ENABLED.get())
            .create(0, 0,
                getBigButtonWidth(), getButtonHeight(),
                Component.translatable("button.songcraft_instruments.midiEnabled"), this::onMidiEnabledChanged
            );
        rowHelper.addChild(midiEnabled, 2);

        final SliderButton inputSensitivity = new SliderButton(getSmallButtonWidth(),
                ModClientConfigs.MIDI_IN_SENSITIVITY.get(), 0, 1) {

            private static final DecimalFormat D_FORMAT = new DecimalFormat("0.0");

            @Override
            public Component getMessage() {
                return Component.translatable("button.songcraft_instruments.inputSensitivity").append(": "
                    + D_FORMAT.format(ModClientConfigs.MIDI_IN_SENSITIVITY.get() * 100)+"%"
                );
            }

            @Override
            protected void applyValue() {
                onMidiSensitivityChanged(this, value);
            }
        };

        final CycleButton<Boolean> fixedTouch = CycleButton.booleanBuilder(CommonComponents.OPTION_ON, CommonComponents.OPTION_OFF)
            .withInitialValue(ModClientConfigs.FIXED_TOUCH.get())
            .withTooltip((value) -> Tooltip.create(Component.translatable("button.songcraft_instruments.fixedTouch.tooltip")))
            .create(0, 0,
                getSmallButtonWidth(), getButtonHeight(),
                Component.translatable("button.songcraft_instruments.fixedTouch"), (btn, val) -> {
                    onFixedTouchChanged(btn, val);
                    inputSensitivity.active = !val;
                }
            );

        inputSensitivity.active = !ModClientConfigs.FIXED_TOUCH.get();

        rowHelper.addChild(fixedTouch);
        rowHelper.addChild(inputSensitivity);

        MidiController.reloadDevices();
        MidiController.loadByConfigs();
        shownDevices = MidiController.getKnownDevices();

        // Offer the chosen device even while it's unplugged, so it isn't forgotten
        final int chosenDevice = MidiController.getChosenDevice();
        if (chosenDevice == MidiController.UNPLUGGED_DEVICE)
            unpluggedDevice = ModClientConfigs.MIDI_DEVICE_NAME.get();
        else if (chosenDevice != MidiController.NO_DEVICE)
            unpluggedDevice = null;

        final List<Integer> devices = new ArrayList<>(getMidiDevicesRange());
        if (unpluggedDevice != null)
            devices.add(MidiController.UNPLUGGED_DEVICE);

        final CycleButton<Integer> midiDevice = CycleButton.<Integer>builder((value) -> {
                if (value == MidiController.UNPLUGGED_DEVICE)
                    return Component.translatable("button.songcraft_instruments.midiDevice.unplugged", unpluggedDevice);

                final MidiDevice.Info info = MidiController.getInfoFromIndex(value);
                return (info == null)
                    ? Component.translatable("button.none")
                    : Component.literal(MidiController.infoAsString(info));
            })
                .withValues(devices)
                .withInitialValue(chosenDevice)
                .create(0, 0,
                    getBigButtonWidth(), getButtonHeight(),
                    Component.translatable("button.songcraft_instruments.midiDevice"), this::onMidiDeviceChanged
                );
        rowHelper.addChild(midiDevice, 2);
    }
        
    protected void initThatOtherSection(final GridLayout grid, final RowHelper rowHelper) {
        final SliderButton octaveShift = new SliderButton(
            getBigButtonWidth(),
            ModClientConfigs.OCTAVE_SHIFT.get(), MIN_OCTAVE_SHIFT, MAX_OCTAVE_SHIFT) {

                @Override
                public Component getMessage() {
                    return Component.translatable("button.songcraft_instruments.midiOctaveShift").append(": "
                        + ModClientConfigs.OCTAVE_SHIFT.get()
                    );
                }
                
                @Override
                protected void applyValue() {
                    onOctaveShiftChanged(this, (int) getValueClamped());
                }
        };
        rowHelper.addChild(octaveShift, 2);


        final SliderButton midiChannel = new SliderButton(getSmallButtonWidth(),
            ModClientConfigs.MIDI_CHANNEL.get(), MIN_MIDI_CHANNEL, MAX_MIDI_CHANNEL) {

                @Override
                public Component getMessage() {
                    return Component.translatable("button.songcraft_instruments.midiChannel").append(": "
                        + ModClientConfigs.MIDI_CHANNEL.get()
                    );
                }
                
                @Override
                protected void applyValue() {
                    onMidiChannelChanged(this, (int) getValueClamped());
                }
        };

        final CycleButton<Boolean> acceptAllChannels = CycleButton.booleanBuilder(CommonComponents.OPTION_ON, CommonComponents.OPTION_OFF)
            .withInitialValue(ModClientConfigs.ACCEPT_ALL_CHANNELS.get())
            .create(0, 0,
                getSmallButtonWidth(), getButtonHeight(),
                Component.translatable("button.songcraft_instruments.acceptAllChannels"), (btn, val) -> {
                    onAcceptAllChannelsChanged(btn, val);
                    midiChannel.active = !val;
                }
        );

        midiChannel.active = !acceptAllChannels.getValue();

        rowHelper.addChild(acceptAllChannels);
        rowHelper.addChild(midiChannel);

        final CycleButton<Boolean> truePitch = CycleButton.booleanBuilder(CommonComponents.OPTION_ON, CommonComponents.OPTION_OFF)
            .withInitialValue(ModClientConfigs.MIDI_TRUE_PITCH.get())
            .withTooltip((value) -> Tooltip.create(Component.translatable("button.songcraft_instruments.midi_true_pitch.tooltip")))
            .create(0, 0,
                getSmallButtonWidth(), getButtonHeight(),
                Component.translatable("button.songcraft_instruments.midi_true_pitch"), this::onTruePitchChanged
            );
        final CycleButton<MidiOutOfRangeType> outOfRange = CycleButton.<MidiOutOfRangeType>builder((type) -> Component.translatable(type.getKey()))
            .withValues(MidiOutOfRangeType.values())
            .withInitialValue(ModClientConfigs.MIDI_OUT_OF_RANGE.get())
            .withTooltip((value) -> Tooltip.create(Component.translatable(value.getKey() + ".tooltip")))
            .create(0, 0,
                getSmallButtonWidth(), getButtonHeight(),
                Component.translatable("button.songcraft_instruments.midi_out_of_range"), this::onOutOfRangeChanged
            );

        rowHelper.addChild(truePitch);
        rowHelper.addChild(outOfRange);

        final CycleButton<SustainPedalMode> sustainPedal = CycleButton.<SustainPedalMode>builder((mode) -> Component.translatable(mode.getKey()))
            .withValues(SustainPedalMode.values())
            .withInitialValue(ModClientConfigs.SUSTAIN_PEDAL.get())
            .withTooltip((value) -> Tooltip.create(Component.translatable(value.getKey() + ".tooltip")))
            .create(0, 0,
                getBigButtonWidth(), getButtonHeight(),
                Component.translatable("button.songcraft_instruments.sustain_pedal"), this::onSustainPedalChanged
            );
        rowHelper.addChild(sustainPedal, 2);
    }


    protected void initOptionsGrid(final GridLayout grid, final RowHelper rowHelper) {
        initDeviceSection(grid, rowHelper);

        rowHelper.addChild(SpacerElement.height(7), 2);

        initThatOtherSection(grid, rowHelper);
    }

    /**
     * @return A list of available MIDI devices by their indexes, including -1 for None
     */
    public static List<Integer> getMidiDevicesRange() {
        return IntStream.range(-1, MidiController.DEVICES.size())
            .boxed().toList();
    }


    
    protected void onMidiEnabledChanged(final CycleButton<Boolean> button, final boolean value) {
        ModClientConfigs.MIDI_ENABLED.set(value);
        MidiController.loadByConfigs();
    }

    protected void onMidiDeviceChanged(final CycleButton<Integer> button, final int value) {
        if (value == MidiController.UNPLUGGED_DEVICE)
            MidiController.chooseDevice(unpluggedDevice);
        else
            MidiController.chooseDevice(value);

        MidiController.loadByConfigs();
    }

    
    protected void onOctaveShiftChanged(final AbstractSliderButton button, final int value) {
        if (ModClientConfigs.OCTAVE_SHIFT.get() != value)
            ModClientConfigs.OCTAVE_SHIFT.set(value);
    }

    protected void onFixedTouchChanged(final CycleButton<Boolean> button, final boolean value) {
        ModClientConfigs.FIXED_TOUCH.set(value);
    }
    protected void onMidiSensitivityChanged(final AbstractSliderButton button, double value) {
        value = CommonUtil.round(value, 3);

        if (ModClientConfigs.MIDI_IN_SENSITIVITY.get() != value)
            ModClientConfigs.MIDI_IN_SENSITIVITY.set(value);
    }
    protected void onAcceptAllChannelsChanged(final CycleButton<Boolean> button, final boolean value) {
        ModClientConfigs.ACCEPT_ALL_CHANNELS.set(value);
    }
    protected void onTruePitchChanged(final CycleButton<Boolean> button, final boolean value) {
        ModClientConfigs.MIDI_TRUE_PITCH.set(value);
    }
    protected void onOutOfRangeChanged(final CycleButton<MidiOutOfRangeType> button, final MidiOutOfRangeType value) {
        ModClientConfigs.MIDI_OUT_OF_RANGE.set(value);
    }
    protected void onSustainPedalChanged(final CycleButton<SustainPedalMode> button, final SustainPedalMode value) {
        ModClientConfigs.SUSTAIN_PEDAL.set(value);
    }
    protected void onMidiChannelChanged(final AbstractSliderButton button, final int value) {
        if (ModClientConfigs.MIDI_CHANNEL.get() != value)
            ModClientConfigs.MIDI_CHANNEL.set(value);
    }
}
