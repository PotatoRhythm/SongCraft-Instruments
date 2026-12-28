package com.stump.songcraft_instruments.client.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.player.Player;

/**
 * A player about to be rendered, or that just was
 */
public record PlayerRender(Player player, PlayerRenderer renderer, float partialTick, PoseStack poseStack) {}
