package com.stump.songcraft_instruments.client.util;

import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.systems.RenderSystem;
import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.keyMaps.InstrumentKeyMappings;
import com.stump.songcraft_instruments.mixins.required.MusicManagerAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.sound.PlayStreamingSourceEvent;
import net.minecraftforge.common.util.Lazy;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

import java.awt.*;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = SCInstrumentMod.MODID, bus = Bus.FORGE, value = Dist.CLIENT)
public class ClientUtil {
    public static final int GRID_HORZ_PADDING = 4, GRID_VERT_PADDING = 2;
    /**
     * The range from which players will stop hearing Minecraft's background music on playing
     */
    public static final double STOP_SOUND_DISTANCE = 32;


    /**
     * Stops Minecraft's music if the client desires it,
     * {@code playDistSqr} < {@link ClientUtil#STOP_SOUND_DISTANCE}^2 and the music is {@link #isStoppableMusic stoppable}
     * @param playDistSqr The distance of the played sound from the player
     * @return Whether the music stopped
     */
    public static boolean stopMusicIfClose(final double playDistSqr) {
        if (ModClientConfigs.STOP_MUSIC_ON_PLAY.get() && (playDistSqr < Mth.square(STOP_SOUND_DISTANCE))
                && isStoppableMusic()) {
            Minecraft.getInstance().getMusicManager().stopPlaying();
            return true;
        }

        return false;
    }

    /**
     * Stopping music only makes sense when it stays stopped. Music that would come right back is left alone,
     * as stopping it restarts it from the beginning, and a copy stopped while its stream is still opening
     * plays on untracked, stacking on top of the restarted one.
     * @return Whether music is playing, the music Minecraft picked for where the player is waits before playing
     * again, and the music playing is either that music or vanilla background music it leaves to finish
     * (a song started in another biome keeps playing after the player walks into one with its own music).
     * <p>Not the case for music another mod forces in (such as Bosses'Rise's boss music, which restarts on the next
     * tick), nor for music with no delay (such as the Ender Dragon fight's).</p>
     */
    private static boolean isStoppableMusic() {
        final Minecraft minecraft = Minecraft.getInstance();
        final SoundInstance current = ((MusicManagerAccessor) minecraft.getMusicManager()).getCurrentMusic();
        // Music whose stream is still opening would only start once it's open, stopped or not,
        // and Minecraft would have let go of it by then, so it couldn't be stopped again
        if ((current == null) || (current != startedMusic))
            return false;

        final Music situational = minecraft.getSituationalMusic();
        if (situational.getMaxDelay() <= 0)
            return false;

        final ResourceLocation playing = current.getLocation();
        return playing.equals(situational.getEvent().value().getLocation())
            || (!situational.replaceCurrentMusic() && isVanillaMusic(playing));
    }
    /**
     * The music whose stream last started playing. Music streams open in the background, and a stop only reaches
     * music already playing. Set on the sound thread
     */
    private static volatile SoundInstance startedMusic;

    @SubscribeEvent
    public static void onStreamStarted(final PlayStreamingSourceEvent event) {
        if (event.getSound().getSource() == SoundSource.MUSIC)
            startedMusic = event.getSound();
    }

    private static boolean isVanillaMusic(final ResourceLocation sound) {
        return sound.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) && sound.getPath().startsWith("music.");
    }
    /**
     * Stops Minecraft's music if the client desires it and
     * the player's distance is lesser than the provided position.
     * @param pos The position to check the distance from
     * @return Whether the music stopped
     */
    public static boolean stopMusicIfClose(final BlockPos pos) {
        return stopMusicIfClose(pos.getCenter().distanceToSqr(Minecraft.getInstance().player.position()));
    }


    public static final Lazy<Boolean> ON_QWERTY = Lazy.of(() -> {
        final String qwerty = "QWERTY";
        final Key[] keyRow = InstrumentKeyMappings.GENSHIN_INSTRUMENT_MAPPINGS[0];

        // Assuming there will be more than 6 entries here
        for (int i = 0; i < qwerty.length(); i++) {
            if (!charEquals(qwerty.charAt(i), keyRow[i].getDisplayName().getString(1).charAt(0)))
                return false;
        }

        return true;
    });
    private static boolean charEquals(final char char1, final char char2) {
        return Character.toLowerCase(char1) == Character.toLowerCase(char2);
    }

    
    /**
     * @return The point in the center of the described widget
     */
    public static Point getInitCenter(int initX, int initY, int initSize, int currSize) {
        return new Point(
            (initSize - currSize) / 2 + initX,
            (initSize - currSize) / 2 + initY
        );
    }

    public static void setShaderColor(final Color color, final float alpha) {
        RenderSystem.setShaderColor(
            color.getRed() / 255f,
            color.getGreen() / 255f,
            color.getBlue() / 255f,
            alpha
        );
    }
    public static void setShaderColor(final Color color) {
        setShaderColor(color, 1);
    }
    public static void resetShaderColor() {
        setShaderColor(Color.WHITE);
    }


    public static GridLayout createSettingsGrid() {
        final GridLayout grid = new GridLayout();
        grid.defaultCellSetting()
            .padding(GRID_HORZ_PADDING, GRID_VERT_PADDING)
            .alignVertically(.5f)
            .alignHorizontallyCenter();

        return grid;
    }

    public static void alignGrid(Layout layout, int screenWidth, int screenHeight) {
        layout.arrangeElements();
        FrameLayout.alignInRectangle(layout, 0, 0, screenWidth, screenHeight, 0.5f, 0);
        layout.setY(30);
        layout.arrangeElements();
    }

    public static int lowerButtonsY(int desiredY, int desiredHeight, int screenHeight) {
        return Math.min(desiredY + desiredHeight + 50, screenHeight - 20 - 15);
    }
}
