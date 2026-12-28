package com.stump.songcraft_instruments.mixins.fabric;

import com.stump.songcraft_instruments.event.CommonHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fabric only has an event for after the player changed dimension
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Inject(method = "changeDimension", at = @At("HEAD"))
    private void songcraft_instruments$onChangeDimension(final ServerLevel destination, final CallbackInfoReturnable<Entity> cir) {
        CommonHooks.onPlayerChangingDimension((ServerPlayer) (Object) this);
    }
    @Inject(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDFF)V", at = @At("HEAD"))
    private void songcraft_instruments$onTeleport(final ServerLevel destination, final double x, final double y, final double z,
                                                  final float yaw, final float pitch, final CallbackInfo ci) {
        final ServerPlayer player = (ServerPlayer) (Object) this;
        if (destination != player.level())
            CommonHooks.onPlayerChangingDimension(player);
    }
}
