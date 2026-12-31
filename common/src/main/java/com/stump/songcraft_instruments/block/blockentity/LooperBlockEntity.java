package com.stump.songcraft_instruments.block.blockentity;

import com.mojang.logging.LogUtils;
import com.stump.songcraft_instruments.block.LooperBlock;
import com.stump.songcraft_instruments.block.blockentity.looper.BandRecorder;
import com.stump.songcraft_instruments.block.blockentity.looper.LooperConnections;
import com.stump.songcraft_instruments.block.blockentity.looper.LooperPlayback;
import com.stump.songcraft_instruments.block.blockentity.looper.LooperRecordWriter;
import com.stump.songcraft_instruments.block.blockentity.looper.LooperVolumeControls;
import com.stump.songcraft_instruments.block.blockentity.looper.RecordingSession;
import com.stump.songcraft_instruments.block.blockentity.speaker.Speaker;
import com.stump.songcraft_instruments.item.record.WritableRecordItem;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.networking.packet.LooperPlayStatePacket;
import com.stump.songcraft_instruments.networking.packet.instrument.util.HeldSoundPhase;
import com.stump.songcraft_instruments.platform.Services;
import com.stump.songcraft_instruments.recording.Recording;
import com.stump.songcraft_instruments.recording.RecordingBuilder;
import com.stump.songcraft_instruments.recording.RecordingCodec;
import com.stump.songcraft_instruments.recording.RecordingStore;
import com.stump.songcraft_instruments.sound.held.InitiatorID;
import com.stump.songcraft_instruments.util.LooperUtil;
import com.stump.songcraft_instruments.util.SpeakerUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.ticks.ContainerSingleItem;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.List;

/**
 * The looper's record slot, block state and timeline. Recording, connections, note writing and playback
 * are each handled by their own part: {@link #session()}, {@link #connections()}, {@link #writer()} and {@link #playback()}.
 */
public class LooperBlockEntity extends BlockEntity implements ContainerSingleItem, LooperPlayback.Host, Nameable {
    private static final Logger LOGGER = LogUtils.getLogger();

    public static final String
        RECORD_TAG = "Record",
        TICKS_TAG = "Ticks",
        // The looper synced with this one through the looper adapter
        SYNCED_LOOPER_TAG = "SyncedLooper",
        // The notes recorded so far onto an empty record, in the recording file format
        DRAFT_TAG = "Draft",
        // The volume set with the buttons on the looper's side, in percent
        VOLUME_TAG = "Volume",
        // Holds the looper's own data, see #looperData()
        LOOPER_DATA_TAG = "LooperData"
    ;

    /**
     * The keys of the looper's own data that older versions kept in Forge's persistent data (ForgeData),
     * moved to {@link #looperData()} when such a looper is loaded
     */
    private static final String[] LEGACY_DATA_KEYS = {
        RECORD_TAG, TICKS_TAG, SYNCED_LOOPER_TAG, LooperConnections.CONNECTIONS_TAG,
        RecordingSession.RECORDING_TAG, RecordingSession.GROUP_STATE_TAG,
        RecordingSession.BACKING_ID_TAG, RecordingSession.BACKING_NAME_TAG
    };

    /**
     * The looper's saved state: its record, synced looper, connections and recording session.
     * Kept apart from Forge's persistent data, which is meant for other mods to attach their own data to.
     * The ticks are kept in {@link #ticks} instead, and only written here when saved.
     */
    private CompoundTag looperData = new CompoundTag();
    private int ticks;

    private @Nullable Component customName;

    private ItemStack recordIn = ItemStack.EMPTY;
    /**
     * The notes being recorded while an empty record is inserted, otherwise null
     */
    private @Nullable RecordingBuilder draft;
    /**
     * The recording of the inserted burned record, loaded from the world's {@link RecordingStore} on first use
     */
    private @Nullable Recording recording;
    private boolean recordingResolved = false;

    private final RecordingSession session = new RecordingSession(this);
    private final LooperConnections connections = new LooperConnections(this);
    private final LooperRecordWriter writer = new LooperRecordWriter(this);
    private final LooperPlayback playback;
    private final LooperVolumeControls volumeControls = new LooperVolumeControls();

    public RecordingSession session() {
        return session;
    }
    public LooperConnections connections() {
        return connections;
    }
    public LooperRecordWriter writer() {
        return writer;
    }
    public LooperPlayback playback() {
        return playback;
    }
    public LooperVolumeControls volumeControls() {
        return volumeControls;
    }

