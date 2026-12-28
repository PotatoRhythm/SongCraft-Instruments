package com.stump.songcraft_instruments.forge;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.event.CommonHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.ChunkDataEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

/**
 * Passes Forge's events on to {@link CommonHooks}
 */
@EventBusSubscriber(bus = Bus.FORGE, modid = SCInstrumentMod.MODID)
public final class CommonForgeEvents {

    private CommonForgeEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(final RegisterCommandsEvent event) {
        CommonHooks.registerCommands(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerTick(final TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END)
            CommonHooks.onServerTick(event.getServer());
    }
    @SubscribeEvent
    public static void onLevelTick(final TickEvent.LevelTickEvent event) {
        if ((event.phase == TickEvent.Phase.START) && (event.level instanceof ServerLevel level))
            CommonHooks.onServerLevelTick(level);
    }
    @SubscribeEvent
    public static void onServerStopped(final ServerStoppedEvent event) {
        CommonHooks.onServerStopped();
    }

    @SubscribeEvent
    public static void onChat(final ServerChatEvent event) {
        if (CommonHooks.onChat(event.getPlayer(), event.getRawText()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onChunkLoad(final ChunkDataEvent.Load event) {
        if ((event.getLevel() != null) && !event.getLevel().isClientSide())
            CommonHooks.onChunkLoad(event.getData());
    }


    @SubscribeEvent
    public static void onPlayerLoggedIn(final PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            CommonHooks.onPlayerJoin(player);
    }
    @SubscribeEvent
    public static void onPlayerLoggedOut(final PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            CommonHooks.onPlayerLeave(player);
    }
    @SubscribeEvent
    public static void onStartTracking(final PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player)
            CommonHooks.onStartTracking(event.getTarget(), player);
    }

    // Lowest priority, so that it's only called once no other mod can keep them from going
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerChangingDimension(final EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            CommonHooks.onPlayerChangingDimension(player);
    }

    @SubscribeEvent
    public static void onPlayerCloned(final PlayerEvent.Clone event) {
        final Player original = event.getOriginal();
        original.reviveCaps();
        CommonHooks.onPlayerCloned(original, event.getEntity());
        original.invalidateCaps();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEntityInteractFirst(final PlayerInteractEvent.EntityInteract event) {
        setResult(event, CommonHooks.onEntityInteractFirst(event.getEntity(), event.getTarget(), event.getHand()));
    }
    @SubscribeEvent
    public static void onEntityInteract(final PlayerInteractEvent.EntityInteract event) {
        setResult(event, CommonHooks.onEntityInteract(event.getEntity(), event.getTarget(), event.getHand()));
    }
    private static void setResult(final PlayerInteractEvent.EntityInteract event, final InteractionResult result) {
        if (result == null)
            return;
        event.setCancellationResult(result);
        event.setCanceled(true);
    }


    @SubscribeEvent
    public static void onLivingTick(final LivingTickEvent event) {
        CommonHooks.onLivingTick(event.getEntity());
    }
    @SubscribeEvent
    public static void onEquipmentChange(final LivingEquipmentChangeEvent event) {
        CommonHooks.onEquipmentChange(event.getEntity(), event.getSlot());
    }
    @SubscribeEvent
    public static void onEntityJoinLevel(final EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide())
            CommonHooks.onEntityJoin(event.getEntity());
    }
}
