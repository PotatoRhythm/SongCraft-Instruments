package com.stump.songcraft_instruments.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.block.KeyboardStandBlock;
import com.stump.songcraft_instruments.block.partial.AbstractInstrumentBlock;
import com.stump.songcraft_instruments.capability.InstrumentOpenProvider;
import com.stump.songcraft_instruments.capability.InstrumentSettings;
import com.stump.songcraft_instruments.capability.RecordingCapabilityProvider;
import com.stump.songcraft_instruments.client.gui.instrument.InstrumentScreenRegistry;
import com.stump.songcraft_instruments.client.gui.options.GridInstrumentOptionsScreen;
import com.stump.songcraft_instruments.item.ModItems;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Shows how another player has set up the instrument they are playing, on a panel beside the crosshair,
 * while we look at them crouching with an instrument in hand
 */
public final class InstrumentSettingsOverlay {
    private static final Minecraft MINECRAFT = Minecraft.getInstance();

    /** How far away the other player may be, in blocks */
    private static final double RANGE = 16;

    private static final int
        // Leaves the player looked at uncovered
        CROSSHAIR_GAP = 30, SCREEN_MARGIN = 4,
        // The top one is clear of the allay's hands
        PADDING = 6, TOP_PADDING = 6, BOTTOM_PADDING = 4,
        MIN_WIDTH = 104, LINE_HEIGHT = 11,
        ICON_SIZE = 16, ICON_GAP = 5,
        HEADER_HEIGHT = 19, SEPARATOR_GAP = 4, ROW_HEIGHT = 12,
        SPEAKER_ICON_SIZE = 9, BAR_HEIGHT = 4, BAR_GAP = 4, LABEL_GAP = 8
    ;
    // The colors of the allay in the mod's icon
    private static final int
        BACKGROUND_TOP_COLOR = 0xEB06224F, BACKGROUND_BOTTOM_COLOR = 0xEB04102B,
        // Not the same as the allay, which would blend into it otherwise
        BORDER_TOP_COLOR = 0xFF4A9FEA, BORDER_BOTTOM_COLOR = 0xFF00406E,
        SEPARATOR_COLOR = 0x6000B4F2,
        TITLE_COLOR = 0xFFFFFFFF, LABEL_COLOR = 0xFF86A9C8, SOUND_COLOR = 0xFF72F6F8, TRANSPOSED_COLOR = 0xFFEEC226,
        BAR_BACK_COLOR = 0xFF0B3A66, BAR_TOP_COLOR = 0xFF72F6F8, BAR_BOTTOM_COLOR = 0xFF00B4F2
    ;

    /** The allay holding on to the panel's top edge, then the four notes of the mod's icon */
    private static final ResourceLocation ALLAY_SPRITES =
        new ResourceLocation(SCInstrumentMod.MODID, "textures/gui/sprites/allay_panel.png");
    private static final int
        SPRITES_WIDTH = 64, SPRITES_HEIGHT = 32,
        ALLAY_WIDTH = 34, ALLAY_HEIGHT = 14,
        // The rest are its hands, in front of the panel
        ALLAY_RISE = 11,
        NOTES_U = 36, NOTE_SPACING_U = 7, NOTE_WIDTH = 7, NOTE_HEIGHT = 8
    ;
    /** Where each note floats, from the middle of the allay and the panel's top edge, in pixels of the art */
    private static final int[][] NOTE_POSITIONS = {{-34, -11}, {-23, -17}, {17, -17}, {28, -11}};
    private static final float ALLAY_SCALE = 4 / 3f, NOTE_FLOAT_MS = 2400, NOTE_FLOAT_HEIGHT = 1.5f;

    private static final float FADE_MS = 120, VOLUME_MS = 80;

    private static final String KEY_PREFIX = "button." + SCInstrumentMod.MODID + ".";
    private static final Component TRANSPOSE_LABEL = Component.translatable(KEY_PREFIX + "transpose");
    private static final ResourceLocation SPEAKER_ICON =
        new ResourceLocation(SCInstrumentMod.MODID, "textures/gui/sprites/speaker.png");