    /**
     * @return The looper's saved state, shared with its parts. Changes to it are saved once {@link #setChanged()} is called.
     */
    public CompoundTag looperData() {
        return looperData;
    }


    /**
     * @return The notes being recorded onto the inserted empty record, or null if no empty record is inserted
     */
    public @Nullable RecordingBuilder getDraft() {
        return draft;
    }

    /**
     * @return The recording of the inserted burned record, or null if there is none
     * (or its recording is missing from this world). Server only.
     */
    public @Nullable Recording getRecording() {
        if (!recordingResolved && level != null && !level.isClientSide && level.getServer() != null) {
            recordingResolved = true;

            final String id = WritableRecordItem.getRecordingId(recordIn);
            if (id != null) {
                final RecordingStore store = RecordingStore.get(level.getServer());
                recording = store.get(id).orElse(null);
                store.markSeen(id);

                if (recording == null)
                    LOGGER.warn("The recording {} of the record in the looper at {} is missing", id, getBlockPos());
            }
        }

        return recording;
    }

    /**
     * Reads the inserted record: an empty record starts a new draft, a burned one is looked up when first needed
     * @param savedDraft The draft saved with this looper, if any
     */
    private void updateRecording(final @Nullable byte[] savedDraft) {
        recording = null;
        recordingResolved = false;
        draft = null;

        if (!(recordIn.getItem() instanceof WritableRecordItem) || WritableRecordItem.getRecordingId(recordIn) != null)
            return;

        draft = new RecordingBuilder();
        if (savedDraft != null) {
            try {
                draft = new RecordingBuilder(RecordingCodec.decode(savedDraft));
            } catch (IOException e) {
                LOGGER.error("Could not read the unfinished recording of the looper at {}", getBlockPos(), e);
            }
        }
    }

    private void updateRecordNBT() {
        looperData.put(RECORD_TAG, recordIn.save(new CompoundTag()));
    }

    //#region Synced looper

    public @Nullable BlockPos getSyncedLooperPos() {
        final CompoundTag data = looperData;
        return data.contains(SYNCED_LOOPER_TAG, Tag.TAG_COMPOUND)
            ? NbtUtils.readBlockPos(data.getCompound(SYNCED_LOOPER_TAG))
            : null;
    }
    public void setSyncedLooperPos(final @Nullable BlockPos pos) {
        if (pos == null)
            looperData.remove(SYNCED_LOOPER_TAG);
        else
            looperData.put(SYNCED_LOOPER_TAG, NbtUtils.writeBlockPos(pos));
        setChanged();
    }

    /**
     * @return The loaded looper synced with this one through the looper adapter, or null if there is none.
     * Forgets the link if the other looper was broken or synced elsewhere.
     */
    public @Nullable LooperBlockEntity getSyncedLooper() {
        final BlockPos pos = getSyncedLooperPos();
        if (pos == null || level == null || !level.isLoaded(pos))
            return null;

        final LooperBlockEntity other = LooperUtil.getFromPos(level, pos);
        if (other == null || !getBlockPos().equals(other.getSyncedLooperPos())) {
            setSyncedLooperPos(null);
            return null;
        }

        return other;
    }

    /**
     * When this looper holds an empty record and its synced looper a burned one, new parts recorded on this looper
     * are recorded over the synced looper's record. Server only.
     * @return The synced looper holding the burned record to record over, or null if there is none
     */
    public @Nullable LooperBlockEntity getBackingLooper() {
        if (!isWritable())
            return null;

        final LooperBlockEntity other = getSyncedLooper();
        return (other != null && !other.isWritable() && other.hasFootage()) ? other : null;
    }

    /**
     * Updates the players connected to the synced looper on what they would record over
     */
    private void syncSyncedLooperConnections() {
        if (level == null || level.isClientSide)
            return;

        final LooperBlockEntity other = getSyncedLooper();
        if (other != null)
            other.connections().sync();
    }

    //#endregion

    public boolean hasFootage() {
        if (draft != null)
            return !draft.isEmpty();

        final Recording recording = getRecording();
        return (recording != null) && (recording.noteCount() > 0);
    }

    /**
     * @return Whether an empty record is inserted, which may still be recorded onto
     */
    public boolean isWritable() {
        return draft != null;
    }

