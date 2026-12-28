package com.stump.songcraft_instruments.fabric.platform;

import com.stump.songcraft_instruments.capability.InstrumentOpen;
import com.stump.songcraft_instruments.capability.RecordingCapability;
import com.stump.songcraft_instruments.fabric.PersistentData;
import com.stump.songcraft_instruments.fabric.PlayerData;
import com.stump.songcraft_instruments.fabric.client.ItemExtensions;
import com.stump.songcraft_instruments.item.AnimatedItem;
import com.stump.songcraft_instruments.platform.IPlatform;
import com.stump.songcraft_instruments.platform.registry.Registrar;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.loader.api.FabricLoader;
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

public final class FabricPlatform implements IPlatform {
    /** A player out of the game whose data is still to be had */
    private static volatile @Nullable Player removedWithData;

    /**
     * Runs the given action with the data of a player that may no longer be in the game
     */
    public static void withDataOfRemoved(final Player player, final Runnable action) {
        removedWithData = player;
        try {
            action.run();
        } finally {
            removedWithData = null;
        }
    }


    @Override
    public boolean isClient() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }
    @Override
    public boolean isModLoaded(final String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }
    @Override
    public Path getGameDir() {
        return FabricLoader.getInstance().getGameDir();
    }


    @Override
    public <T> Registrar<T> createRegistrar(final ResourceKey<? extends Registry<T>> registry) {
        return new FabricRegistrar<>(registry);
    }

    @Override
    public CreativeModeTab.Builder createTabBuilder(final @Nullable ResourceKey<CreativeModeTab> tabBefore) {
        // Fabric shows tabs in the order they're registered in
        return FabricItemGroup.builder();
    }


    @Override
    public CompoundTag getPersistentData(final BlockEntity blockEntity) {
        return ((PersistentData) blockEntity).songcraft_instruments$getPersistentData();
    }
    @Override
    public CompoundTag getPersistentData(final Entity entity) {
        return ((PersistentData) entity).songcraft_instruments$getPersistentData();
    }

    @Override
    public @Nullable InstrumentOpen getInstrumentOpen(final Player player) {
        return hasData(player) ? ((PlayerData) player).songcraft_instruments$getInstrumentOpen() : null;
    }
    @Override
    public @Nullable RecordingCapability getRecordingData(final Player player) {
        return hasData(player) ? ((PlayerData) player).songcraft_instruments$getRecordingData() : null;
    }
    private static boolean hasData(final Player player) {
        return !player.isRemoved() || (player == removedWithData);
    }


    @Override
    public RailShape getRailShape(final BaseRailBlock rail, final BlockState state, final Level level, final BlockPos pos) {
        return state.getValue(rail.getShapeProperty());
    }
    @Override
    public UseAnim getInstrumentUseAnim() {
        return UseAnim.NONE;
    }
    @Override
    public Supplier<Object> getRenderProvider(final AnimatedItem item) {
        return () -> ItemExtensions.getRenderProvider(item);
    }
    @Override
    public @Nullable SpawnEggItem getSpawnEgg(final EntityType<?> type) {
        return SpawnEggItem.byId(type);
    }
}
