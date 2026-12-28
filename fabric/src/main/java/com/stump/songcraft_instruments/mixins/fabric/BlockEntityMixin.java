package com.stump.songcraft_instruments.mixins.fabric;

import com.stump.songcraft_instruments.fabric.PersistentData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntity.class)
public abstract class BlockEntityMixin implements PersistentData {
    @Unique
    private CompoundTag songcraft_instruments$persistentData;

    @Override
    public CompoundTag songcraft_instruments$getPersistentData() {
        if (songcraft_instruments$persistentData == null)
            songcraft_instruments$persistentData = new CompoundTag();
        return songcraft_instruments$persistentData;
    }

    @Inject(method = "load", at = @At("HEAD"))
    private void songcraft_instruments$load(final CompoundTag tag, final CallbackInfo ci) {
        songcraft_instruments$persistentData = PersistentData.load(tag, songcraft_instruments$persistentData);
    }
    @Inject(method = "saveAdditional", at = @At("HEAD"))
    private void songcraft_instruments$save(final CompoundTag tag, final CallbackInfo ci) {
        if (songcraft_instruments$persistentData != null)
            tag.put(PersistentData.TAG, songcraft_instruments$persistentData.copy());
    }
}
