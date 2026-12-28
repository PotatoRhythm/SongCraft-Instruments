package com.stump.songcraft_instruments.client.midi;

import com.mojang.logging.LogUtils;
import com.stump.songcraft_instruments.client.ClientEvents;
import com.stump.songcraft_instruments.client.config.ModClientConfigs;
import com.stump.songcraft_instruments.client.gui.instrument.partial.InstrumentScreen;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import javax.sound.midi.*;
import javax.sound.midi.MidiDevice.Info;

public abstract class MidiController {
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final LinkedHashMap<MidiDevice.Info, MidiDevice> DEVICES = new LinkedHashMap<>();

    private static MidiDevice currDevice;
    private static Transmitter deviceTransmitter;
    private static Info info;
    private static volatile boolean isTransmitting = false;

    public static void reloadDevices() {
        LOGGER.info("Reloading MIDI devices...");
        DEVICES.clear();

        final MidiDevice.Info[] infos = MidiSystem.getMidiDeviceInfo();
        knownDevices = namesOf(infos);

        for (final Info info : infos) {
            final MidiDevice device;

            try {
                device = MidiSystem.getMidiDevice(info);
            } catch (Exception e) {
                LOGGER.error("Unexpected error occurred while trying to obtain MIDI device " + info.getName().strip(), e);
                continue;
            }

            if (device.getMaxTransmitters() == 0) {
                LOGGER.warn("MIDI device {} cannot transmit MIDI; omitting!", info.getName().strip());
                continue;
            }

            LOGGER.info("Found transmittable MIDI device {}", info.getName().strip());
            DEVICES.put(info, device);
        }

        // The device in use is gone, even if it was plugged back in since
        if ((info != null) && !DEVICES.containsKey(info))
            disconnect();
    }

    /**
     * Reloads the list of MIDI devices only if there are none
     * @return Whether there are still no devices available
     * @see MidiController#reloadDevices
     */
    public static boolean reloadIfEmpty() {
        if (DEVICES.isEmpty())
            reloadDevices();

        return DEVICES.isEmpty();
    }


    public static void loadDevice(final int infoIndex) {
        unloadDevice();

        final Info newInfo = getInfoFromIndex(infoIndex);
        if (newInfo == null) {
            LOGGER.warn("Attempted to load MIDI device #"+infoIndex+", but there is no such device!");
            return;
        }

        info = newInfo;
        currDevice = DEVICES.get(newInfo);
    }
    public static void unloadDevice() {
        if (deviceTransmitter != null)
            deviceTransmitter.close();
        if (currDevice != null)
            currDevice.close();

        deviceTransmitter = null;
        currDevice = null;
        info = null;
        isTransmitting = false;
    }

    /**
     * Unloads the device while playing: the keys held on it are let go,
     * since it won't tell of their release anymore
     */
    private static void disconnect() {
        if (currDevice == null)
            return;

        unloadDevice();
        InstrumentScreen.getCurrentScreen(Minecraft.getInstance())
            .filter(InstrumentScreen::isMidiInstrument)
            .ifPresent((instrument) -> instrument.midiReceiver.releaseAllNotes());
    }

    /**
     * Listens to the chosen device if it's plugged in, and stops listening to any other
     */
    public static void loadByConfigs() {
        if (!ModClientConfigs.MIDI_ENABLED.get()) {
            isDeviceWanted = false;
            disconnect();
            return;
        }

        reloadIfEmpty();

        final int infoIndex = getChosenDevice();
        isDeviceWanted = infoIndex != NO_DEVICE;
        if (isDeviceWanted)
            startWatchingDevices();

        if (infoIndex < 0) {
            disconnect();
            return;
        }

        if (!isLoaded(infoIndex)) {
            disconnect();
            loadDevice(infoIndex);
            openForListen();
        }
    }


    public static boolean isLoaded(final int infoIndex) {
        return isTransmitting && (info != null) && info.equals(getInfoFromIndex(infoIndex));
    }


    //#region Chosen device

    /** Returned in place of a device's index */
    public static final int NO_DEVICE = -1, UNPLUGGED_DEVICE = -2;
    /** Saved as the device's name when none is chosen. An empty name is for configs from before names were saved */
    private static final String NO_DEVICE_NAME = "none";

    /** Windows may number a device by the port it is plugged into, such as "2- USB MIDI" */
    private static final Pattern PORT_NUMBER = Pattern.compile("^\\d+- ");

    /**
     * @return The index of the device chosen in the configs, {@link #NO_DEVICE} if none is,
     * or {@link #UNPLUGGED_DEVICE} if it isn't plugged in at the moment
     */
    public static int getChosenDevice() {
        final String name = ModClientConfigs.MIDI_DEVICE_NAME.get();

        if (name.isEmpty()) {
            final int savedIndex = ModClientConfigs.MIDI_DEVICE_INDEX.get();
            if (getInfoFromIndex(savedIndex) == null)
                return NO_DEVICE;

            // Remember it by name from now on
            chooseDevice(savedIndex);
            return savedIndex;
        }

        if (name.equals(NO_DEVICE_NAME))
            return NO_DEVICE;

        final List<String> names = getDeviceNames();
        if (names.contains(name))
            return names.indexOf(name);

        final int index = names.stream().map(MidiController::withoutPortNumber).toList().indexOf(withoutPortNumber(name));
        return (index != -1) ? index : UNPLUGGED_DEVICE;
    }