    /**
     * @param sound The name of the instrument's sound, or null if it has none
     * @param transpose Null if the instrument can't be transposed
     */
    private record Panel(int playerId, ItemStack icon, Component name, @Nullable Component sound, int volume, @Nullable Integer transpose) {}

    /** What is shown, kept while it fades out */
    private static @Nullable Panel panel;
    private static boolean visible = false;
    private static float opacity = 0, shownVolume = 0;
    private static long lastFrame = 0;

    private InstrumentSettingsOverlay() {}


    //#region What to show

    public static void onClientTick() {
        final Panel current = getPanelLookedAt();
        visible = (current != null);
        if (current == null) {
            if ((opacity <= 0) || (MINECRAFT.level == null))
                panel = null;
            return;
        }

        // Only slides between volumes of the same player
        if ((panel == null) || (panel.playerId() != current.playerId()))
            shownVolume = current.volume();
        panel = current;
    }

    private static @Nullable Panel getPanelLookedAt() {
        final Player player = MINECRAFT.player;
        if ((player == null) || (MINECRAFT.level == null) || (MINECRAFT.screen != null)
                || !player.isCrouching() || !isHoldingInstrument(player))
            return null;

        final Player target = getPlayerLookedAt(player);
        if ((target == null) || !InstrumentOpenProvider.isOpen(target))
            return null;

        final InstrumentSettings settings = RecordingCapabilityProvider.getInstrumentSettings(target);
        final ItemStack instrument = getPlayedInstrument(target);
        // They might have just opened another instrument, with its settings still on their way
        if ((settings == null) || !BuiltInRegistries.ITEM.getKey(instrument.getItem()).equals(settings.instrumentId()))
            return null;

        // Sent by the other player's client, so only show it if it does name something of the mod
        final boolean hasSound = settings.soundKey().startsWith(KEY_PREFIX) && I18n.exists(settings.soundKey());
        return new Panel(target.getId(), instrument, instrument.getItem().getDescription(),
            hasSound ? Component.translatable(settings.soundKey()) : null, settings.volume(), settings.transpose());
    }

    private static boolean isHoldingInstrument(final Player player) {
        for (final InteractionHand hand : InteractionHand.values())
            if (InstrumentScreenRegistry.isRegistered(BuiltInRegistries.ITEM.getKey(player.getItemInHand(hand).getItem())))
                return true;
        return false;
    }

    /**
     * @return The instrument the player has open, be it held or placed. Empty if it's not there (anymore)
     */
    private static ItemStack getPlayedInstrument(final Player player) {
        if (InstrumentOpenProvider.isItem(player)) {
            final InteractionHand hand = InstrumentOpenProvider.getHand(player);
            return (hand == null) ? ItemStack.EMPTY : player.getItemInHand(hand);
        }

        final BlockPos pos = InstrumentOpenProvider.getBlockPos(player);
        if (pos == null)
            return ItemStack.EMPTY;

        final Block block = player.level().getBlockState(pos).getBlock();
        // It's the keyboard on the stand that is played
        return new ItemStack((block instanceof KeyboardStandBlock) ? ModItems.KEYBOARD.get() : block.asItem());
    }

