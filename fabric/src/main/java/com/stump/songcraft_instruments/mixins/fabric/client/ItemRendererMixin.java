package com.stump.songcraft_instruments.mixins.fabric.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.fabric.client.model.TransformedModel;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Has the mod's models that are placed in a way of their own be so
 */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/block/model/ItemTransform;apply(ZLcom/mojang/blaze3d/vertex/PoseStack;)V"))
    private void songcraft_instruments$applyTransform(final ItemTransform transform, final boolean leftHand, final PoseStack poseStack,
                                                      final Operation<Void> original,
                                                      @Local(argsOnly = true) final ItemDisplayContext context,
                                                      @Local(argsOnly = true) final LocalRef<BakedModel> model) {
        final TransformedModel transformed = TransformedModel.find(model.get());
        if (transformed == null)
            original.call(transform, leftHand, poseStack);
        else
            model.set(transformed.applyTransform(context, poseStack, leftHand));
    }
}
