package com.stump.songcraft_instruments.fabric.client;

import com.stump.songcraft_instruments.client.ClientHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.List;

/**
 * Screens open beneath the current one, which work as they do on Forge
 */
public final class GuiLayers {
    /** How far apart the screens are drawn, for what's on one not to show through those over it */
    private static final int DEPTH = 2000;

    /** The screens beneath the current one, the lowest first */
    private static final List<Screen> LAYERS = new ArrayList<>();

    private GuiLayers() {}

    public static boolean isEmpty() {
        return LAYERS.isEmpty();
    }

    public static void push(final Screen screen) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen != null)
            LAYERS.add(minecraft.screen);

        minecraft.screen = screen;
        screen.init(minecraft, minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight());
        minecraft.getNarrator().sayNow(screen.getNarrationMessage());
    }

    public static void pop() {
        final Minecraft minecraft = Minecraft.getInstance();
        if (LAYERS.isEmpty()) {
            minecraft.setScreen(null);
            return;
        }

        removeTop(minecraft);
        if (minecraft.screen != null)
            minecraft.getNarrator().sayNow(minecraft.screen.getNarrationMessage());
    }

    /**
     * Closes every screen but the lowest, for it to be replaced
     */
    public static void clear() {
        while (!LAYERS.isEmpty())
            removeTop(Minecraft.getInstance());
    }

    private static void removeTop(final Minecraft minecraft) {
        if (minecraft.screen != null)
            minecraft.screen.removed();
        minecraft.screen = LAYERS.remove(LAYERS.size() - 1);
    }


    public static void resize(final Minecraft minecraft) {
        LAYERS.forEach((screen) ->
            screen.resize(minecraft, minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight())
        );
    }

    /**
     * Draws the screens beneath the current one, then has the current one drawn over them
     * @param drawCurrent Draws the current screen
     */
    public static void render(final Screen current, final GuiGraphics gui, final float partialTick, final Runnable drawCurrent) {
        gui.pose().pushPose();
        for (final Screen screen : List.copyOf(LAYERS)) {
            // The mouse is only over the current screen
            screen.renderWithTooltip(gui, Integer.MAX_VALUE, Integer.MAX_VALUE, partialTick);
            ClientHooks.onScreenRendered(screen, gui);
            gui.pose().translate(0, 0, DEPTH);
        }

        drawCurrent.run();
        ClientHooks.onScreenRendered(current, gui);
        gui.pose().popPose();
    }
}