    /**
     * @return The closest player in the way of our crosshair, unless behind a block that can't be seen through.
     * The game's own such result only reaches as far as the player can.
     */
    private static @Nullable Player getPlayerLookedAt(final Player player) {
        final Vec3 eyes = player.getEyePosition(), reach = player.getViewVector(1).scale(RANGE);
        final Vec3 end = player.level().clip(new SightContext(eyes, eyes.add(reach), player)).getLocation();

        final EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eyes, end,
            player.getBoundingBox().expandTowards(reach).inflate(1),
            (entity) -> (entity instanceof Player) && !entity.isSpectator() && !entity.isInvisibleTo(player),
            eyes.distanceToSqr(end)
        );
        return (hit == null) ? null : (Player) hit.getEntity();
    }

    /** Sees past placed instruments, as whoever plays one is right behind it */
    private static final class SightContext extends ClipContext {
        SightContext(final Vec3 from, final Vec3 to, final Player player) {
            super(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player);
        }

        @Override
        public VoxelShape getBlockShape(final BlockState state, final BlockGetter level, final BlockPos pos) {
            return (state.getBlock() instanceof AbstractInstrumentBlock) ? Shapes.empty() : super.getBlockShape(state, level, pos);
        }
    }

    //#endregion


    //#region Rendering

    /** Called every frame, once the HUD was drawn */
    public static void render(final GuiGraphics gui) {
        final long now = Util.getMillis(), elapsed = now - lastFrame;
        lastFrame = now;

        final Panel panel = InstrumentSettingsOverlay.panel;
        if ((panel == null) || MINECRAFT.options.hideGui || (MINECRAFT.screen != null)) {
            opacity = 0;
            return;
        }

        opacity = Mth.clamp(opacity + (visible ? elapsed : -elapsed) / FADE_MS, 0, 1);
        if (opacity <= 0)
            return;
        shownVolume = Mth.lerp(Math.min(1, elapsed / VOLUME_MS), shownVolume, panel.volume());

        RenderSystem.enableBlend();
        gui.setColor(1, 1, 1, opacity);
        renderPanel(gui, panel);
        gui.setColor(1, 1, 1, 1);
    }

    private static void renderPanel(final GuiGraphics gui, final Panel panel) {
        final Font font = MINECRAFT.font;
        final String transpose = (panel.transpose() == null) ? null : GridInstrumentOptionsScreen.getTransposeDisplay(panel.transpose());

        int innerWidth = Math.max(MIN_WIDTH, ICON_SIZE + ICON_GAP + font.width(panel.name()));
        if (panel.sound() != null)
            innerWidth = Math.max(innerWidth, ICON_SIZE + ICON_GAP + font.width(panel.sound()));
        if (transpose != null)
            innerWidth = Math.max(innerWidth, font.width(TRANSPOSE_LABEL) + LABEL_GAP + font.width(transpose));

        final int width = innerWidth + PADDING * 2,
            // The rows' text is 4 pixels shorter than the rows
            height = TOP_PADDING + BOTTOM_PADDING + HEADER_HEIGHT + SEPARATOR_GAP * 2 + 1 + ROW_HEIGHT * ((transpose == null) ? 1 : 2) - 4;
        final int left = Math.min(gui.guiWidth() / 2 + CROSSHAIR_GAP, gui.guiWidth() - width - SCREEN_MARGIN),
            top = (gui.guiHeight() - height) / 2;

        renderBackground(gui, left, top, width, height);
        renderAllay(gui, left + width / 2, top);

        final int x = left + PADDING, right = x + innerWidth;
        int y = top + TOP_PADDING;

        gui.renderItem(panel.icon(), x, y + 1);
        final int textX = x + ICON_SIZE + ICON_GAP;
        if (panel.sound() == null) {
            gui.drawString(font, panel.name(), textX, y + LINE_HEIGHT / 2, TITLE_COLOR);
        } else {
            gui.drawString(font, panel.name(), textX, y, TITLE_COLOR);
            gui.drawString(font, panel.sound(), textX, y + LINE_HEIGHT, SOUND_COLOR);
        }

        y += HEADER_HEIGHT + SEPARATOR_GAP;
        gui.fill(x, y, right, y + 1, SEPARATOR_COLOR);
        y += 1 + SEPARATOR_GAP;

        renderVolume(gui, font, x, right, y, panel.volume());

        if (transpose != null) {
            y += ROW_HEIGHT;
            gui.drawString(font, TRANSPOSE_LABEL, x, y, LABEL_COLOR);
            gui.drawString(font, transpose, right - font.width(transpose), y, (panel.transpose() == 0) ? LABEL_COLOR : TRANSPOSED_COLOR);
        }
    }

    /** A deep blue panel with a thin border, its corners cut off */
    private static void renderBackground(final GuiGraphics gui, final int x, final int y, final int width, final int height) {
        final int right = x + width, bottom = y + height;

        gui.fillGradient(x + 1, y + 1, right - 1, bottom - 1, BACKGROUND_TOP_COLOR, BACKGROUND_BOTTOM_COLOR);
        gui.fill(x + 1, y, right - 1, y + 1, BORDER_TOP_COLOR);
        gui.fill(x + 1, bottom - 1, right - 1, bottom, BORDER_BOTTOM_COLOR);
        gui.fillGradient(x, y + 1, x + 1, bottom - 1, BORDER_TOP_COLOR, BORDER_BOTTOM_COLOR);
        gui.fillGradient(right - 1, y + 1, right, bottom - 1, BORDER_TOP_COLOR, BORDER_BOTTOM_COLOR);
    }

    /** An allay peeking over the panel's top edge, with notes floating around it */
    private static void renderAllay(final GuiGraphics gui, final int centerX, final int top) {
        // Filling leaves blending off
        RenderSystem.enableBlend();

        // Whole screen pixels for each pixel of the art, or they come out uneven
        final double guiScale = MINECRAFT.getWindow().getGuiScale();
        final float scale = (float) (Math.round(ALLAY_SCALE * guiScale) / guiScale);

        gui.pose().pushPose();
        gui.pose().translate(centerX, top, 0);
        gui.pose().scale(scale, scale, 1);
        gui.blit(ALLAY_SPRITES, -ALLAY_WIDTH / 2, -ALLAY_RISE, 0, 0, ALLAY_WIDTH, ALLAY_HEIGHT, SPRITES_WIDTH, SPRITES_HEIGHT);

        final float time = (Util.getMillis() % (long) NOTE_FLOAT_MS) / NOTE_FLOAT_MS;
        for (int i = 0; i < NOTE_POSITIONS.length; i++) {
            // Each a quarter behind the last
            final float rise = Mth.sin((time + i / 4f) * Mth.TWO_PI) * NOTE_FLOAT_HEIGHT;

            gui.pose().pushPose();
            gui.pose().translate(0, rise, 0);
            gui.blit(ALLAY_SPRITES, NOTE_POSITIONS[i][0], NOTE_POSITIONS[i][1],
                NOTES_U + i * NOTE_SPACING_U, 0, NOTE_WIDTH, NOTE_HEIGHT, SPRITES_WIDTH, SPRITES_HEIGHT);
            gui.pose().popPose();
        }
        gui.pose().popPose();
    }

    /** A speaker icon, a bar filled up to the volume, and the volume in percent */
    private static void renderVolume(final GuiGraphics gui, final Font font, final int x, final int right, final int y, final int volume) {
        RenderSystem.enableBlend();
        gui.blit(SPEAKER_ICON, x, y - 1, 0, 0, SPEAKER_ICON_SIZE, SPEAKER_ICON_SIZE, SPEAKER_ICON_SIZE, SPEAKER_ICON_SIZE);

        final String text = volume + "%";
        gui.drawString(font, text, right - font.width(text), y, TITLE_COLOR);

        final int barX = x + SPEAKER_ICON_SIZE + BAR_GAP, barY = y + 2,
            // The same length whatever the volume
            barRight = right - font.width("100%") - BAR_GAP,
            filled = Math.round((barRight - barX) * shownVolume / 100);
        gui.fill(barX, barY, barRight, barY + BAR_HEIGHT, BAR_BACK_COLOR);
        if (filled > 0)
            gui.fillGradient(barX, barY, barX + filled, barY + BAR_HEIGHT, BAR_TOP_COLOR, BAR_BOTTOM_COLOR);
    }

    //#endregion
}
