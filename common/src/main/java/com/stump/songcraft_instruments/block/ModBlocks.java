package com.stump.songcraft_instruments.block;

import com.stump.songcraft_instruments.platform.registry.Registrar;
import com.stump.songcraft_instruments.platform.registry.RegistryEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class ModBlocks {
    private static final Registrar<Block> BLOCKS = Registrar.create(Registries.BLOCK);

    public static void register() {
        BLOCKS.register();
    }

    public static final RegistryEntry<Block>
        KEYBOARD = BLOCKS.register("keyboard", () -> new KeyboardBlock(
        BlockBehaviour.Properties.of().noOcclusion().strength(.3f)
        )),
        KEYBOARD_STAND = BLOCKS.register("keyboard_stand", () -> new KeyboardStandBlock(
                BlockBehaviour.Properties.of().noOcclusion().strength(.3f)
        )),

        KOTO = BLOCKS.register("koto", () -> new KotoBlock(
                BlockBehaviour.Properties.of().noOcclusion().strength(.3f).sound(SoundType.WOOD)
        )),

        MICROPHONE_STAND = BLOCKS.register("microphone_stand", () -> new MicrophoneStandBlock(
                BlockBehaviour.Properties.of().noOcclusion().strength(.3f).sound(SoundType.WOOD)
        )),

        DRUMSET = BLOCKS.register("drumset", () -> new DrumsetBlock(
                    BlockBehaviour.Properties.of().noOcclusion().strength(0.3f).sound(SoundType.WOOD)
        )),

        LOOPER = BLOCKS.register("looper", () -> new LooperBlock(BlockBehaviour.Properties.copy(Blocks.NOTE_BLOCK))),

        SPEAKER = BLOCKS.register("speaker", () -> new SpeakerBlock(BlockBehaviour.Properties.copy(Blocks.NOTE_BLOCK)))
        ;
}
