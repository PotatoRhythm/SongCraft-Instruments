package com.stump.songcraft_instruments.client.gui.instrument.partial.note;

import com.stump.songcraft_instruments.client.compat.watut.WatutCompat;
import com.stump.songcraft_instruments.client.sound.NoteSoundPlayer;
import com.mojang.logging.LogUtils;
import com.stump.songcraft_instruments.capability.InstrumentOpenProvider;
import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentScreen;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.label.NoteLabelSupplier;
import com.stump.songcraft_instruments.client.gui.instrument.partial.note.render.NoteButtonRenderer;
import com.stump.songcraft_instruments.client.particle.ColorSetManager;
import com.stump.songcraft_instruments.client.sound.NoteSoundInstances;
import com.stump.songcraft_instruments.client.util.ClientUtil;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.networking.buttonidentifier.NoteButtonIdentifier;
import com.stump.songcraft_instruments.networking.packet.instrument.NoteSoundMetadata;
import com.stump.songcraft_instruments.networking.packet.instrument.c2s.C2SNoteReleasePacket;
import com.stump.songcraft_instruments.networking.packet.instrument.c2s.C2SNoteSoundPacket;
import com.stump.songcraft_instruments.sound.NoteSound;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import com.stump.songcraft_instruments.util.CommonUtil;
import com.stump.songcraft_instruments.util.LabelUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.awt.*;
import java.util.Optional;

/**
 * The abstract implementation of an instrument's note button.
 */
public abstract class NoteButton extends AbstractButton {
    private static final Logger LOGGER = LogUtils.getLogger();

    protected final Minecraft minecraft = Minecraft.getInstance();

    /**
     * Returns the UI identifier of this button.
     */
    @Nullable
    public NoteButtonIdentifier getIdentifier() {
        return null;
    }


    public final InstrumentScreen instrumentScreen;
    
    private NoteSound sound;
    private NoteLabelSupplier labelSupplier;

    protected NoteButtonRenderer noteRenderer;
    protected abstract NoteButtonRenderer initNoteRenderer();


    public NoteButton(NoteSound sound, NoteLabelSupplier labelSupplier, InstrumentScreen instrumentScreen,
            int pitch) {

        super(0, 0, 42, 42, Component.empty());

        width = height = instrumentScreen.getNoteSize();

        this.sound = sound;
        this.labelSupplier = labelSupplier;
        this.instrumentScreen = instrumentScreen;
        this.pitch = pitch;
    }
    public NoteButton(NoteSound sound, NoteLabelSupplier labelSupplier, InstrumentScreen instrumentScreen) {
        this(sound, labelSupplier, instrumentScreen, instrumentScreen.getPitch());
    }

    public NoteButtonRenderer getRenderer() {
        return noteRenderer;
    }

    public void setLabelSupplier(final NoteLabelSupplier labelSupplier) {
        this.labelSupplier = labelSupplier;
        updateNoteLabel();
    }
    public NoteLabelSupplier getLabelSupplier() {
        return labelSupplier;
    }
    public void updateNoteLabel() {
        setMessage(getLabelSupplier().get(this));
    }


    public NoteSound getSound() {
        return sound;
    }
    public void setSound(NoteSound sound) {
        this.sound = sound;
    }


    /**
     * @return The position of the sounds
     * to be produced from this note button.
     */
    public BlockPos getSoundSourcePos() {
        return InstrumentOpenProvider.getSoundSourcePos(Minecraft.getInstance().player);
    }


    private int initX, initY;
    private int initWidth, initHeight;
    /**
     * Initializes the button's initial position.
     * This is done for the animations to work properly - for them to stick to the same position.
     */
    public void initPos() {
        initX = getX();
        initY = getY();
        initWidth = getWidth();
        initHeight = getHeight();
    }

    public int getInitX() {
        return initX;
    }
    public int getInitY() {
        return initY;
    }
    public int getInitWidth() {
        return initWidth;
    }
    public int getInitHeight() {
        return initHeight;
    }

    public Point getCenter() {
        return ClientUtil.getInitCenter(initX, initY, instrumentScreen.getNoteSize(), width);
    }
    public void moveToCenter() {
        final Point center = getCenter();
        setPosition(center.x, center.y);
    }

