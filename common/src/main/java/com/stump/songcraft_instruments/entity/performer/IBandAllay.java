package com.stump.songcraft_instruments.entity.performer;

/**
 * An allay that knows whether it plays along with a looper, on the client as well as the server.
 * Implemented on allays by {@link com.stump.songcraft_instruments.mixins.optional.AllayMixin}.
 * @see AllayBand
 */
public interface IBandAllay {
    /**
     * @return Whether the allay plays a looper's track, as the server last synced it
     */
    boolean songcraft_instruments$playsAlong();
}
