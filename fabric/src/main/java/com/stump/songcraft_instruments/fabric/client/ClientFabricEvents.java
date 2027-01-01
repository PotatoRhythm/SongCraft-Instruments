package com.stump.songcraft_instruments.fabric.client;

import com.stump.songcraft_instruments.client.ClientHooks;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;

/**
 * Passes Fabric's client events on to {@link ClientHooks}. What Fabric has no event for is in this project's mixins.
 */
public final class ClientFabricEvents {

    private ClientFabricEvents() {}

    static void register() {
        ClientTickEvents.START_CLIENT_TICK.register((client) -> ClientHooks.onClientTickStart());
        ClientTickEvents.END_CLIENT_TICK.register((client) -> ClientHooks.onClientTickEnd());
        ClientLifecycleEvents.CLIENT_STOPPING.register((client) -> ClientHooks.onGameShutdown());

        // Fabric has every screen's events made anew each time before this one
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) ->
            ScreenKeyboardEvents.beforeKeyPress(screen).register((current, key, scanCode, modifiers) ->
                ClientHooks.onScreenKeyPressed(key, scanCode)
            )
        );
        ItemTooltipCallback.EVENT.register((stack, context, tooltip) -> ClientHooks.onItemTooltip(stack, tooltip));

        HudRenderCallback.EVENT.register((gui, partialTick) -> ClientHooks.onHudRendered(gui));

        // Also called when no block is looked at, right after the block entities were rendered
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, hit) -> {
            ClientHooks.onBlockEntitiesRendered(context.matrixStack(), context.camera(), context.frustum(), context.tickDelta());
            return true;
        });
        WorldRenderEvents.BLOCK_OUTLINE.register((context, outline) -> !ClientHooks.hidesBlockOutline());
    }
}
