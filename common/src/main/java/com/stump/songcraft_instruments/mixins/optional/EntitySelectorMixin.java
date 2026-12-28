package com.stump.songcraft_instruments.mixins.optional;

import com.stump.songcraft_instruments.entity.performer.IBandAllay;
import com.stump.songcraft_instruments.entity.vehicle.LooperBoat;
import com.stump.songcraft_instruments.entity.vehicle.LooperMinecart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

/**
 * Keeps allays playing along with a looper (see {@link com.stump.songcraft_instruments.entity.performer.AllayBand}) and
 * looper minecarts and boats from pushing each other, so a vehicle carrying a looper passes through the allays
 * hovering in its way rather than slowing down, turning back or picking them up as passengers.
 * Anything else still pushes them about, and they still push it.
 * <p>Both push only what this selects: vehicles run into what's around them, and mobs push what they overlap.
 * Read from the synced playing-along flag, as boats are moved by the client of the player steering them.</p>
 */
@Mixin(EntitySelector.class)
public abstract class EntitySelectorMixin {

    @Inject(method = "pushableBy", at = @At("RETURN"), cancellable = true, require = 0)
    private static void songcraft_instruments$passThroughBand(Entity pusher, CallbackInfoReturnable<Predicate<Entity>> cir) {
        if (isLooperVehicle(pusher))
            cir.setReturnValue(cir.getReturnValue().and((pushed) -> !playsAlong(pushed)));
        else if (playsAlong(pusher))
            cir.setReturnValue(cir.getReturnValue().and((pushed) -> !isLooperVehicle(pushed)));
    }

    private static boolean isLooperVehicle(final Entity entity) {
        return (entity instanceof LooperMinecart) || (entity instanceof LooperBoat);
    }

    private static boolean playsAlong(final Entity entity) {
        return (entity instanceof IBandAllay allay) && allay.songcraft_instruments$playsAlong();
    }
}
