package com.stump.songcraft_instruments.client.item;

import com.stump.songcraft_instruments.item.ExtendedItem;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * How the client shows an item, where it isn't like any other
 * @see ExtendedItem
 */
public interface ItemClientExt {
    /**
     * @return The pose of the arm holding the item, or null for the usual one
     */
    default @Nullable ArmPose getArmPose(final LivingEntity entity, final InteractionHand hand, final ItemStack stack) {
        return null;
    }

    /**
     * @return What renders the item, or null for the usual renderer
     */
    default @Nullable BlockEntityWithoutLevelRenderer getCustomRenderer() {
        return null;
    }
}
