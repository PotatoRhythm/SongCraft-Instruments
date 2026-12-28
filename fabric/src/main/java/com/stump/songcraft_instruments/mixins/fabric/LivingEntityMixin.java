package com.stump.songcraft_instruments.mixins.fabric;

import com.stump.songcraft_instruments.event.CommonHooks;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void songcraft_instruments$onTick(final CallbackInfo ci) {
        CommonHooks.onLivingTick((LivingEntity) (Object) this);
    }
}
