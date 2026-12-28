package com.stump.songcraft_instruments.mixins.fabric;

import com.stump.songcraft_instruments.event.CommonHooks;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric's own events are called before the player is in the world, and for players that never got into it
 */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void songcraft_instruments$onJoin(final Connection connection, final ServerPlayer player, final CallbackInfo ci) {
        CommonHooks.onPlayerJoin(player);
    }
    @Inject(method = "remove", at = @At("HEAD"))
    private void songcraft_instruments$onLeave(final ServerPlayer player, final CallbackInfo ci) {
        CommonHooks.onPlayerLeave(player);
    }
}
