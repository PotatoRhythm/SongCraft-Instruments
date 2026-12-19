package com.stump.songcraft_instruments.item;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.SCCreativeModeTabs;
import com.stump.songcraft_instruments.block.ModBlocks;
import com.stump.songcraft_instruments.entity.vehicle.LooperBoat;
import com.stump.songcraft_instruments.entity.vehicle.LooperMinecart;
import com.stump.songcraft_instruments.entity.vehicle.SpeakerBoat;
import com.stump.songcraft_instruments.entity.vehicle.SpeakerMinecart;
import com.stump.songcraft_instruments.item.record.WritableRecordItem;
import com.stump.songcraft_instruments.networking.OpenInstrumentPacketSender;
import com.stump.songcraft_instruments.networking.packet.instrument.util.InstrumentPacketUtil;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import static com.stump.songcraft_instruments.networking.packet.instrument.util.InstrumentPacketUtil.sendOpenPacket;

@SuppressWarnings("unused")
@EventBusSubscriber(modid = SCInstrumentMod.MODID, bus = Bus.MOD, value = Dist.CLIENT)
public class ModItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, SCInstrumentMod.MODID);
    public static void register(final IEventBus bus) {
        ITEMS.register(bus);
    }

    private static final LinkedHashMap<ResourceKey<CreativeModeTab>, ArrayList<RegistryObject<Item>>> CREATIVE_TABS_MAP = new LinkedHashMap<>();
    private static ArrayList<RegistryObject<Item>> getCreativeItems(final ResourceKey<CreativeModeTab> tabKey) {
        if (!CREATIVE_TABS_MAP.containsKey(tabKey))
            CREATIVE_TABS_MAP.put(tabKey, new ArrayList<>());
        return CREATIVE_TABS_MAP.get(tabKey);
    }

    @SuppressWarnings("unchecked")
    private static final ResourceKey<CreativeModeTab>[] DEFAULT_INSTRUMENTS_TABS = new ResourceKey[] {
        SCCreativeModeTabs.INSTRUMENTS_TAB.getKey()
    };
    @SuppressWarnings("unchecked")
    private static final ResourceKey<CreativeModeTab>[] DEFAULT_INSTRUMENT_BLOCK_TABS = new ResourceKey[] {
        SCCreativeModeTabs.INSTRUMENTS_TAB.getKey(),
        CreativeModeTabs.FUNCTIONAL_BLOCKS
    };

    public static final RegistryObject<Item>
        WINDSONG_LYRE = instrument("windsong_lyre", InstrumentItem::new),
        VINTAGE_LYRE = instrument("vintage_lyre", InstrumentItem::new),

        FLORAL_ZITHER = instrument("floral_zither", InstrumentItem::new),

        GLORIOUS_DRUM = instrument("glorious_drum", InstrumentItem::new),

        NIGHTWIND_HORN = instrument("nightwind_horn", NightwindHornItem::new),

        UKULELE = instrument("ukulele", InstrumentItem::new),

        DJEM_DJEM_DRUM = instrument("djem_djem_drum", InstrumentItem::new),

        VIOLIN_BOW = register("violin_bow",
            () -> new InstrumentAccessoryItem(
                new Properties().stacksTo(1).durability(InstrumentAccessoryItem.MAX_DURABILITY)
            )
        ),
        VIOLIN = register("violin", ViolinItem::new, DEFAULT_INSTRUMENTS_TABS, VIOLIN_BOW),

        GUITAR = instrument("guitar", InstrumentItem::new),
        PIPA = instrument("pipa", InstrumentItem::new),

        BACHI = register("bachi",
            () -> new InstrumentAccessoryItem(
                new Properties().stacksTo(1).durability(InstrumentAccessoryItem.MAX_DURABILITY)
            )
        ),
        SHAMISEN = register("shamisen",
            () -> new AccessoryInstrumentItem(
                (player) -> InstrumentPacketUtil.sendOpenPacket(
                    player, loc("shamisen")
                ),
                (InstrumentAccessoryItem) BACHI.get()
            ),
            DEFAULT_INSTRUMENTS_TABS,
            BACHI
        ),

        KOTO = register("koto", () ->
            new KotoBlockItem(
                ModBlocks.KOTO.get(), new Properties().stacksTo(1)
            ),
            DEFAULT_INSTRUMENT_BLOCK_TABS
        ),

        MICROPHONE_STAND = register("microphone_stand",
                () ->new MicrophoneStandBlockItem(ModBlocks.MICROPHONE_STAND.get(), new Properties().stacksTo(1)),
                SCCreativeModeTabs.INSTRUMENTS_TAB.getKey()
        ),

        DRUMSET = register(
                "drumset",
                () -> new DrumsetBlockItem(ModBlocks.DRUMSET.get(), new Properties().stacksTo(1)),
                SCCreativeModeTabs.INSTRUMENTS_TAB.getKey()
        ),

        KEYBOARD = register(
                "keyboard",
                () -> new KeyboardBlockItem(ModBlocks.KEYBOARD.get(), new Properties().stacksTo(1)),
                SCCreativeModeTabs.INSTRUMENTS_TAB.getKey()
        ),

        MICROPHONE = instrument("microphone", MicrophoneInstrumentItem::new),

        ELECTRIC_GUITAR = instrument("electric_guitar", HeldStringInstrumentItem::new),

        BASS_GUITAR = instrument("bass_guitar", HeldStringInstrumentItem::new),

        TROMBONE = instrument("trombone", TromboneItem::new),
        SAXOPHONE = instrument("saxophone", SaxophoneItem::new),

        KEYBOARD_STAND = registerBlockItem(
                ModBlocks.KEYBOARD_STAND,
                "keyboard_stand",
                SCCreativeModeTabs.INSTRUMENTS_TAB.getKey()
        ),

        HARP = instrument("harp", InstrumentItem::new),
        CELLO = instrument("cello", HeldStringInstrumentItem::new),
        DOUBLE_BASS = instrument("double_bass", HeldStringInstrumentItem::new),
        STEEL_DRUM = instrument("steel_drum", SteelDrumItem::new),
        CONCERTINA = instrument("concertina", ConcertinaItem::new),
        FLUTE = instrument("flute", FluteItem::new),
        XIAO = instrument("xiao", XiaoItem::new),
        DRUM = instrument("drum", DrumItem::new),
        KALIMBA = instrument("kalimba", KalimbaItem::new),
        OCARINA = instrument("ocarina", OcarinaItem::new),
        ANIMAL_CALL = instrument("animal_call", AnimalCallItem::new),
        SYNTH = instrument("synth", SynthItem::new),
        BELL_CHIMES = instrument("bell_chimes", BellChimesItem::new),
        NOTE_BLOCK_INSTRUMENT = instrument("note_block_instrument", InstrumentItem::new),

        GW2_BASS = instrument("gw2_bass", Gw2BassItem::new),
        GW2_VERDARACH = instrument("gw2_verdarach", Gw2VerdarachItem::new),

        LOOPER = registerBlockItem(
                ModBlocks.LOOPER,
                "looper",
            SCCreativeModeTabs.MUSIC_PRODUCTION_TAB.getKey(),
            CreativeModeTabs.FUNCTIONAL_BLOCKS,CreativeModeTabs.REDSTONE_BLOCKS
        ),
        
        SPEAKER = registerBlockItem(ModBlocks.SPEAKER, "speaker",
            SCCreativeModeTabs.MUSIC_PRODUCTION_TAB.getKey(), CreativeModeTabs.FUNCTIONAL_BLOCKS
        ),

        LOOPER_ADAPTER = register("looper_adapter",
            () -> new LooperAdapterItem(new Properties().stacksTo(1)),
            CreativeModeTabs.REDSTONE_BLOCKS, SCCreativeModeTabs.MUSIC_PRODUCTION_TAB.getKey()
        ),

        SPEAKER_CABLE = register("speaker_cable",
            () -> new SpeakerCableItem(new Properties().stacksTo(1)),
            CreativeModeTabs.REDSTONE_BLOCKS, SCCreativeModeTabs.MUSIC_PRODUCTION_TAB.getKey()
        ),

        RECORD_WRITABLE = register("record_writable", () -> new WritableRecordItem(new Properties()),
            CreativeModeTabs.TOOLS_AND_UTILITIES, SCCreativeModeTabs.MUSIC_PRODUCTION_TAB.getKey()
        ),

        LOOPER_MINECART = register("looper_minecart",
            () -> new ModMinecartItem(LooperMinecart::new, new Properties().stacksTo(1)),
            CreativeModeTabs.TOOLS_AND_UTILITIES, SCCreativeModeTabs.MUSIC_PRODUCTION_TAB.getKey()
        ),
        SPEAKER_MINECART = register("speaker_minecart",
            () -> new ModMinecartItem(SpeakerMinecart::new, new Properties().stacksTo(1)),
            CreativeModeTabs.TOOLS_AND_UTILITIES, SCCreativeModeTabs.MUSIC_PRODUCTION_TAB.getKey()
        )
    ;

    /**
     * Boats carrying a looper or speaker, one for each type of boat (a raft for bamboo), like the chest boats
     */
    public static final Map<Boat.Type, RegistryObject<Item>>
        LOOPER_BOATS = registerBoats("looper", LooperBoat::new),
        SPEAKER_BOATS = registerBoats("speaker", SpeakerBoat::new);

    private static Map<Boat.Type, RegistryObject<Item>> registerBoats(final String carried, final ModBoatItem.BoatFactory factory) {
        final Map<Boat.Type, RegistryObject<Item>> boats = new EnumMap<>(Boat.Type.class);
        for (final Boat.Type type : Boat.Type.values()) {
            final String name = type.getName() + "_" + carried + ((type == Boat.Type.BAMBOO) ? "_raft" : "_boat");
            boats.put(type, register(name,
                () -> new ModBoatItem(type, factory, new Properties().stacksTo(1)),
                CreativeModeTabs.TOOLS_AND_UTILITIES, SCCreativeModeTabs.MUSIC_PRODUCTION_TAB.getKey()
            ));
        }
        return boats;
    }

    /**
     * The order items appear in in each of the mod's own tabs, which is not the order they are registered in.
     * Items a tab holds that are missing here come after these, in registration order
     */
    private static Map<ResourceKey<CreativeModeTab>, List<RegistryObject<Item>>> tabOrders() {
        final List<RegistryObject<Item>> instruments = List.of(
            // Plucked strings, then bowed strings
            GUITAR, UKULELE, ELECTRIC_GUITAR, BASS_GUITAR, GW2_BASS, PIPA, SHAMISEN, BACHI,
            HARP, WINDSONG_LYRE, VINTAGE_LYRE, FLORAL_ZITHER, KOTO,
            VIOLIN, VIOLIN_BOW, CELLO, DOUBLE_BASS,
            // Winds
            FLUTE, XIAO, OCARINA, NIGHTWIND_HORN, ANIMAL_CALL, TROMBONE, SAXOPHONE, GW2_VERDARACH, CONCERTINA,
            // Percussion
            DRUMSET, DRUM, DJEM_DJEM_DRUM, GLORIOUS_DRUM, STEEL_DRUM, KALIMBA, BELL_CHIMES,
            // Keys and vocals
            KEYBOARD, KEYBOARD_STAND, SYNTH, MICROPHONE, MICROPHONE_STAND,
            NOTE_BLOCK_INSTRUMENT
        );

        // The blocks, what goes in and between them, then what carries each block
        final List<RegistryObject<Item>> production = new ArrayList<>(List.of(
            LOOPER, SPEAKER, RECORD_WRITABLE, SPEAKER_CABLE, LOOPER_ADAPTER, LOOPER_MINECART
        ));
        production.addAll(LOOPER_BOATS.values());
        production.add(SPEAKER_MINECART);
        production.addAll(SPEAKER_BOATS.values());

        return Map.of(
            SCCreativeModeTabs.INSTRUMENTS_TAB.getKey(), instruments,
            SCCreativeModeTabs.MUSIC_PRODUCTION_TAB.getKey(), production
        );
    }

    private static ResourceLocation loc(final String path) {
        return new ResourceLocation(SCInstrumentMod.MODID, path);
    }

    /**
     * Registers an instrument item that opens the instrument of the same name, in the default instrument tabs
     */
    private static RegistryObject<Item> instrument(final String name, final Function<OpenInstrumentPacketSender, Item> factory) {
        final ResourceLocation instrumentId = loc(name);
        return register(name, () -> factory.apply((player) -> sendOpenPacket(player, instrumentId)));
    }

    // private static RegistryObject<Item> registerBlockItem(final RegistryObject<Block> block) {
    //     return registerBlockItem(block, DEFAULT_INSTRUMENT_BLOCK_TABS);
    // }
    @SafeVarargs
    private static RegistryObject<Item> registerBlockItem(
            RegistryObject<Block> block,
            String name,
            ResourceKey<CreativeModeTab>... tabs
    ) {
        return register(
                name,
                () -> new BlockItem(block.get(), new Properties()),
                tabs
        );
    }

    private static RegistryObject<Item> register(String name, Supplier<Item> supplier, ResourceKey<CreativeModeTab>[] tabs,
                                                 RegistryObject<Item> appearsBefore) {
        final RegistryObject<Item> item = ITEMS.register(name, supplier);

        for (final ResourceKey<CreativeModeTab> tabKey : tabs) {
            final ArrayList<RegistryObject<Item>> items = getCreativeItems(tabKey);
            if (items.contains(appearsBefore)) {
                items.add(items.indexOf(appearsBefore), item);
            } else {
                items.add(item);
            }
        }

        return item;
    }
    @SafeVarargs
    private static RegistryObject<Item> register(String name, Supplier<Item> supplier, ResourceKey<CreativeModeTab>... tabs) {
        final RegistryObject<Item> item = ITEMS.register(name, supplier);

        for (final ResourceKey<CreativeModeTab> tabKey: tabs) {
            getCreativeItems(tabKey).add(item);
        }

        return item;
    }
    private static RegistryObject<Item> register(String name, Supplier<Item> supplier) {
        return register(name, supplier, DEFAULT_INSTRUMENTS_TABS);
    }

    @SubscribeEvent
    public static void addCreative(final BuildCreativeModeTabContentsEvent event) {
        final ArrayList<RegistryObject<Item>> registered = CREATIVE_TABS_MAP.get(event.getTabKey());
        if (registered == null)
            return;

        final List<RegistryObject<Item>> order = tabOrders().get(event.getTabKey());
        final LinkedHashSet<RegistryObject<Item>> items = new LinkedHashSet<>();
        if (order != null)
            order.stream().filter(registered::contains).forEach(items::add);
        items.addAll(registered);

        event.acceptAll(
            items.stream()
                .map((item) -> new ItemStack(item.get()))
                .toList()
        );
    }

}
