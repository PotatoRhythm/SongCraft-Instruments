package com.stump.songcraft_instruments.forge.client;

import com.stump.songcraft_instruments.client.item.ItemClientExt;
import com.stump.songcraft_instruments.client.item.ItemClientExts;
import com.stump.songcraft_instruments.item.ExtendedItem;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

/**
 * Has Forge show an item the way its {@link ItemClientExt} does
 */
public record ForgeItemExtensions(ItemClientExt ext) implements IClientItemExtensions {

    public static IClientItemExtensions of(final ExtendedItem item) {
        return new ForgeItemExtensions(ItemClientExts.create(item));
    }

    @Override
    public @Nullable ArmPose getArmPose(final LivingEntity entity, final InteractionHand hand, final ItemStack stack) {
        return ext.getArmPose(entity, hand, stack);
    }

    @Override
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        final BlockEntityWithoutLevelRenderer renderer = ext.getCustomRenderer();
        return (renderer == null) ? IClientItemExtensions.super.getCustomRenderer() : renderer;
    }
}
