package com.stump.songcraft_instruments.event;

import com.mojang.brigadier.CommandDispatcher;
import com.stump.songcraft_instruments.block.blockentity.LooperNoteListener;
import com.stump.songcraft_instruments.block.blockentity.SpeakerNoteListener;
import com.stump.songcraft_instruments.block.blockentity.looper.LooperConnections;
import com.stump.songcraft_instruments.capability.ModCapabilities;
import com.stump.songcraft_instruments.command.ColorSetImportCommand;
import com.stump.songcraft_instruments.command.ModCommands;
import com.stump.songcraft_instruments.criteria.ModCriteria;
import com.stump.songcraft_instruments.entity.performer.AllayBand;
import com.stump.songcraft_instruments.entity.performer.MobPerformers;
import com.stump.songcraft_instruments.item.AccessoryInstrumentItem;
import com.stump.songcraft_instruments.item.MicrophoneEasterEggs;
import com.stump.songcraft_instruments.networking.NoteRateLimit;
import com.stump.songcraft_instruments.networking.packet.instrument.util.InstrumentPacketUtil;
import com.stump.songcraft_instruments.recording.RecordTransfers;
import com.stump.songcraft_instruments.recording.RecordingSightings;
import com.stump.songcraft_instruments.recording.RecordingStore;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * What happens in the game that the mod listens to, on both the client and the server. Each mod loader calls these
 * from its own events. What is only of the client is in {@link com.stump.songcraft_instruments.client.ClientHooks}.
 */
public final class CommonHooks {

    private CommonHooks() {}

    /**
     * Registers the listeners of the mod's own events. Called before those of the client are.
     */
    public static void registerListeners() {
        ModEvents.NOTE_SOUND_PLAYED.register(LooperNoteListener::onNoteSoundPlayed);
        ModEvents.NOTE_SOUND_PLAYED.register(SpeakerNoteListener::onNoteSoundPlayed);

        ModEvents.HELD_NOTE_SOUND_PLAYED.register(LooperNoteListener::onHeldNoteSoundPlayed);
        ModEvents.HELD_NOTE_SOUND_PLAYED.register(SpeakerNoteListener::onHeldNoteSoundPlayed);

        ModEvents.INSTRUMENT_PLAYED.register(ModCriteria::onInstrumentPlayed);
        ModEvents.INSTRUMENT_PLAYED.register(AccessoryInstrumentItem::onInstrumentPlayedEvent);

        ModEvents.INSTRUMENT_OPEN_STATE_CHANGED.register(ServerEvents::onInstrumentClosedStateClosed);
    }

    public static void registerCommands(final CommandDispatcher<CommandSourceStack> dispatcher) {
        ColorSetImportCommand.register(dispatcher);
        ModCommands.register(dispatcher);
    }


    //#region Server

    /** At the end of every tick of the server */
    public static void onServerTick(final MinecraftServer server) {
        MobPerformers.onServerTick(server);
        RecordingSightings.onServerTick(server);
        RecordTransfers.onServerTick(server);
    }

    /** At the start of every tick of each of the server's levels */
    public static void onServerLevelTick(final ServerLevel level) {
        ServerEvents.onServerTick(level);
    }

    public static void onServerStopped() {
        MobPerformers.onServerStopped();
        RecordingStore.onServerStopped();
        RecordTransfers.onServerStopped();
    }

    /**
     * @param message The message as the player typed it
     * @return Whether the message was handled, and is not to be sent
     */
    public static boolean onChat(final ServerPlayer sender, final String message) {
        return ColorSharedEvent.onChat(sender, message);
    }

    /**
     * Called as the server loads a chunk, from any thread
     * @param data The chunk as saved
     */
    public static void onChunkLoad(final CompoundTag data) {
        RecordingSightings.onChunkLoad(data);
    }

    //#endregion


    //#region Players

    /** Once a player is in the server's world */
    public static void onPlayerJoin(final ServerPlayer player) {
        LooperConnections.onPlayerJoin(player);
        RecordingSightings.onPlayerJoin(player);
    }

    /** Before a player is taken out of the server's world and saved */
    public static void onPlayerLeave(final ServerPlayer player) {
        LooperConnections.onPlayerLeave(player);
        ServerEvents.onPlayerLeave(player);
        RecordingSightings.onPlayerLeave(player);
        RecordTransfers.onPlayerLeave(player);
        NoteRateLimit.onPlayerLeave(player);
    }

    /** Once a player was sent an entity that came into their range, which happens again each time it does */
    public static void onStartTracking(final Entity target, final ServerPlayer tracker) {
        if (target instanceof Player player)
            ModCapabilities.onStartTracking(player, tracker);
    }

    /**
     * Before a player goes to another dimension, while they and their instrument are still in this one
     */
    public static void onPlayerChangingDimension(final ServerPlayer player) {
        InstrumentPacketUtil.setInstrumentClosed(player);
    }

    /** When a player's entity is replaced, as they respawn or leave the End */
    public static void onPlayerCloned(final Player original, final Player respawned) {
        ModCapabilities.copyOnRespawn(original, respawned);
    }

    /**
     * Called as a player uses an entity, on both the client and the server, before {@link #onEntityInteract}
     * and what other mods do then
     * @return The interaction's result if it was handled, or null to let it go on
     */
    public static @Nullable InteractionResult onEntityInteractFirst(final Player player, final Entity target, final InteractionHand hand) {
        return MicrophoneEasterEggs.onEntityInteract(player, target, hand);
    }

    /**
     * Called as a player uses an entity, on both the client and the server
     * @return The interaction's result if it was handled, or null to let it go on
     */
    public static @Nullable InteractionResult onEntityInteract(final Player player, final Entity target, final InteractionHand hand) {
        ModEvents.post(new EntityInteractEvent(player, target, hand));
        return AllayBand.onInteract(player, target, hand);
    }

    //#endregion


    //#region Entities

    /** At the start of every tick of a living entity, on both the client and the server */
    public static void onLivingTick(final LivingEntity entity) {
        MobPerformers.onLivingTick(entity);
    }

    /** Once what a living entity holds or wears was changed, on the server */
    public static void onEquipmentChange(final LivingEntity entity, final EquipmentSlot slot) {
        MobPerformers.onEquipmentChange(entity, slot);
    }

    /** As an entity comes into a level of the server */
    public static void onEntityJoin(final Entity entity) {
        RecordingSightings.onEntityJoin(entity);
    }

    //#endregion
}
