package com.stump.songcraft_instruments.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.stump.songcraft_instruments.client.animation.DrummerMotion;
import com.stump.songcraft_instruments.client.animation.GenericInstrumentSway;
import com.stump.songcraft_instruments.client.animation.MicrophoneSway;
import com.stump.songcraft_instruments.client.animation.PlayerRender;
import com.stump.songcraft_instruments.client.animation.parts.DrumsetHitListener;
import com.stump.songcraft_instruments.client.animation.parts.KeyboardKeyListener;
import com.stump.songcraft_instruments.client.animation.parts.KotoStringListener;
import com.stump.songcraft_instruments.client.animation.parts.MicrophonePulseListener;
import com.stump.songcraft_instruments.client.animation.parts.TromboneSlides;
import com.stump.songcraft_instruments.client.animation.playing.Gw2BassPlaying;
import com.stump.songcraft_instruments.client.animation.playing.SaxophonePlaying;
import com.stump.songcraft_instruments.client.animation.playing.VerdarachPlaying;
import com.stump.songcraft_instruments.client.gui.InstrumentSettingsOverlay;
import com.stump.songcraft_instruments.client.gui.instrument.LooperOverlayInjector;
import com.stump.songcraft_instruments.client.mob.AllayHandover;
import com.stump.songcraft_instruments.client.mob.FoxCarriedInstruments;
import com.stump.songcraft_instruments.client.mob.NoteDancingParrots;
import com.stump.songcraft_instruments.client.particle.NoteParticleRenderer;
import com.stump.songcraft_instruments.client.sound.NearestCopyFilter;
import com.stump.songcraft_instruments.client.sound.NoteSoundInstances;
import com.stump.songcraft_instruments.client.util.ClientUtil;
import com.stump.songcraft_instruments.event.ModEvents;
import com.stump.songcraft_instruments.client.networking.ClientPacketHandlers;
import com.stump.songcraft_instruments.item.MicrophoneEasterEggs;
import com.stump.songcraft_instruments.item.ShiftHint;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Consumer;

/**
 * What happens on the client that the mod listens to. Each mod loader calls these from its own events.
 * What happens on the server as well is in {@link com.stump.songcraft_instruments.event.CommonHooks}.
 */
public final class ClientHooks {

    private ClientHooks() {}

    /**
     * Registers the client's listeners of the mod's own events, and what else of the client the rest of the mod calls
     */
    public static void registerListeners() {
        ClientPacketHandlers.register();
        ShiftHint.setShiftDown(Screen::hasShiftDown);

        ModEvents.NOTE_SOUND_PLAYED.register(DrumsetHitListener::onNoteSoundPlayed);
        ModEvents.NOTE_SOUND_PLAYED.register(GenericInstrumentSway::onNoteSoundPlayed);
        ModEvents.NOTE_SOUND_PLAYED.register(Gw2BassPlaying::onNoteSoundPlayed);
        ModEvents.NOTE_SOUND_PLAYED.register(KeyboardKeyListener::onNoteSoundPlayed);
        ModEvents.NOTE_SOUND_PLAYED.register(KotoStringListener::onNoteSoundPlayed);
        ModEvents.NOTE_SOUND_PLAYED.register(MicrophonePulseListener::onNoteSoundPlayed);
        ModEvents.NOTE_SOUND_PLAYED.register(MicrophoneSway::onNoteSoundPlayed);
        ModEvents.NOTE_SOUND_PLAYED.register(NoteDancingParrots::onNoteSoundPlayed);
        ModEvents.NOTE_SOUND_PLAYED.register(SaxophonePlaying::onNoteSoundPlayed);
        ModEvents.NOTE_SOUND_PLAYED.register(TromboneSlides::onNoteSoundPlayed);
        ModEvents.NOTE_SOUND_PLAYED.register(VerdarachPlaying::onNoteSoundPlayed);

        ModEvents.HELD_NOTE_SOUND_PLAYED.register(GenericInstrumentSway::onHeldNoteSoundPlayed);
        ModEvents.HELD_NOTE_SOUND_PLAYED.register(KeyboardKeyListener::onHeldNoteSoundPlayed);
        ModEvents.HELD_NOTE_SOUND_PLAYED.register(KotoStringListener::onHeldNoteSoundPlayed);
        ModEvents.HELD_NOTE_SOUND_PLAYED.register(MicrophonePulseListener::onHeldNoteSoundPlayed);
        ModEvents.HELD_NOTE_SOUND_PLAYED.register(MicrophoneSway::onHeldNoteSoundPlayed);
        ModEvents.HELD_NOTE_SOUND_PLAYED.register(NoteDancingParrots::onHeldNoteSoundPlayed);
        ModEvents.HELD_NOTE_SOUND_PLAYED.register(SaxophonePlaying::onHeldNoteSoundPlayed);
        ModEvents.HELD_NOTE_SOUND_PLAYED.register(TromboneSlides::onHeldNoteSoundPlayed);
        ModEvents.HELD_NOTE_SOUND_PLAYED.register(VerdarachPlaying::onHeldNoteSoundPlayed);
        ModEvents.HELD_NOTE_SOUND_PLAYED.register(ClientEvents::onHeldNoteSound);

        ModEvents.INSTRUMENT_PLAYED.register(ClientEvents::onInstrumentPlayed);
        ModEvents.ENTITY_INTERACT.register(AllayHandover::onEntityInteract);
    }


    //#region Client