    /**
     * @return Whether the inserted record is burned, but its recording is not in this world
     */
    public boolean isRecordingMissing() {
        return (WritableRecordItem.getRecordingId(recordIn) != null) && (getRecording() == null);
    }

    public boolean isRecordIn() {
        return !recordIn.isEmpty();
    }

    @Override
    public void load(CompoundTag pTag) {
        super.load(pTag);
        looperData = pTag.contains(LOOPER_DATA_TAG, Tag.TAG_COMPOUND)
            ? pTag.getCompound(LOOPER_DATA_TAG).copy()
            : takeLegacyData();
        ticks = looperData.getInt(TICKS_TAG);
        looperData.remove(TICKS_TAG);

        recordIn = ItemStack.of(looperData.getCompound(RECORD_TAG));
        updateRecording(pTag.contains(DRAFT_TAG, Tag.TAG_BYTE_ARRAY) ? pTag.getByteArray(DRAFT_TAG) : null);
        connections.load();
        session.load();
        volumeControls.setVolume(pTag.contains(VOLUME_TAG, Tag.TAG_INT) ? pTag.getInt(VOLUME_TAG) : LooperVolumeControls.MAX_VOLUME);
        customName = BlockNames.load(pTag);
    }

    /**
     * Moves the looper's own data out of Forge's persistent data, where older versions kept it
     * @return The looper's data, empty for a new looper
     */
    private CompoundTag takeLegacyData() {
        final CompoundTag persistentData = Services.PLATFORM.getPersistentData(this);
        final CompoundTag data = new CompoundTag();

        for (final String key : LEGACY_DATA_KEYS) {
            final Tag value = persistentData.get(key);
            if (value != null) {
                data.put(key, value);
                persistentData.remove(key);
            }
        }

        return data;
    }

    @Override
    protected void saveAdditional(CompoundTag pTag) {
        super.saveAdditional(pTag);
        final CompoundTag data = looperData.copy();
        data.putInt(TICKS_TAG, ticks);
        pTag.put(LOOPER_DATA_TAG, data);
        // Saved with the looper rather than the world's recordings, as it may still be discarded.
        // Never sent to clients.
        if (draft != null && !draft.isEmpty())
            pTag.putByteArray(DRAFT_TAG, RecordingCodec.encode(draft.build(-1)));
        pTag.putInt(VOLUME_TAG, volumeControls.getVolume());
        BlockNames.save(pTag, customName);
    }

    //#region The name given to the looper on an anvil, for it to keep when it is broken

    @Override
    public Component getName() {
        return (customName != null) ? customName : getBlockState().getBlock().getName();
    }
    @Override
    public @Nullable Component getCustomName() {
        return customName;
    }
    public void setCustomName(final @Nullable Component name) {
        customName = name;
        setChanged();
    }

    //#endregion

    //#region Volume

    /**
     * Changes the volume by one step, updating the clients. Server only.
     * @return Whether the volume changed; not when it is already at 0% or 100%
     */
    public boolean stepVolume(final boolean up) {
        if (!volumeControls.stepVolume(up))
            return false;

        setChanged();
        getLevel().sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        return true;
    }

    @Override
    public int getVolume() {
        return volumeControls.getVolume();
    }

    /**
     * Only the volume is sent to clients, for the indicator to show it
     */
    @Override
    public CompoundTag getUpdateTag() {
        final CompoundTag tag = new CompoundTag();
        tag.putInt(VOLUME_TAG, volumeControls.getVolume());
        return tag;
    }
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
    // The next two override methods of Forge's, which is what calls them there
    public void handleUpdateTag(final CompoundTag tag) {
        volumeControls.syncVolume(tag.getInt(VOLUME_TAG));
    }
    public void onDataPacket(final Connection net, final ClientboundBlockEntityDataPacket pkt) {
        final CompoundTag tag = pkt.getTag();
        if (tag != null)
            handleUpdateTag(tag);
    }

    /**
     * Triggered by {@link LooperBlock#triggerEvent}, to animate a volume button being pressed
     */
    @Override
    public boolean triggerEvent(final int id, final int param) {
        if (id == LooperBlock.PLUS_PRESSED_EVENT || id == LooperBlock.MINUS_PRESSED_EVENT) {
            if (level != null && level.isClientSide)
                volumeControls.onButtonPressed(id == LooperBlock.PLUS_PRESSED_EVENT);
            return true;
        }

        return super.triggerEvent(id, param);
    }

