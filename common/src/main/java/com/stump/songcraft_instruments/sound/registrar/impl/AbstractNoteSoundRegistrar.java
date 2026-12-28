package com.stump.songcraft_instruments.sound.registrar.impl;

import com.stump.songcraft_instruments.platform.registry.Registrar;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public abstract class AbstractNoteSoundRegistrar<T, R extends AbstractNoteSoundRegistrar<T, R>> {
    protected final ResourceLocation baseSoundLocation;
    protected final Registrar<SoundEvent> soundRegistrar;

    public AbstractNoteSoundRegistrar(Registrar<SoundEvent> soundRegistrar, ResourceLocation baseSoundLocation) {
        this.baseSoundLocation = baseSoundLocation;
        this.soundRegistrar = soundRegistrar;
    }

    public abstract R getThis();
}
