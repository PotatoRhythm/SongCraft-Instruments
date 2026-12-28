package com.stump.songcraft_instruments.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A mob that hears the notes played around it, for a while after each one. Server side.
 * Implemented on every mob by {@link com.stump.songcraft_instruments.mixins.optional.MobMixin}.
 * @see MusicListeners
 */
public interface IMusicListener {
    /**
     * Has the mob hear a note
     * @param performer The entity who played it, or null when it was relayed by a speaker or looper
     * @param source Where the note came from
     */
    void songcraft_instruments$hearNote(@Nullable Entity performer, Vec3 source);

    /**
     * @return Where the music the mob is hearing comes from, following its performer, or null if it heard none lately
     */
    @Nullable Vec3 songcraft_instruments$musicSource();

    /**
     * @return Whether the mob heard music lately within the given distance of it
     */
    default boolean songcraft_instruments$hearsMusic(final double range) {
        final Vec3 source = songcraft_instruments$musicSource();
        return (source != null) && source.closerThan(((Entity) this).position(), range);
    }

    /**
     * @return Whether the mob is listening to music: it heard some close by, and isn't busy fighting, sleeping or trading
     */
    boolean songcraft_instruments$isListening();
}
