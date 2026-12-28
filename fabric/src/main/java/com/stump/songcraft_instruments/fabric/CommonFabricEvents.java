package com.stump.songcraft_instruments.fabric;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.block.KeyboardStandBlock;
import com.stump.songcraft_instruments.event.CommonHooks;
import com.stump.songcraft_instruments.fabric.platform.FabricPlatform;
import com.stump.songcraft_instruments.item.UseFirstItem;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Passes Fabric's events on to {@link CommonHooks}. What Fabric has no event for is in this project's mixins.
 */
public final class CommonFabricEvents {
    private static final ResourceLocation AFTER_OTHERS = new ResourceLocation(SCInstrumentMod.MODID, "after_others");

    private CommonFabricEvents() {}

    static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> CommonHooks.registerCommands(dispatcher));

        ServerLifecycleEvents.SERVER_STOPPED.register((server) -> CommonHooks.onServerStopped());
        ServerTickEvents.END_SERVER_TICK.register(CommonHooks::onServerTick);
        ServerTickEvents.START_WORLD_TICK.register(CommonHooks::onServerLevelTick);

        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) ->
            !CommonHooks.onChat(sender, message.signedContent())
        );

        ServerPlayerEvents.COPY_FROM.register((original, respawned, alive) ->
            FabricPlatform.withDataOfRemoved(original, () -> CommonHooks.onPlayerCloned(original, respawned))
        );

        ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, previous, current) -> CommonHooks.onEquipmentChange(entity, slot));
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> CommonHooks.onEntityJoin(entity));

        UseBlockCallback.EVENT.register(CommonFabricEvents::onUseBlock);
        // Once no other mod can keep the block from being broken anymore, as this already takes the keyboard
        PlayerBlockBreakEvents.BEFORE.addPhaseOrdering(Event.DEFAULT_PHASE, AFTER_OTHERS);
        PlayerBlockBreakEvents.BEFORE.register(AFTER_OTHERS, (level, player, pos, state, blockEntity) -> !takeKeyboard(level, player, pos, state));
    }

    private static InteractionResult onUseBlock(final Player player, final Level level, final InteractionHand hand, final BlockHitResult hit) {
        final ItemStack stack = player.getItemInHand(hand);
        return (!player.isSpectator() && (stack.getItem() instanceof UseFirstItem item))
            ? item.onItemUseFirst(stack, new UseOnContext(player, hand, hit)) : InteractionResult.PASS;
    }

    /**
     * @return Whether the player only broke the keyboard off its stand, and the stand is to be kept
     */
    private static boolean takeKeyboard(final Level level, final Player player, final BlockPos pos, final BlockState state) {
        if (!(state.getBlock() instanceof KeyboardStandBlock) || !KeyboardStandBlock.takeKeyboard(state, level, pos, player))
            return false;

        // The tool wears off all the same
        if (!player.isCreative())
            player.getMainHandItem().mineBlock(level, state, pos, player);
        return true;
    }
}
