package com.stump.songcraft_instruments.client.gui.options.partial;

import net.minecraft.client.gui.GuiGraphics;

/**
 * The bordered panel that pop-ups are drawn on
 */
public abstract class PopupPanel {
    private static final int OUTER_BORDER = 0xFFB0AFB0, BORDER = 0xFF9A999A;
    private static final int INNER_BORDER = 0xFF262626, BACKGROUND = 0xFF2D2D2D;

    /**
     * Draws the panel, with its borders around the given area
     */
    public static void render(final GuiGraphics gui, final int x, final int y, final int width, final int height) {
        render(gui, x, y, width, height, INNER_BORDER, BACKGROUND);
    }
    public static void render(final GuiGraphics gui, final int x, final int y, final int width, final int height,
                              final int innerBorder, final int background) {
        fillAround(gui, x, y, width, height, 4, OUTER_BORDER);
        fillAround(gui, x, y, width, height, 3, BORDER);
        fillAround(gui, x, y, width, height, 1, innerBorder);
        fillAround(gui, x, y, width, height, 0, background);
    }

    private static void fillAround(final GuiGraphics gui, final int x, final int y, final int width, final int height,
                                   final int margin, final int color) {
        gui.fill(x - margin, y - margin, x + width + margin, y + height + margin, color);
    }
}
