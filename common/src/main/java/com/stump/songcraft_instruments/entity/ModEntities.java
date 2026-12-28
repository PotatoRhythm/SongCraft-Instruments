package com.stump.songcraft_instruments.entity;

import com.stump.songcraft_instruments.entity.vehicle.LooperBoat;
import com.stump.songcraft_instruments.entity.vehicle.LooperMinecart;
import com.stump.songcraft_instruments.entity.vehicle.SpeakerBoat;
import com.stump.songcraft_instruments.entity.vehicle.SpeakerMinecart;
import com.stump.songcraft_instruments.platform.registry.Registrar;
import com.stump.songcraft_instruments.platform.registry.RegistryEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public class ModEntities {
    public static final Registrar<EntityType<?>> ENTITY_TYPES = Registrar.create(Registries.ENTITY_TYPE);
    public static void register() {
        ENTITY_TYPES.register();
    }

    // Sized and tracked like the vanilla boats and minecarts
    public static final RegistryEntry<EntityType<LooperBoat>> LOOPER_BOAT = ENTITY_TYPES.register("looper_boat", () ->
        EntityType.Builder.<LooperBoat>of(LooperBoat::new, MobCategory.MISC)
            .sized(1.375F, 0.5625F).clientTrackingRange(10)
            .build("looper_boat")
    );
    public static final RegistryEntry<EntityType<SpeakerBoat>> SPEAKER_BOAT = ENTITY_TYPES.register("speaker_boat", () ->
        EntityType.Builder.<SpeakerBoat>of(SpeakerBoat::new, MobCategory.MISC)
            .sized(1.375F, 0.5625F).clientTrackingRange(10)
            .build("speaker_boat")
    );
    public static final RegistryEntry<EntityType<LooperMinecart>> LOOPER_MINECART = ENTITY_TYPES.register("looper_minecart", () ->
        EntityType.Builder.<LooperMinecart>of(LooperMinecart::new, MobCategory.MISC)
            .sized(0.98F, 0.7F).clientTrackingRange(8)
            .build("looper_minecart")
    );
    public static final RegistryEntry<EntityType<SpeakerMinecart>> SPEAKER_MINECART = ENTITY_TYPES.register("speaker_minecart", () ->
        EntityType.Builder.<SpeakerMinecart>of(SpeakerMinecart::new, MobCategory.MISC)
            .sized(0.98F, 0.7F).clientTrackingRange(8)
            .build("speaker_minecart")
    );
}
