package com.stump.songcraft_instruments.fabric;

import com.stump.songcraft_instruments.capability.InstrumentOpen;
import com.stump.songcraft_instruments.capability.RecordingCapability;
import net.minecraft.nbt.CompoundTag;

/**
 * The data the mod keeps of players, saved along with them. Mixed into players.
 */
public interface PlayerData {
    String TAG = "songcraft_instruments:player";

    String
        INSTRUMENT_OPEN_TAG = "songcraft_instruments:instrument_caps",
        RECORDING_TAG = "songcraft_instruments:emi_caps"
    ;

    InstrumentOpen songcraft_instruments$getInstrumentOpen();
    RecordingCapability songcraft_instruments$getRecordingData();

    static void save(final PlayerData data, final CompoundTag playerTag) {
        final CompoundTag instrumentOpen = new CompoundTag(), recording = new CompoundTag();
        data.songcraft_instruments$getInstrumentOpen().saveNBTData(instrumentOpen);
        data.songcraft_instruments$getRecordingData().saveNBTData(recording);

        final CompoundTag tag = new CompoundTag();
        tag.put(INSTRUMENT_OPEN_TAG, instrumentOpen);
        tag.put(RECORDING_TAG, recording);
        playerTag.put(TAG, tag);
    }
    static void load(final PlayerData data, final CompoundTag playerTag) {
        final CompoundTag tag = playerTag.getCompound(TAG);

        if (tag.contains(INSTRUMENT_OPEN_TAG, CompoundTag.TAG_COMPOUND))
            data.songcraft_instruments$getInstrumentOpen().loadNBTData(tag.getCompound(INSTRUMENT_OPEN_TAG));
        if (tag.contains(RECORDING_TAG, CompoundTag.TAG_COMPOUND))
            data.songcraft_instruments$getRecordingData().loadNBTData(tag.getCompound(RECORDING_TAG));
    }
}
