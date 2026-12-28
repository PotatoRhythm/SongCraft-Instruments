package com.stump.songcraft_instruments.event;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * A player using an entity. Posted on both the client and the server
 */
public record EntityInteractEvent(Player player, Entity target, InteractionHand hand) {}