    //#endregion

    //#region ContainerSingleItem implementation

    // Assuming for single container, slots irrelevant:

    @Override
    public ItemStack getItem(int pSlot) {
        return recordIn;
    }

    @Override
    public void setItem(int pSlot, ItemStack pStack) {
        if (!(pStack.getItem() instanceof WritableRecordItem))
            return;

        recordIn = pStack.copyWithCount(1);
        updateRecording(null);

        BlockState newState = getBlockState().setValue(LooperBlock.RECORD_IN, true);
        if (hasFootage())
            newState = setPlaying(true, newState);

        updateRecordNBT();

        getLevel().setBlock(getBlockPos(), newState, 3);
        setChanged();
        syncSyncedLooperConnections();
    }

    @Override
    public ItemStack removeItem(int pSlot, int pAmount) {
        if (!isRecordIn() || pAmount <= 0)
            return ItemStack.EMPTY;

        final ItemStack prev = recordIn;
        recordIn = ItemStack.EMPTY;

        getLevel().setBlock(getBlockPos(),
             setPlaying(false, getBlockState())
            .setValue(LooperBlock.RECORD_IN, false),
            3
        );

        looperData.remove(RECORD_TAG);
        updateRecording(null);
        reset();
        syncSyncedLooperConnections();

        return prev;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean stillValid(Player pPlayer) {
        return Container.stillValidBlockEntity(this, pPlayer);
    }

    @Override
    public boolean canPlaceItem(int pIndex, ItemStack pStack) {
        return (pStack.getItem() instanceof WritableRecordItem) && !isRecordIn();
    }

    @Override
    public boolean canTakeItem(Container pTarget, int pIndex, ItemStack pStack) {
        return !isRecordIn();
    }

    //#endregion


    public LooperBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(ModBlockEntities.LOOPER.get(), pPos, pBlockState);
        this.playback = new LooperPlayback(this, new InitiatorID("block",
            String.format("x%sy%sz%s", pPos.getX(), pPos.getY(), pPos.getZ())
        ));
    }


    //#region LooperPlayback.Host implementation

    @Override
    public Level getHostLevel() {
        return getLevel();
    }
    @Override
    public BlockPos getSoundPos() {
        return getBlockPos();
    }
    @Override
    public List<Speaker> getPairedSpeakers() {
        return SpeakerUtil.getFromBlock(level, this);
    }
    @Override
    public Direction getBandFacing() {
        return getBlockState().getValue(LooperBlock.FACING);
    }
    @Override
    public boolean isHostRemoved() {
        return isRemoved();
    }

    //#endregion


    public void setTicks(final int ticks) {
        this.ticks = ticks;
    }

    /**
     * Increment the ticks of this looper by 1. Wrap back to the start
     * if the track finished playing.
     * @return The new tick value
     */
    public int incrementTick() {
        int ticks = getTicks();
        final int repTick = getRepeatTick();

        // Finished playing?
        if ((repTick != -1) && (ticks > repTick))
            ticks = onLooperEnd();
        else
            ticks++;

        setTicks(ticks);
        return ticks;
    }

    /**
     * Called after the Looper had finished playing a cycle.
     * Responsible for either replaying or ceasing,
     * depending on the {@link LooperBlock#LOOPING} state.
     *
     * @return The ticks to set the looper at
     */
    public int onLooperEnd() {
        // If we don't loop, disable playing
        if (!getBlockState().getValue(LooperBlock.LOOPING))
            getLevel().setBlockAndUpdate(getBlockPos(), setPlaying(false, getBlockState()));

        playback.stopAndClearHeldSounds();

        return 0;
    }

    /**
     * Used for stopping the Looper's recording
     */
    public void lock() {
        session.onFinalized();

        playback.stopAndClearHeldSounds();

        burnDraft();
        session.clearBacking();
        session.setRecording(false);

        // The record is burned; nothing is left to connect to
        connections.clear();

        setTicks(0);

        updateRecordNBT();
        setChanged();
    }

    /**
     * This method resets the looper, assuming it is not recording.
     */
    public void reset() {
        session.reset();

        setTicks(0);

        setChanged();
    }

    public int getTicks() {
        return ticks;
    }
    public int getRepeatTick() {
        final Recording recording = getRecording();
        return (recording != null) ? recording.length() : -1;
    }