    private int pitch;
    public int getPitch() {
        return pitch;
    }
    public void setPitch(final int pitch) {
        this.pitch = NoteSound.clampPitch(pitch);
        updateNoteLabel();
    }

    /**
     * @return The sound index of this note
     */
    public int soundIndex() {
        return getSound().gridIndex();
    }
    
    // Note labeling
    public NoteNotation getNotation() {
        return ModClientConfigs.ACCURATE_NOTES.get()
            ? NoteNotation.getNotation(getNoteName())
            : NoteNotation.NONE;
    }

    public String getNoteName() {
        if (instrumentScreen.noteLayout() == null)
            return "";

        return LabelUtil.getNoteName(instrumentScreen.getPitch(), instrumentScreen.noteLayout(), getNoteOffset());
    }
    /**
     * @return The note this button plays, named for the key it is transposed to, following both the instrument's pitch
     * (as transposed with the transposition keys) and the {@link ModClientConfigs#TRANSPOSE transpose} setting
     */
    public String getTransposedNoteName() {
        if (instrumentScreen.noteLayout() == null)
            return "";

        final String[] layout = instrumentScreen.noteLayout();
        final String baseNote = layout[CommonUtil.wrapAround(getNoteOffset(), layout.length)];
        return LabelUtil.transposeNote(baseNote, instrumentScreen.getPitch() + ModClientConfigs.TRANSPOSE.get());
    }
    /**
     * Defines the offset of this note relative to the this screen's {@link InstrumentScreen#noteLayout() note layout}
     */
    public abstract int getNoteOffset();

    /**
     * @return The vertical offset, in pixels, to draw this note's symbol at.
     * Negative values move the symbol up, away from the label.
     */
    public int getSymbolOffsetY() {
        return 0;
    }

    /**
     * @return Whether this note is drawn with Guild Wars 2 buttons,
     * which have their note letters built in instead of a separate symbol
     */
    public boolean usesGw2Buttons() {
        return instrumentScreen.isGuildWarsInstrument();
    }

    /**
     * @return Whether this note's button and symbol are rendered pixel-for-pixel
     * on the button's texture grid (as with Jianpu symbols) instead of being stretched
     */
    public boolean usesPixelGridSymbol() {
        return false;
    }
    /**
     * @return Whether this note's {@link #usesPixelGridSymbol() pixel grid symbol} is a Jianpu number,
     * which is centered along with its octave dot
     */
    public boolean usesJianpuSymbol() {
        return false;
    }
    /**
     * @return The vertical offset of the symbol when {@link #usesPixelGridSymbol() drawn on the pixel grid},
     * in button texture pixels. Positive values move the symbol down.
     */
    public int getPixelGridSymbolOffsetY() {
        return 0;
    }
    /**
     * @return Where to draw the symbol's octave dot:
     * 1 above it, -1 below it, or 0 for no dot
     */
    public int getOctaveDot() {
        return 0;
    }


    public void init() {
        noteRenderer = initNoteRenderer();
        initPos();
        setLabelSupplier(labelSupplier);
    }

    public boolean isPlaying() {
        return noteRenderer.noteAnimation.isPlaying();
    }


    @Override
    public void renderWidget(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        noteRenderer.render(gui, mouseX, mouseY, partialTick, instrumentScreen.getThemeLoader());
    }


    /**
     * @return Whether a MIDI key is holding this button down
     */
    public boolean isHeldDown() {
        return (instrumentScreen.midiReceiver != null) && instrumentScreen.midiReceiver.isHoldingDown(this);
    }

    private boolean locked = false;
    public void release() {
        unlockInput();
    }

    public boolean isLocked() {
        // This comment exists for a merge to register
        return locked;
    }

    protected void lockInput() {
        locked = true;
    }
    public void unlockInput() {
        locked = false;
    }


    /**
     * Plays this note button.
     * @return Whether the operation succeed
     * @implNote Overriders should call {@link NoteButton#lockInput}
     * before a true signal.
     */
    public boolean play(final NoteSound sound, final int pitch) {
        if (locked)
            return false;

        if (instrumentScreen.getSoundOption() != null
                && instrumentScreen.getSoundOption().isSingleNote()) {
            instrumentScreen.dampenNotes();
        }

        final boolean serverAudioEnabled = ModClientConfigs.SERVER_AUDIO.get();

        if (!serverAudioEnabled) {
            playLocalSound(sound, pitch);
        }

        sendNotePlayPacket(sound, pitch);
        playNoteAnimation(false);
        WatutCompat.onNotePlayed();

        lockInput();
        return true;
    }
    public boolean play() {
        return play(getSound(), getPitch());
    }

