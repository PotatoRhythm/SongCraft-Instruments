package com.stump.songcraft_instruments.block.blockentity;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.block.ModBlocks;
import com.stump.songcraft_instruments.platform.registry.Registrar;
import com.stump.songcraft_instruments.platform.registry.RegistryEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class ModBlockEntities {

    public static final Registrar<BlockEntityType<?>> BLOCK_ENTITIES = Registrar.create(Registries.BLOCK_ENTITY_TYPE);
    public static void register() {
        BLOCK_ENTITIES.register();
    }


    public static final RegistryEntry<BlockEntityType<LooperBlockEntity>> LOOPER = BLOCK_ENTITIES.register("looper", () ->
        BlockEntityType.Builder.of(
            LooperBlockEntity::new, ModBlocks.LOOPER.get()
        ).build(null)
    );

    public static final RegistryEntry<BlockEntityType<SpeakerBlockEntity>> SPEAKER = BLOCK_ENTITIES.register("speaker", () ->
        BlockEntityType.Builder.of(
            SpeakerBlockEntity::new, ModBlocks.SPEAKER.get()
        ).build(null)
    );
    
    // hmm
    public static final RegistryEntry<BlockEntityType<ModInstrumentBlockEntity>> INSTRUMENT =
        BLOCK_ENTITIES.register(SCInstrumentMod.MODID + "_instrument", () ->
                BlockEntityType.Builder.of(ModInstrumentBlockEntity::new,
                        ModBlocks.MICROPHONE_STAND.get() ).build(null)
        );

    public static final RegistryEntry<BlockEntityType<KeyboardStandBlockEntity>> KEYBOARD_STAND =
            BLOCK_ENTITIES.register("keyboard_stand", () ->
                    BlockEntityType.Builder.of(KeyboardStandBlockEntity::new,
                            ModBlocks.KEYBOARD_STAND.get()).build(null)
            );

    public static final RegistryEntry<BlockEntityType<DrumsetBlockEntity>> DRUMSET =
            BLOCK_ENTITIES.register("drumset",
                    () -> BlockEntityType.Builder.of(DrumsetBlockEntity::new,
                            ModBlocks.DRUMSET.get()).build(null));

    public static final RegistryEntry<BlockEntityType<KeyboardBlockEntity>> KEYBOARD =
            BLOCK_ENTITIES.register("keyboard",
                    () -> BlockEntityType.Builder.of(KeyboardBlockEntity::new,
                            ModBlocks.KEYBOARD.get()).build(null));

    public static final RegistryEntry<BlockEntityType<KotoBlockEntity>> KOTO =
            BLOCK_ENTITIES.register("koto",
                    () -> BlockEntityType.Builder.of(KotoBlockEntity::new,
                            ModBlocks.KOTO.get()).build(null));

    public static final RegistryEntry<BlockEntityType<MicrophoneStandBlockEntity>> MICROPHONE_STAND =
            BLOCK_ENTITIES.register("microphone_stand",
                    () -> BlockEntityType.Builder.of(MicrophoneStandBlockEntity::new,
                            ModBlocks.MICROPHONE_STAND.get()).build(null));

    public static final RegistryEntry<BlockEntityType<DummyBlockEntity>> DUMMY =
            BLOCK_ENTITIES.register("dummy",
                    () -> BlockEntityType.Builder.of(
                            DummyBlockEntity::new,
                            ModBlocks.DRUMSET.get(),
                            ModBlocks.KEYBOARD.get(),
                            ModBlocks.KOTO.get(),
                            ModBlocks.MICROPHONE_STAND.get()
                    ).build(null));
}