    /**
     * Stores the notes recorded so far as a recording of the world, and burns it into the inserted record.
     * When recorded over a synced looper's record, all of its notes are burned in too.
     */
    private void burnDraft() {
        if (draft == null || draft.isEmpty() || level == null || level.getServer() == null)
            return;

        final Recording backing = session.getBacking();
        final Recording finished;
        if (backing != null) {
            // Stopping before the record recorded over ends still keeps all of it
            final int length = Math.min(Math.max(getTicks(), backing.length()), RecordingCodec.MAX_TICK);
            // Leaving out the record's notes allays played in their place, as their own are in the draft
            final BandRecorder band = session.bandRecorder();
            finished = (band == null) ? draft.buildOver(backing, length)
                : draft.buildOver(backing, length, band::isReplaced, band.allayParts(draft));
        } else {
            finished = draft.build(Math.min(getTicks(), RecordingCodec.MAX_TICK));
        }
        final String id;
        try {
            id = RecordingStore.get(level.getServer()).save(finished);
        } catch (IOException e) {
            LOGGER.error("Could not save the recording of the looper at {}", getBlockPos(), e);
            return;
        }

        WritableRecordItem.burn(recordIn, id, finished);
        draft = null;
        recording = finished;
        recordingResolved = true;
    }


    /**
     * Updates the playing state of this looper.
     * Ignores {@code isPlaying} to be false on the condition this looper contains no footage.
     * @return The current block state with the set {@code playing} value
     */
    public BlockState setPlaying(final boolean playing, final BlockState state) {
        final boolean isPlaying = hasFootage() && playing;
        final BlockState newState = state.setValue(LooperBlock.PLAYING, isPlaying);

        // If it's the server;
        if (getLevel() instanceof ServerLevel serverLevel) {
            // Update the clients; only those tracking the looper may have mobs close enough to dance to it
            SCPacketHandler.sendToTracking(new LooperPlayStatePacket(isPlaying, getBlockPos()), serverLevel, getBlockPos());

            // Cycle held notes
            playback.notifyHeldNotesPhase(playing ? HeldSoundPhase.ATTACK : HeldSoundPhase.RELEASE);
        }

        return newState;
    }


    public void tick(Level pLevel, BlockPos pPos, BlockState pState) {
        final boolean isPlaying = getBlockState().getValue(LooperBlock.PLAYING);

        session().tick();

        if (!isPlaying && !session().isRecording())
            return;

        if (session().isRecording()) {
            session().playBacking(getTicks());
            incrementTick();
        }

        if (!isPlaying)
            return;

        final Recording recording = getRecording();
        if (recording == null)
            return;

        playback.tickBand(recording);
        playback.emitHeldParticles();

        final int ticks = getTicks();
        // Keeps the recording from being cleaned up while it's played
        if (ticks == 0)
            RecordingStore.get(pLevel.getServer()).markSeen(WritableRecordItem.getRecordingId(recordIn));

        recording.forEachNoteAt(ticks, (note) -> playback.playNote(recording, note));

        incrementTick();
    }

    public void popRecord() {
        // Ejected while recording; the notes recorded so far are discarded, and the record comes out empty
        playback.stopAndClearHeldSounds();

        // Finally, pop it
        spawnRecordItem();

        removeItem(0, 1);
    }

    /**
     * Drops the inserted record on top of the looper
     */
    private void spawnRecordItem() {
        final Vec3 popVec = Vec3.atLowerCornerWithOffset(getBlockPos(), 0.5D, 1.01D, 0.5D)
            .offsetRandom(getLevel().random, 0.7F);
        final ItemEntity itementity = new ItemEntity(getLevel(), popVec.x(), popVec.y(), popVec.z(), recordIn);
        itementity.setDefaultPickUpDelay();
        getLevel().addFreshEntity(itementity);
    }


    /**
     * Drops the inserted record as the looper block is removed, by a player or otherwise (an explosion, a command,
     * another mod). Unlike {@link #popRecord}, leaves the block state alone, as the block is already gone.
     * Server only.
     */
    public void dropRecordOnRemoval() {
        playback.stopAndClearHeldSounds();
        if (recordIn.isEmpty())
            return;

        spawnRecordItem();

        recordIn = ItemStack.EMPTY;
        looperData.remove(RECORD_TAG);
        updateRecording(null);
        reset();
        syncSyncedLooperConnections();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        playback.stopAndClearHeldSounds();
    }
}
