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
 * A string instrument that's held on the body while it's played: the electric guitar, bass guitar, cello or double bass.
 * See {@link com.stump.songcraft_instruments.client.heldstrings.HeldStringPlaying}.
 */
public class HeldStringInstrumentItem extends InstrumentItem {

    public HeldStringInstrumentItem(OpenInstrumentPacketSender onOpenRequest) {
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
                        ? ModArmPose.PLAYING_HELD_STRINGS
                        : null
                    : null
                );
            }

        });
    }
}
