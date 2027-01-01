package com.stump.songcraft_instruments.client.gui.instrument;

import com.stump.songcraft_instruments.SCInstrumentMod;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class InstrumentScreenRegistry {

    private static final HashMap<ResourceLocation, Supplier<? extends InstrumentScreen>> INSTRUMENT_SCREENS = new HashMap<>();

    public static void register(final ResourceLocation instrumentID, Supplier<? extends InstrumentScreen> screenInitiator) {
        INSTRUMENT_SCREENS.put(instrumentID, screenInitiator);
    }
    public static void register(final Map<ResourceLocation, Supplier<? extends InstrumentScreen>> instrumentMap) {
        instrumentMap.forEach(InstrumentScreenRegistry::register);
    }

    /**
     * @return Whether there is an instrument with the given ID, which is that of its item as well
     */
    public static boolean isRegistered(final ResourceLocation instrumentID) {
        return INSTRUMENT_SCREENS.containsKey(instrumentID);
    }

    public static void setScreenByID(final ResourceLocation instrumentID) {
        try {
            Minecraft.getInstance().setScreen(instantiateById(instrumentID));
        } catch (Exception e) {
            SCInstrumentMod.LOGGER.error("Exception thrown trying to open an instrument screen " + instrumentID, e);
        }
    }
    public static InstrumentScreen instantiateById(final ResourceLocation instrumentID) {
        return INSTRUMENT_SCREENS.get(instrumentID).get();
    }

}
