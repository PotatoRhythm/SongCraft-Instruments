package com.stump.songcraft_instruments.client.compat.reactivemusic;

import com.mojang.logging.LogUtils;
import com.stump.songcraft_instruments.platform.Services;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Stops the music of Reactive Music, which turns Minecraft's own off and plays its songs outside Minecraft's sounds.
 * <p>It has no API for this, so what it has is looked up once at runtime. Should another version lack it,
 * its music is left playing rather than failing.</p>
 * <p>Render thread only.</p>
 */
public final class ReactiveMusicCompat {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MOD_ID = "reactivemusic";

    /**
     * How long its music stays quiet after the last note at least, in ticks, for when it's set to play
     * songs with little or no pause between them
     */
    private static final int MIN_QUIET_TICKS = 200;

    private static boolean resolved, available;
    /** Its player, static */
    private static Field playerThread;
    private static Method isPlaying, stopPlaying;
    private static Field currentSongpack;
    /** How many ticks it pauses between songs, static */
    private static Method getMusicDelay;
    /** How many ticks it has been pausing for, static */
    private static Field pausedTicks;

    private ReactiveMusicCompat() {}

    /**
     * Stops its current song, and has it pause anew before the next
     * @return Whether a song was playing
     */
    public static boolean stopMusic() {
        if (!isAvailable())
            return false;

        try {
            final Object player = playerThread.get(null), songpack = currentSongpack.get(null);
            if ((player == null) || (songpack == null))
                return false;

            // A song still being opened is left to start, and is stopped by the next note
            final boolean wasPlaying = (boolean) isPlaying.invoke(player);
            if (wasPlaying)
                stopPlaying.invoke(player);

            // It starts the next song once it has paused for longer than the delay
            pausedTicks.setInt(null, Math.min(0, (int) getMusicDelay.invoke(null, songpack) - MIN_QUIET_TICKS));
            return wasPlaying;
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.error("Failed to stop Reactive Music's music; it will be left playing", e);
            available = false;
            return false;
        }
    }

    private static boolean isAvailable() {
        if (resolved)
            return available;
        resolved = true;

        if (!Services.PLATFORM.isModLoaded(MOD_ID))
            return false;

        try {
            final Class<?> main = Class.forName("circuitlord.reactivemusic.ReactiveMusic"),
                player = Class.forName("circuitlord.reactivemusic.PlayerThread");

            playerThread = main.getField("thread");
            currentSongpack = main.getField("currentSongpack");
            getMusicDelay = main.getMethod("getMusicDelay", currentSongpack.getType());
            pausedTicks = main.getDeclaredField("waitForNewSongTicks");
            pausedTicks.setAccessible(true);

            isPlaying = player.getDeclaredMethod("isPlaying");
            isPlaying.setAccessible(true);
            stopPlaying = player.getMethod("resetPlayer");

            available = true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOGGER.warn("This version of Reactive Music isn't supported; playing instruments won't stop its music", e);
        }
        return available;
    }
}
