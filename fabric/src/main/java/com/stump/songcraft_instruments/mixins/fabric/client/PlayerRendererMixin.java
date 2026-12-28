package com.stump.songcraft_instruments.mixins.fabric.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.client.ClientHooks;
import com.stump.songcraft_instruments.client.animation.PlayerRender;
import com.stump.songcraft_instruments.client.item.ItemClientExt;
import com.stump.songcraft_instruments.fabric.client.ItemExtensions;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {
    private static final String RENDER = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    // Only at the end, for items that are held like any other
    @ModifyReturnValue(method = "getArmPose", at = @At("TAIL"))
    private static ArmPose songcraft_instruments$getArmPose(final ArmPose original, final AbstractClientPlayer player,
                                                            final InteractionHand hand) {
        final ItemStack stack = player.getItemInHand(hand);
        final ItemClientExt ext = ItemExtensions.get(stack.getItem());
        final ArmPose pose = (ext == null) ? null : ext.getArmPose(player, hand, stack);
        return (pose == null) ? original : pose;
    }

    @Inject(method = RENDER, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void songcraft_instruments$preRender(final AbstractClientPlayer player, final float yaw, final float partialTick,
                                                 final PoseStack poseStack, final MultiBufferSource buffer, final int light,
                                                 final CallbackInfo ci) {
        final PlayerRender render = songcraft_instruments$render(player, partialTick, poseStack);
        ClientHooks.onPoseRenderedPlayer(render);
        ClientHooks.onPreRenderPlayer(render);
    }
    @Inject(method = RENDER, at = @At("RETURN"))
    private void songcraft_instruments$postRender(final AbstractClientPlayer player, final float yaw, final float partialTick,
                                                  final PoseStack poseStack, final MultiBufferSource buffer, final int light,
                                                  final CallbackInfo ci) {
        ClientHooks.onPostRenderPlayer(songcraft_instruments$render(player, partialTick, poseStack));
    }

    @Unique
    private PlayerRender songcraft_instruments$render(final AbstractClientPlayer player, final float partialTick, final PoseStack poseStack) {
        return new PlayerRender(player, (PlayerRenderer) (Object) this, partialTick, poseStack);
    }
}
