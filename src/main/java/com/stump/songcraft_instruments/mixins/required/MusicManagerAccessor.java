package com.stump.songcraft_instruments.mixins.required;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import javax.annotation.Nullable;

@Mixin(MusicManager.class)
public interface MusicManagerAccessor {

    @Accessor
    @Nullable
    SoundInstance getCurrentMusic();

}