    /** At the start of every tick of the client, whether or not it's in a world */
    public static void onClientTickStart() {
        ClientEvents.onClientTick();
        NearestCopyFilter.flush();
    }

    /** At the end of every tick of the client, whether or not it's in a world */
    public static void onClientTickEnd() {
        LooperOverlayInjector.onClientTick();
        OwnInstrumentSettings.onClientTick();
        InstrumentSettingsOverlay.onClientTick();
        NoteDancingParrots.onClientTick();
        NoteSoundInstances.onClientTick();
        NoteParticleRenderer.onClientTick();
    }

    /** At the start of every frame */
    public static void onFrameStart() {
        NearestCopyFilter.flush();
    }

    /** As the client's level is left, be it for another or for the menus */
    public static void onLevelUnload() {
        DrummerMotion.onLevelUnload();
        GenericInstrumentSway.onLevelUnload();
        Gw2BassPlaying.onLevelUnload();
        MicrophoneSway.onLevelUnload();
        SaxophonePlaying.onLevelUnload();
        TromboneSlides.onLevelUnload();
        VerdarachPlaying.onLevelUnload();
        ClientEvents.onLevelUnload();
        OwnInstrumentSettings.onLevelUnload();
        MicrophoneEasterEggs.onLevelUnload();
        NearestCopyFilter.discard();
    }

    /** As the client leaves a server */
    public static void onLoggingOut() {
        LooperOverlayInjector.onLoggingOut();
    }

    public static void onGameShutdown() {
        ClientEvents.onGameShutdown();
    }

    /**
     * Once the stream of a streamed sound started playing. Called on the sound thread
     */
    public static void onStreamStarted(final SoundInstance sound) {
        ClientUtil.onStreamStarted(sound);
    }

    //#endregion


    //#region Screens

    /**
     * Once a screen has its widgets, either for it was just opened or for they were made anew
     * @param addButton Adds a button to the screen
     */
    public static void onScreenInit(final Screen screen, final Consumer<Button> addButton) {
        LooperOverlayInjector.onScreenInit(screen, addButton);
    }

    /** Once a screen was drawn, to draw over it */
    public static void onScreenRendered(final Screen screen, final GuiGraphics gui) {
        LooperOverlayInjector.onScreenRender(screen, gui);
    }

    /** As a key is pressed on any screen, before the screen handles it */
    public static void onScreenKeyPressed(final int keyCode, final int scanCode) {
        LooperOverlayInjector.onKeyboardPress(keyCode, scanCode);
    }

    /** As a screen is replaced by another or none, before it's removed */
    public static void onScreenClosing(final Screen screen) {
        LooperOverlayInjector.onScreenClose(screen);
    }

    /**
     * @param tooltip The item's tooltip, to add lines to
     */
    public static void onItemTooltip(final ItemStack stack, final List<Component> tooltip) {
        ArtCredits.onItemTooltip(stack, tooltip);
    }

    //#endregion


    //#region Rendering

    /** Before a player is rendered, once their model has its arm poses, to change those */
    public static void onPoseRenderedPlayer(final PlayerRender render) {
        ClientEvents.prePlayerRenderEvent(render);
    }

    /**
     * Right before a player is rendered, after {@link #onPoseRenderedPlayer}. Only to be called when nothing can keep
     * them from being rendered anymore: the player is moved, which {@link #onPostRenderPlayer} undoes
     */
    public static void onPreRenderPlayer(final PlayerRender render) {
        DrummerMotion.onPreRenderPlayer(render);
        GenericInstrumentSway.onPreRenderPlayer(render);
        Gw2BassPlaying.onPreRenderPlayer(render);
        MicrophoneSway.onPreRenderPlayer(render);
        SaxophonePlaying.onPreRenderPlayer(render);
        VerdarachPlaying.onPreRenderPlayer(render);
    }

    /** After a player was rendered */
    public static void onPostRenderPlayer(final PlayerRender render) {
        DrummerMotion.onPostRenderPlayer(render);
        GenericInstrumentSway.onPostRenderPlayer(render);
        Gw2BassPlaying.onPostRenderPlayer(render);
        MicrophoneSway.onPostRenderPlayer(render);
        SaxophonePlaying.onPostRenderPlayer(render);
        VerdarachPlaying.onPostRenderPlayer(render);
    }

    /** Right before any living entity is rendered, players included, when nothing can keep it from being so anymore */
    public static void onPreRenderLiving(final LivingEntity entity) {
        TromboneSlides.onPreRenderLiving(entity);
        FoxCarriedInstruments.onRenderPre(entity);
    }

    /** After any living entity was rendered */
    public static void onPostRenderLiving() {
        FoxCarriedInstruments.onRenderPost();
        TromboneSlides.onPostRenderLiving();
    }

    /** Once the block entities of the level were rendered, before its translucent blocks and particles are */
    public static void onBlockEntitiesRendered(final PoseStack poseStack, final Camera camera, final Frustum frustum,
                                               final float partialTick) {
        NoteParticleRenderer.render(poseStack, camera, frustum, partialTick);
    }

    /** Once the HUD was drawn, to draw over it */
    public static void onHudRendered(final GuiGraphics gui) {
        InstrumentSettingsOverlay.render(gui);
    }

    /**
     * @return Whether the chat isn't to be drawn on the HUD
     */
    public static boolean hidesHudChat() {
        return ClientEvents.hidesHudChat();
    }

    /**
     * @return Whether the block looked at isn't to be outlined
     */
    public static boolean hidesBlockOutline() {
        return ClientEvents.hidesBlockOutline();
    }

    //#endregion
}
