package com.stump.songcraft_instruments;

import com.stump.songcraft_instruments.block.ModBlocks;
import com.stump.songcraft_instruments.block.blockentity.ModBlockEntities;
import com.stump.songcraft_instruments.criteria.ModCriteria;
import com.stump.songcraft_instruments.entity.ModEntities;
import com.stump.songcraft_instruments.event.CommonHooks;
import com.stump.songcraft_instruments.item.ModItems;
import com.stump.songcraft_instruments.item.crafting.ModRecipeSerializers;
import com.stump.songcraft_instruments.menu.ModMenus;
import com.stump.songcraft_instruments.networking.SCPacketHandler;
import com.stump.songcraft_instruments.networking.buttonidentifier.*;
import com.stump.songcraft_instruments.particle.ModParticles;
import com.stump.songcraft_instruments.platform.Services;
import com.stump.songcraft_instruments.sound.SCSounds;
import com.stump.songcraft_instruments.util.CommonUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.bernie.geckolib.GeckoLib;

/**
 * The main class of the SongCraft Instruments mod
 * 
 * A continuation of StavWasPlayZ's Genshin Instruments and Even More Instruments! mods, by Stump
 */
public class SCInstrumentMod
{
    public static final String MODID = "songcraft_instruments";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public static CompoundTag modTag(final ItemStack item) {
        return item.getOrCreateTagElement(MODID);
    }
    public static CompoundTag modTag(final BlockEntity be) {
        return CommonUtil.getOrCreateElementTag(Services.PLATFORM.getPersistentData(be), MODID);
    }

    private SCInstrumentMod() {}

    /**
     * Sets up the mod on both the client and the server. Called once by the mod loader's entry point,
     * before the registries are filled.
     */
    public static void init()
    {
        GeckoLib.initialize();

        SCPacketHandler.registerPackets();
        NoteButtonIdentifiers.register(
            NoteGridButtonIdentifier.class,
            GloriousDrumNoteIdentifier.class,
            DjemDjemDrumNoteIdentifier.class,
            DrumsetNoteIdentifier.class
        );

        ModCriteria.load();

        ModItems.register();
        ModBlocks.register();
        ModBlockEntities.register();
        ModEntities.register();
        ModMenus.register();
        ModRecipeSerializers.register();
        ModParticles.register();

        SCSounds.register();
        SCCreativeModeTabs.register();

        CommonHooks.registerListeners();
    }
}
