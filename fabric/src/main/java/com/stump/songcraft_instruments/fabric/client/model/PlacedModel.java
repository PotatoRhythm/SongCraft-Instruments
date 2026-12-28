package com.stump.songcraft_instruments.fabric.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.client.platform.ItemPlacement;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * An item model first offered to be placed by an {@link ItemPlacement}
 */
public final class PlacedModel extends ForwardingBakedModel implements TransformedModel {
    private final ItemPlacement placement;

    public PlacedModel(final BakedModel model, final ItemPlacement placement) {
        this.wrapped = model;
        this.placement = placement;
    }

    @Override
    public BakedModel applyTransform(final ItemDisplayContext context, final PoseStack poseStack, final boolean leftHand) {
        return placement.place(context, poseStack) ? wrapped
            : TransformedModel.applyTransform(wrapped, context, poseStack, leftHand);
    }
}
