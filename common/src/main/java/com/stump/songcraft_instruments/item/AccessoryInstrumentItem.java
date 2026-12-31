package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.event.HeldNoteSoundPlayedEvent;
import com.stump.songcraft_instruments.event.InstrumentPlayedEvent;
import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldSoundPhase;
import com.stump.songcraft_instruments.networking.packet.instrument.util.InstrumentPacketUtil;
import com.stump.songcraft_instruments.util.CommonUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * An instrument that requires the usage of a {@link InstrumentAccessoryItem}
 */
public class AccessoryInstrumentItem extends InstrumentItem {
    private final InstrumentAccessoryItem accessory;

    public AccessoryInstrumentItem(OpenInstrumentPacketSender onOpenRequest, InstrumentAccessoryItem accessory) {
        super(onOpenRequest);
        this.accessory = accessory;
    }

    public InstrumentAccessoryItem getAccessoryItem() {
        return accessory;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level pLevel, Player pPlayer, InteractionHand pUsedHand) {
        final ItemStack handItem = pPlayer.getItemInHand(pUsedHand);

        if (!pPlayer.getItemInHand(CommonUtil.getOffhand(pUsedHand)).is(getAccessoryItem())) {
            if (!pLevel.isClientSide) {
                pPlayer.displayClientMessage(
                    Component.translatable(
                        "item.songcraft_instruments.instrument.accessory.not_present",
                        getAccessoryItem().getName(new ItemStack(getAccessoryItem()))
                    ),
                    true
                );
            }

            return InteractionResultHolder.fail(handItem);
        }

        return super.use(pLevel, pPlayer, pUsedHand);
    }

    public void onAccessoryUsed(final InstrumentPlayedEvent<?> event, final ItemStack accessory) {
        if (!accessory.isDamageableItem())
            return;
        // Shouldn't be the case, but always best to check:
        if (event.level().isClientSide)
            return;

        //TODO entities in general (fix following)
        if (!event.isByPlayer())
            return;
        final Player player = (Player) event.entityInfo().get().entity;

        accessory.hurtAndBreak(
            hurtAccessoryBy(event, accessory),
            player,
            (_player) -> {
                _player.broadcastBreakEvent(_player.getUsedItemHand());
                InstrumentPacketUtil.setInstrumentClosed((ServerPlayer) _player);
            }
        );
    }

    public int hurtAccessoryBy(final InstrumentPlayedEvent<?> event, final ItemStack accessory) {
        return 1;
    }


    // Call AccessoryInstrumentItem#onAccessoryUsed
    public static void onInstrumentPlayedEvent(final InstrumentPlayedEvent<?> event) {
        if (event.level().isClientSide)
            return;
        // Letting go of a held note is not another use
        if (event instanceof HeldNoteSoundPlayedEvent heldEvent && heldEvent.phase == HeldSoundPhase.RELEASE)
            return;

        //TODO make for entities in general.
        // Use getSlot.
        if (!event.isByPlayer())
            return;

        final InstrumentPlayedEvent<?>.EntityInfo entityInfo = event.entityInfo().get();
        final Player player = (Player) entityInfo.entity;

        if (!entityInfo.isItemInstrument())
            return;

        final Item instruemntItem = player.getItemInHand(entityInfo.hand.get()).getItem();
        if (!(instruemntItem instanceof AccessoryInstrumentItem aiItem))
            return;

        final ItemStack offhandStack = player.getItemInHand(CommonUtil.getOffhand(entityInfo.hand.get()));
        if (!(offhandStack.getItem() instanceof InstrumentAccessoryItem))
            return;

        if (offhandStack.is(aiItem.getAccessoryItem())) {
            aiItem.onAccessoryUsed(event, offhandStack);
        }
    }
}
