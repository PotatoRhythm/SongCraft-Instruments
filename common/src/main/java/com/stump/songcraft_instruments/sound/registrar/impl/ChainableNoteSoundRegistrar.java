package com.stump.songcraft_instruments.sound.registrar.impl;

import com.stump.songcraft_instruments.platform.registry.Registrar;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * Defined a chainable registrar. All extra parameters
 * should be implemented via {@link ChainableNoteSoundRegistrar#paramsMap}.
 * @param <T> The registered sound type
 * @param <R> The registrar type
 */
public abstract class ChainableNoteSoundRegistrar<T, R extends AbstractNoteSoundRegistrar<T, R>> extends AbstractNoteSoundRegistrar<T, R> {
    public ChainableNoteSoundRegistrar(Registrar<SoundEvent> soundRegistrar, ResourceLocation baseSoundLocation) {
        super(soundRegistrar, baseSoundLocation);
    }

    public abstract T[] register(final T[] noteSounds);

    protected final ArrayList<T> stackedSounds = new ArrayList<>();


    /**
     * Registers all NoteSounds added via chained {@link ChainedNoteSoundRegistrar#add}
     */
    public T[] registerAll() {
        return register(stackedSounds.toArray(noteArrayGenerator()));
    }
    protected abstract IntFunction<T[]> noteArrayGenerator();


    // Params map implementations
    protected final Map<String, Object> paramsMap = new HashMap<>();

    protected static boolean getBool(Map<String, Object> paramsMap, String param) {
        return getBool(paramsMap, param, false);
    }
    protected static boolean getBool(Map<String, Object> paramsMap, String param, boolean def) {
        return (boolean) paramsMap.getOrDefault(param, def);
    }
}
