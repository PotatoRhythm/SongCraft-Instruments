package com.stump.songcraft_instruments.platform;

import com.stump.songcraft_instruments.capability.InstrumentOpen;
import com.stump.songcraft_instruments.capability.RecordingCapability;
import com.stump.songcraft_instruments.item.AnimatedItem;
import com.stump.songcraft_instruments.platform.registry.Registrar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.function.Supplier;

/**
 * What the mod needs from its mod loader on both the client and the server
 */
public interface IPlatform {

    /**
     * @return Whether this is the game's client, rather than a dedicated server
     */
    boolean isClient();

    boolean isModLoaded(String modId);

    /**
     * @return The game's folder, holding the likes of {@code config} and {@code saves}
     */
    Path getGameDir();

    /**
     * @return A new registrar of the mod's entries in the given registry
     */
    <T> Registrar<T> createRegistrar(ResourceKey<? extends Registry<T>> registry);

    /**
     * @param tabBefore The tab to show right before this one, or null to show it wherever it ends up
     */
    CreativeModeTab.Builder createTabBuilder(@Nullable ResourceKey<CreativeModeTab> tabBefore);


    /**
     * @return Extra data saved along with the given block entity
     */
    CompoundTag getPersistentData(BlockEntity blockEntity);
    /**
     * @return Extra data saved along with the given entity
     */
    CompoundTag getPersistentData(Entity entity);

    /**
     * @return The shape of the given rail, for a minecart to be placed on
     */
    RailShape getRailShape(BaseRailBlock rail, BlockState state, Level level, BlockPos pos);

    /**
     * @return The use animation of instruments: one that isn't the game's, if there can be such
     */
    UseAnim getInstrumentUseAnim();
    /**
     * @return Supplies what GeckoLib gets the given item's renderer from. Only used where it asks the item for that
     */
    Supplier<Object> getRenderProvider(AnimatedItem item);
    /**
     * @return The spawn egg of the given type of entity, or null if it has none
     */
    @Nullable SpawnEggItem getSpawnEgg(EntityType<?> type);

    /**
     * @return The instrument the player has open. Null if they have no such data, as when they're no longer in the game
     */
    @Nullable InstrumentOpen getInstrumentOpen(Player player);
    /**
     * @return What the mod knows of the player for recording them. Null if they have no such data,
     * as when they're no longer in the game
     */
    @Nullable RecordingCapability getRecordingData(Player player);
}
