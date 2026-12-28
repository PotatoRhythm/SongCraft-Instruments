package com.stump.songcraft_instruments.mixins.optional;

import com.stump.songcraft_instruments.entity.performer.AllayBand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.animal.allay.AllayAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Keeps allays playing along with a looper from following their player (or flying to their liked note block)
 * while they play: their brain would otherwise head there every tick, pulling them out of their place in the band
 * whenever that place is out of reach, as it is while a looper carried by a moving minecart or boat moves on
 * (see {@link AllayBand#stayWithBand}). They go back to their player once they're done.
 */
@Mixin(AllayAi.class)
public abstract class AllayAiMixin {

    @Inject(method = "getItemDepositPosition", at = @At("HEAD"), cancellable = true, require = 0)
    private static void songcraft_instruments$stayWithBand(LivingEntity entity,
                                                           CallbackInfoReturnable<Optional<PositionTracker>> cir) {
        if ((entity instanceof Mob mob) && AllayBand.isPlayingAlong(mob))
            cir.setReturnValue(Optional.empty());
    }
}
