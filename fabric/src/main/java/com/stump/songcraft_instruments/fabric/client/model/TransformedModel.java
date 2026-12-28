package com.stump.songcraft_instruments.fabric.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.renderer.v1.model.WrapperBakedModel;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.Nullable;

/**
 * An item model placed in a way of its own, rather than by its display settings alone
 */
public interface TransformedModel {
    /**
     * Places the model
     * @return The model to render in place of this one
     */
    BakedModel applyTransform(ItemDisplayContext context, PoseStack poseStack, boolean leftHand);

    /**
     * Places any model
     * @return The model to render in place of the given one
     */
    static BakedModel applyTransform(final BakedModel model, final ItemDisplayContext context, final PoseStack poseStack,
                                     final boolean leftHand) {
        final TransformedModel transformed = find(model);
        if (transformed != null)
            return transformed.applyTransform(context, poseStack, leftHand);

        model.getTransforms().getTransform(context).apply(leftHand, poseStack);
        return model;
    }

    /**
     * @return The given model, or the one within it if another mod wrapped it, that is placed in a way of its own. Null if none is
     */
    static @Nullable TransformedModel find(final @Nullable BakedModel model) {
        BakedModel current = model;
        while (current != null) {
            if (current instanceof TransformedModel transformed)
                return transformed;
            current = (current instanceof WrapperBakedModel wrapper) ? wrapper.getWrappedModel() : null;
        }
        return null;
    }
}
