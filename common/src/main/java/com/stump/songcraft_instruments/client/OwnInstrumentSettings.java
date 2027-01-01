package com.stump.songcraft_instruments.client;

import com.stump.songcraft_instruments.capability.InstrumentSettings;
import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.config.enums.SoundType;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentScreen;
import com.stump.songcraft_instruments.client.gui.instrument.partial.SoundTypeOption;
import com.stump.songcraft_instruments.client.gui.instrument.partial.grid.GridInstrumentScreen;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.networking.packet.instrument.c2s.C2SInstrumentSettingsPacket;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps the server updated on how we have set up the instrument we are playing, for other players to see
 * @see com.stump.songcraft_instruments.client.gui.InstrumentSettingsOverlay
 */
public final class OwnInstrumentSettings {
    private static final Minecraft MINECRAFT = Minecraft.getInstance();
    /** How often to look for changes, in ticks. Dragging the volume slider makes for one every tick */
    private static final int CHECK_INTERVAL = 5;

    /** The settings last sent to the server, or null to send them again */
    private static @Nullable InstrumentSettings sent;
    private static int ticks = 0;

    private OwnInstrumentSettings() {}

    public static void onClientTick() {
        if ((MINECRAFT.player == null) || (++ticks % CHECK_INTERVAL != 0))
            return;

        InstrumentScreen.getCurrentScreen(MINECRAFT).map(OwnInstrumentSettings::settingsOf).ifPresent((settings) -> {
            if (settings.equals(sent))
                return;

            sent = settings;
            SCPacketHandler.sendToServer(new C2SInstrumentSettingsPacket(settings));
        });
    }

    public static void onLevelUnload() {
        sent = null;
    }

    private static InstrumentSettings settingsOf(final InstrumentScreen screen) {
        final SoundTypeOption<?> option = screen.soundTypeOption();
        final SoundType soundType = screen.getPreferredSoundType();
        final String soundKey = ((option != null) && (soundType != null))
            ? (option.buttonKey() + "." + soundType.getName())
            : InstrumentScreen.getOnlySoundKey(screen.getInstrumentId());

        return new InstrumentSettings(screen.getInstrumentId(), (soundKey == null) ? "" : soundKey, screen.volume,
            // Drums and pads aren't transposed
            (screen instanceof GridInstrumentScreen) ? ModClientConfigs.TRANSPOSE.get() : null);
    }
}
