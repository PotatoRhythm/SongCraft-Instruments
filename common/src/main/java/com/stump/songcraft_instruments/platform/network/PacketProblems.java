package com.stump.songcraft_instruments.platform.network;

import com.mojang.logging.LogUtils;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Logs packets that could not be read or handled. Anyone can send those as fast as they like, so each kind of
 * problem is only logged once a minute, along with how often it came up since.
 */
final class PacketProblems {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long INTERVAL_MS = 60_000;

    /** By the message logged, of which there are only a few for each type of packet and player */
    private static final Map<String, Problem> PROBLEMS = new ConcurrentHashMap<>();

    private PacketProblems() {}

    /**
     * May be called from any thread
     */
    static void log(final String message, final @Nullable Exception cause) {
        final int unlogged = PROBLEMS.computeIfAbsent(message, (key) -> new Problem()).onProblem(System.nanoTime() / 1_000_000);
        if (unlogged == 0)
            LOGGER.error(message, cause);
        else if (unlogged > 0)
            LOGGER.error("{} ({} more times since this was last logged)", message, unlogged, cause);
    }

    private static final class Problem {
        private boolean logged = false;
        private long lastLogged;
        private int unlogged = 0;

        /**
         * @return How many times the problem came up without being logged, or -1 for it not to be logged now either
         */
        synchronized int onProblem(final long now) {
            if (logged && now - lastLogged < INTERVAL_MS) {
                unlogged++;
                return -1;
            }

            final int result = unlogged;
            logged = true;
            lastLogged = now;
            unlogged = 0;
            return result;
        }
    }
}
