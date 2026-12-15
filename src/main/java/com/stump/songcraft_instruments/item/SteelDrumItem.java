package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.capability.instrumentOpen.InstrumentOpenProvider;
import com.stump.songcraft_instruments.client.ModArmPose;
import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * A steel drum, carried by its rim at the player's side, and held level in front of them by its sides while it's played.
 * See {@link com.stump.songcraft_instruments.client.steeldrum.SteelDrumPlaying}.
 */
public class SteelDrumItem extends InstrumentItem {

    public SteelDrumItem(OpenInstrumentPacketSender onOpenRequest) {
        super(onOpenRequest);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {

            @Override
            public @Nullable HumanoidModel.ArmPose getArmPose(LivingEntity entityLiving, InteractionHand hand, ItemStack itemStack) {
                return (
                    (entityLiving instanceof Player player)
                    ? (InstrumentOpenProvider.isOpen(player) && InstrumentOpenProvider.isItem(player))
                        ? ModArmPose.PLAYING_STEEL_DRUM
                        : null
                    : null
                );
            }

        });
    }
}
