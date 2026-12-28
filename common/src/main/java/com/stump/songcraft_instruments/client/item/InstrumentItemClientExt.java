package com.stump.songcraft_instruments.client.item;

import com.stump.songcraft_instruments.capability.InstrumentOpenProvider;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Has players hold an instrument in a pose of its own while they play it
 */
class InstrumentItemClientExt implements ItemClientExt {
    private final Supplier<ArmPose> pose;
    private final Supplier<BlockEntityWithoutLevelRenderer> rendererMaker;
    private @Nullable BlockEntityWithoutLevelRenderer renderer;

    /**
     * @param pose The pose it's played in, null for the usual one
     * @param rendererMaker Makes what renders it, null for the usual renderer
     */
    InstrumentItemClientExt(final Supplier<ArmPose> pose, final Supplier<BlockEntityWithoutLevelRenderer> rendererMaker) {
        this.pose = pose;
        this.rendererMaker = rendererMaker;
    }

    @Override
    public @Nullable ArmPose getArmPose(final LivingEntity entity, final InteractionHand hand, final ItemStack stack) {
        final boolean isPlaying = (entity instanceof Player player)
            && InstrumentOpenProvider.isOpen(player) && InstrumentOpenProvider.isItem(player);
        return isPlaying ? pose.get() : null;
    }

    @Override
    public @Nullable BlockEntityWithoutLevelRenderer getCustomRenderer() {
        if (renderer == null)
            renderer = rendererMaker.get();
        return renderer;
    }
}
