package com.stump.songcraft_instruments.capability;

import com.stump.songcraft_instruments.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Reads and sets what the mod knows of a player for recording them
 * @see com.stump.songcraft_instruments.platform.IPlatform#getRecordingData
 */
public final class RecordingCapabilityProvider {

    private RecordingCapabilityProvider() {}

    public static void setConnection(final Player player, final BlockPos looperPos, final UUID connectionId) {
        ifPresent(player, (cap) -> cap.setConnection(looperPos, connectionId));
    }
    public static BlockPos getConnectedLooperPos(final Player player) {
        return getProp(player, RecordingCapability::getConnectedLooperPos, null);
    }
    public static UUID getConnectionId(final Player player) {
        return getProp(player, RecordingCapability::getConnectionId, null);
    }

    public static void setParticleColors(final Player player, final int[] colors) {
        ifPresent(player, (cap) -> cap.setParticleColors(colors));
    }
    public static int[] getParticleColors(final Player player) {
        return getProp(player, RecordingCapability::getParticleColors, new int[0]);
    }

    public static void setVolume(final Player player, final int volume) {
        ifPresent(player, (cap) -> cap.setVolume(volume));
    }
    public static int getVolume(final Player player) {
        return getProp(player, RecordingCapability::getVolume, -1);
    }

    public static void setInstrumentSettings(final Player player, final InstrumentSettings settings) {
        ifPresent(player, (cap) -> cap.setInstrumentSettings(settings));
    }
    public static @Nullable InstrumentSettings getInstrumentSettings(final Player player) {
        return getProp(player, RecordingCapability::getInstrumentSettings, null);
    }


    private static <T> T getProp(Player player, Function<RecordingCapability, T> ifExists, T elseVal) {
        final RecordingCapability data = Services.PLATFORM.getRecordingData(player);
        return (data == null) ? elseVal : ifExists.apply(data);
    }
    private static void ifPresent(final Player player, final Consumer<RecordingCapability> action) {
        final RecordingCapability data = Services.PLATFORM.getRecordingData(player);
        if (data != null)
            action.accept(data);
    }
}
