package com.stump.songcraft_instruments.client.compat.watut;

import com.mojang.logging.LogUtils;
import com.stump.songcraft_instruments.platform.Services;
import org.slf4j.Logger;

import java.lang.reflect.Method;

/**
 * Has What Are They Up To count playing notes as being there, for it not to show a player as away in the middle of
 * a song. It doesn't get the keys an instrument uses, nor what comes from a MIDI device.
 * <p>It has no API for this, so what it has is looked up once at runtime. Should another version lack it,
 * notes just don't count.</p>
 * <p>Render thread only.</p>
 */
public final class WatutCompat {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MOD_ID = "watut";

    private static boolean resolved;
    /** Gets its client manager, static */
    private static Method getManager;
    /** Tells the manager that the player did something, {@code null} when unavailable */
    private static Method onAction;

    private WatutCompat() {}

    /**
     * Notes that the client's player just played a note
     */
    public static void onNotePlayed() {
        if (!resolved)
            resolve();
        if (onAction == null)
            return;

        try {
            onAction.invoke(getManager.invoke(null));
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.error("Failed to tell What Are They Up To of a played note; notes won't count as activity", e);
            onAction = null;
        }
    }

    private static void resolve() {
        resolved = true;
        if (!Services.PLATFORM.isModLoaded(MOD_ID))
            return;

        try {
            getManager = Class.forName("com.corosus.watut.WatutMod").getMethod("getPlayerStatusManagerClient");
            onAction = getManager.getReturnType().getMethod("onAction");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOGGER.warn("This version of What Are They Up To isn't supported; it may show players as away while they play", e);
        }
    }
}