    /**
     * Saves the choice of the given device, or of {@link #NO_DEVICE none}
     */
    public static void chooseDevice(final int infoIndex) {
        chooseDevice((getInfoFromIndex(infoIndex) == null) ? NO_DEVICE_NAME : getDeviceNames().get(infoIndex));
    }
    public static void chooseDevice(final String name) {
        ModClientConfigs.MIDI_DEVICE_NAME.set(name);
    }

    /**
     * @return The names the devices are saved by, in order. Further devices of the same name are numbered
     */
    private static List<String> getDeviceNames() {
        final List<String> names = new ArrayList<>();
        final Map<String, Integer> counts = new HashMap<>();

        for (final Info info : DEVICES.keySet()) {
            final String name = nameOf(info);
            final int count = counts.merge(name, 1, Integer::sum);
            names.add((count == 1) ? name : (name + " #" + count));
        }

        return names;
    }

    private static String nameOf(final Info info) {
        return info.getName().strip();
    }
    private static String withoutPortNumber(final String name) {
        return PORT_NUMBER.matcher(name).replaceFirst("");
    }

    //#endregion


    //#region Plugging in and out

    private static final int WATCH_INTERVAL = 1000;
    /** A device that was just plugged in may take a moment before it can be opened */
    private static final int MAX_OPEN_RETRIES = 5;

    private static Thread deviceWatcher;
    /** Whether a device is chosen, plugged in or not */
    private static volatile boolean isDeviceWanted = false;
    /** The names of all MIDI devices, as of when they were last loaded */
    private static volatile List<String> knownDevices = List.of();
    private static volatile int openRetries = 0;

    /**
     * Java doesn't tell of devices being plugged in or out, so look for changes every once in a while.
     * Done outside the render thread, as it may take a while on some systems.
     */
    private static void startWatchingDevices() {
        if (deviceWatcher != null)
            return;

        deviceWatcher = new Thread(MidiController::watchDevices, "SongCraft MIDI device watcher");
        deviceWatcher.setDaemon(true);
        deviceWatcher.start();
    }
    private static void watchDevices() {
        while (true) {
            try {
                Thread.sleep(WATCH_INTERVAL);
                if (!isDeviceWanted)
                    continue;

                if (!knownDevices.equals(namesOf(MidiSystem.getMidiDeviceInfo())))
                    Minecraft.getInstance().execute(MidiController::onDevicesChanged);
                else if ((openRetries > 0) && !isTransmitting) {
                    openRetries--;
                    Minecraft.getInstance().execute(MidiController::loadByConfigs);
                }
            } catch (InterruptedException e) {
                return;
            } catch (Exception e) {
                LOGGER.error("Error looking for MIDI devices", e);
            }
        }
    }

    private static List<String> namesOf(final Info[] infos) {
        return Arrays.stream(infos).map(MidiController::nameOf).toList();
    }

    private static void onDevicesChanged() {
        reloadDevices();
        openRetries = MAX_OPEN_RETRIES;
        loadByConfigs();
    }

    /**
     * @return The names of all MIDI devices as of when they were last loaded, which change as devices are plugged in or out
     */
    public static List<String> getKnownDevices() {
        return knownDevices;
    }

    //#endregion


    public static void openForListen() {
        if (isTransmitting || (currDevice == null))
            return;
            
        try {
            currDevice.open();
            deviceTransmitter = currDevice.getTransmitter();

            deviceTransmitter.setReceiver(new Receiver() {

                @Override
                public void send(MidiMessage message, long timeStamp) {
                    // We only want this to run on the render thread, not the MIDI one.
                    // Don't block the MIDI thread waiting for it, or each note of a chord
                    // would wait for the previous one's frame and get spread across frames.
                    Minecraft.getInstance().execute(() -> {
                        // Caught so that one bad message can't crash the game, but logged so it doesn't go unnoticed
                        try {
                            ClientEvents.onMidiEvent(new MidiEvent(message, timeStamp));
                        } catch (Exception e) {
                            LOGGER.error("Error handling a MIDI message", e);
                        }
                    });
                }

                @Override
                public void close() {
                    // dunno
                }
                
            });

            isTransmitting = true;
        } catch (Exception e) {
            LOGGER.error("Error occurred while opening MIDI device for listen!\nDevice: "+infoAsString(info), e);
        }

    }

    /**
     * @return The device at the given index, or null if there is none
     */
    public static @Nullable Info getInfoFromIndex(final int index) {
        if (index < 0)
            return null;

        return DEVICES.keySet().stream().skip(index).findFirst().orElse(null);
    }

    public static String infoAsString(final Info info) {
        return info.getName().strip() +" - "+ info.getDescription() + " ("+info.getVendor()+")";
    }
    

}