    @Override
    public void onPress() {
        play();
    }

    protected void playLocalSound(final NoteSound sound, final int pitch) {
        final BlockPos pos = getSoundSourcePos();

        NoteSoundPlayer.playAsLocalPlayer(
                sound,
                pitch,
                instrumentScreen.volume(),
                pos,
                NoteSoundPlayer.listenerDistSqr(pos.getCenter()),
                instrumentScreen.getInstrumentId(),
                Optional.ofNullable(getIdentifier())
        );
    }

    protected void sendNotePlayPacket(final NoteSound sound, final int pitch) {
        SCPacketHandler.sendToServer(new C2SNoteSoundPacket(sound, getSoundMetadata(sound.gridIndex(), pitch)));
    }
    /**
     * @param colorIndex The index of the played sound, for the color of its particle
     * @return The details to send along with a sound played by this button
     */
    public NoteSoundMetadata getSoundMetadata(final int colorIndex, final int pitch) {
        return new NoteSoundMetadata(
                getSoundSourcePos(),
                pitch,
                instrumentScreen.volume,
                ColorSetManager.getNoteRGB(colorIndex, pitch),
                instrumentScreen.getInstrumentId(),
                Optional.ofNullable(getIdentifier())
        );
    }

    /**
     * Fades out this player's notes of the given sound and pitch, for everyone hearing them,
     * as a piano's note stops when its key is let go. Their other notes keep ringing.
     * @param pitch The pitch the note was played with
     */
    public void stopNote(final NoteSound sound, final int pitch) {
        final Player player = Minecraft.getInstance().player;
        if (player == null)
            return;

        // Without server audio, our own notes play locally, and the server's release won't reach them
        if (!ModClientConfigs.SERVER_AUDIO.get())
            NoteSoundInstances.release(player.getId(), InitiatorID.fromEntity(player), sound, pitch);

        SCPacketHandler.sendToServer(new C2SNoteReleasePacket(sound, pitch, instrumentScreen.getInstrumentId()));
    }


    public void playNoteAnimation(final boolean isForeign) {
        if (instrumentScreen.instrumentRenders())
            noteRenderer.playNoteAnimation(isForeign);
    }


    /**
     * @return The index position of this note relative to the note {@code C}
     */
    public int getABCOffset() {
        final ResourceLocation instrumentId = instrumentScreen.getInstrumentId();
        final String noteName = getNoteName();

        if (noteName.isEmpty()) {
            LOGGER.warn("Cannot get ABC offset for an instrument without a note layout! ("+instrumentId+")");
            return 0;
        }

        final char note = noteName.charAt(0);

        for (int i = 0; i < LabelUtil.ABC.length; i++)
            if (note == LabelUtil.ABC[i])
                return i;

        LOGGER.warn("Could not get note "+note+" for instrument "+instrumentScreen.getInstrumentId()+"!");
        return 0;
    }


    @Override
    public boolean mouseReleased(double pMouseX, double pMouseY, int pButton) {
        setFocused(false);
        return super.mouseReleased(pMouseX, pMouseY, pButton);
    }


    @Override
    public void playDownSound(SoundManager pHandler) {}
    

    @Override
    protected void updateWidgetNarration(final NarrationElementOutput neo) {
        neo.add(NarratedElementType.TITLE, getMessage());
    }


    /**
     * <p>Check whether an object is equal to this {@link NoteButton}.</p>
     * 
     * An object will only be equal to this note if it is of type {@link NoteButton}
     * and both their identifiers {@link NoteButtonIdentifier#matches match}
     */
    @Override
    public boolean equals(Object obj) {
        return (this == obj) || (
            (obj instanceof NoteButton btn)
            && (getIdentifier() != null) && getIdentifier().matches(btn.getIdentifier())
        );
    }
    @Override
    public int hashCode() {
        return (getIdentifier() == null) ? super.hashCode() : getIdentifier().hashCode();
    }

}