package com.stump.songcraft_instruments.mixins.fabric;

import com.stump.songcraft_instruments.event.CommonHooks;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric's own event is called before the player is sent the entity, so what's sent then would arrive too early
 */
@Mixin(ServerEntity.class)
public abstract class ServerEntityMixin {
    @Shadow @Final
    private Entity entity;

    @Inject(method = "addPairing", at = @At("TAIL"))
    private void songcraft_instruments$onStartTracking(final ServerPlayer player, final CallbackInfo ci) {
        CommonHooks.onStartTracking(entity, player);
    }
}
