package com.stump.songcraft_instruments.entity;

import com.stump.songcraft_instruments.SCInstrumentMod;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Has wolves listening to music tilt their heads now and then, as they do when begging for a bone:
 * a tilt of 1 to 2 seconds, then 10 to 20 seconds upright before the next. Server side.
 * <p>Only takes a tilt back if it gave it, so it leaves begging alone.</p>
 * @see MusicListeners
 */
@EventBusSubscriber(bus = Bus.FORGE, modid = SCInstrumentMod.MODID)
public abstract class ListeningWolves {

    private static final int MIN_TILT_TICKS = 20, MAX_TILT_TICKS = 40, MIN_UPRIGHT_TICKS = 200, MAX_UPRIGHT_TICKS = 400;

    /**
     * A wolf's tilt to music
     * @param tiltEnd The game time the current tilt ends at, or -1 if it's upright
     * @param nextTilt The earliest game time the next tilt may start at
     */
    private record Tilt(long tiltEnd, long nextTilt) {}

    /** The wolves that tilted their heads to music, until they forget it */
    private static final Map<Wolf, Tilt> TILTS = new WeakHashMap<>();


    @SubscribeEvent
    public static void onLivingTick(final LivingTickEvent event) {
        if (!(event.getEntity() instanceof Wolf wolf) || wolf.level().isClientSide)
            return;

        final long now = wolf.level().getGameTime();
        final boolean listening = !wolf.isAngry() && (wolf instanceof IMusicListener listener) && listener.songcraft_instruments$isListening();
        final Tilt tilt = TILTS.get(wolf);

        if ((tilt != null) && (tilt.tiltEnd >= 0)) {
            if (!listening || (now >= tilt.tiltEnd)) {
                wolf.setIsInterested(false);
                TILTS.put(wolf, new Tilt(-1, tilt.nextTilt));
            }
        } else if (listening && ((tilt == null) || (now >= tilt.nextTilt)) && !wolf.isInterested()) {
            wolf.setIsInterested(true);
            final long tiltEnd = now + Mth.nextInt(wolf.getRandom(), MIN_TILT_TICKS, MAX_TILT_TICKS);
            TILTS.put(wolf, new Tilt(tiltEnd, tiltEnd + Mth.nextInt(wolf.getRandom(), MIN_UPRIGHT_TICKS, MAX_UPRIGHT_TICKS)));
        } else if ((tilt != null) && !listening && (now >= tilt.nextTilt)) {
            // Long done listening: nothing left to remember
            TILTS.remove(wolf);
        }
    }
}
