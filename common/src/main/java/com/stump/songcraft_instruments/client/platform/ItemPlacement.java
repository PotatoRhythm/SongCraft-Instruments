package com.stump.songcraft_instruments.client.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Places an item's model in place of its display settings
 */
@FunctionalInterface
public interface ItemPlacement {
    /**
     * @return Whether the model was placed. If not, its own display settings place it as usual
     */
    boolean place(ItemDisplayContext context, PoseStack poseStack);
}
