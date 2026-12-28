package com.stump.songcraft_instruments.forge.platform;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.capability.InstrumentOpen;
import com.stump.songcraft_instruments.capability.RecordingCapability;
import com.stump.songcraft_instruments.forge.capability.PlayerCapabilities;
import com.stump.songcraft_instruments.item.AnimatedItem;
import com.stump.songcraft_instruments.platform.IPlatform;
import com.stump.songcraft_instruments.platform.registry.Registrar;
import com.stump.songcraft_instruments.platform.registry.RegistryEntry;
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
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.function.Supplier;

public final class ForgePlatform implements IPlatform {

    @Override
    public boolean isClient() {
        return FMLEnvironment.dist.isClient();
    }
    @Override
    public boolean isModLoaded(final String modId) {
        return ModList.get().isLoaded(modId);
    }
    @Override
    public Path getGameDir() {
        return FMLPaths.GAMEDIR.get();
    }


    @Override
    public <T> Registrar<T> createRegistrar(final ResourceKey<? extends Registry<T>> registry) {
        return new ForgeRegistrar<>(DeferredRegister.create(registry, SCInstrumentMod.MODID));
    }

    private record ForgeRegistrar<T>(DeferredRegister<T> entries) implements Registrar<T> {
        @Override
        public <E extends T> RegistryEntry<E> register(final String name, final Supplier<? extends E> factory) {
            return new ForgeRegistryEntry<>(entries.register(name, factory));
        }
        // Called as the mod is constructed, which is when its event bus is there to get
        @Override
        public void register() {
            entries.register(FMLJavaModLoadingContext.get().getModEventBus());
        }
    }
    private record ForgeRegistryEntry<T>(RegistryObject<T> object) implements RegistryEntry<T> {
        @Override
        public T get() {
            return object.get();
        }
        @Override
        public ResourceKey<T> getKey() {
            return object.getKey();
        }
    }

    @Override
    public CreativeModeTab.Builder createTabBuilder(final @Nullable ResourceKey<CreativeModeTab> tabBefore) {
        final CreativeModeTab.Builder builder = CreativeModeTab.builder();
        return (tabBefore == null) ? builder : builder.withTabsBefore(tabBefore);
    }


    @Override
    public CompoundTag getPersistentData(final BlockEntity blockEntity) {
        return blockEntity.getPersistentData();
    }
    @Override
    public CompoundTag getPersistentData(final Entity entity) {
        return entity.getPersistentData();
    }

    @Override
    public @Nullable InstrumentOpen getInstrumentOpen(final Player player) {
        return player.getCapability(PlayerCapabilities.INSTRUMENT_OPEN).orElse(null);
    }
    @Override
    public @Nullable RecordingCapability getRecordingData(final Player player) {
        return player.getCapability(PlayerCapabilities.RECORDING).orElse(null);
    }


    @Override
    public RailShape getRailShape(final BaseRailBlock rail, final BlockState state, final Level level, final BlockPos pos) {
        return rail.getRailDirection(state, level, pos, null);
    }
    @Override
    public UseAnim getInstrumentUseAnim() {
        return UseAnim.CUSTOM;
    }
    @Override
    public Supplier<Object> getRenderProvider(final AnimatedItem item) {
        // On Forge, GeckoLib leaves it to Forge
        return () -> null;
    }
    @Override
    public @Nullable SpawnEggItem getSpawnEgg(final EntityType<?> type) {
        return ForgeSpawnEggItem.fromEntityType(type);
    }
}
