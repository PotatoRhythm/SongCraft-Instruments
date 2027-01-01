package com.stump.songcraft_instruments.forge.client;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.ClientHooks;
import com.stump.songcraft_instruments.client.animation.PlayerRender;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.sound.PlayStreamingSourceEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.GameShuttingDownEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

/**
 * Passes Forge's client events on to {@link ClientHooks}
 */
@EventBusSubscriber(bus = Bus.FORGE, modid = SCInstrumentMod.MODID, value = Dist.CLIENT)
public final class ClientForgeEvents {

    private ClientForgeEvents() {}

    @SubscribeEvent
    public static void onClientTick(final TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START)
            ClientHooks.onClientTickStart();
        else
            ClientHooks.onClientTickEnd();
    }
    @SubscribeEvent
    public static void onRenderTick(final TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START)
            ClientHooks.onFrameStart();
    }
    @SubscribeEvent
    public static void onLevelUnload(final LevelEvent.Unload event) {
        if (event.getLevel().isClientSide())
            ClientHooks.onLevelUnload();
    }
    @SubscribeEvent
    public static void onLoggingOut(final ClientPlayerNetworkEvent.LoggingOut event) {
        ClientHooks.onLoggingOut();
    }
    @SubscribeEvent
    public static void onGameShutdown(final GameShuttingDownEvent event) {
        ClientHooks.onGameShutdown();
    }
    @SubscribeEvent
    public static void onStreamStarted(final PlayStreamingSourceEvent event) {
        ClientHooks.onStreamStarted(event.getSound());
    }


    @SubscribeEvent
    public static void onScreenInit(final ScreenEvent.Init.Post event) {
        ClientHooks.onScreenInit(event.getScreen(), event::addListener);
    }
    @SubscribeEvent
    public static void onScreenRendered(final ScreenEvent.Render.Post event) {
        ClientHooks.onScreenRendered(event.getScreen(), event.getGuiGraphics());
    }
    @SubscribeEvent
    public static void onKeyPressed(final ScreenEvent.KeyPressed.Pre event) {
        ClientHooks.onScreenKeyPressed(event.getKeyCode(), event.getScanCode());
    }
    @SubscribeEvent
    public static void onScreenClosing(final ScreenEvent.Closing event) {
        ClientHooks.onScreenClosing(event.getScreen());
    }
    @SubscribeEvent
    public static void onItemTooltip(final ItemTooltipEvent event) {
        ClientHooks.onItemTooltip(event.getItemStack(), event.getToolTip());
    }


    @SubscribeEvent
    public static void onPoseRenderedPlayer(final RenderPlayerEvent.Pre event) {
        ClientHooks.onPoseRenderedPlayer(playerRender(event));
    }
    // Lowest priority, so that no other listener cancels the render after the player was moved
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPreRenderPlayer(final RenderPlayerEvent.Pre event) {
        ClientHooks.onPreRenderPlayer(playerRender(event));
    }
    @SubscribeEvent
    public static void onPostRenderPlayer(final RenderPlayerEvent.Post event) {
        ClientHooks.onPostRenderPlayer(playerRender(event));
    }
    private static PlayerRender playerRender(final RenderPlayerEvent event) {
        return new PlayerRender(event.getEntity(), event.getRenderer(), event.getPartialTick(), event.getPoseStack());
    }

    // Last, so a mod that skips drawing the entity has done so by then
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPreRenderLiving(final RenderLivingEvent.Pre<?, ?> event) {
        ClientHooks.onPreRenderLiving(event.getEntity());
    }
    @SubscribeEvent
    public static void onPostRenderLiving(final RenderLivingEvent.Post<?, ?> event) {
        ClientHooks.onPostRenderLiving();
    }

    @SubscribeEvent
    public static void onRenderLevelStage(final RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)
            ClientHooks.onBlockEntitiesRendered(event.getPoseStack(), event.getCamera(), event.getFrustum(), event.getPartialTick());
    }

    @SubscribeEvent
    public static void onRenderOverlay(final RenderGuiOverlayEvent.Pre event) {
        if ((event.getOverlay() == VanillaGuiOverlay.CHAT_PANEL.type()) && ClientHooks.hidesHudChat())
            event.setCanceled(true);
    }
    @SubscribeEvent
    public static void onHudRendered(final RenderGuiEvent.Post event) {
        ClientHooks.onHudRendered(event.getGuiGraphics());
    }
    @SubscribeEvent
    public static void onRenderHighlight(final RenderHighlightEvent.Block event) {
        if (ClientHooks.hidesBlockOutline())
            event.setCanceled(true);
    }
}
