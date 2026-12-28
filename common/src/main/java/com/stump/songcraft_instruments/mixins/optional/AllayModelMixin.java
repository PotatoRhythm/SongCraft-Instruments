package com.stump.songcraft_instruments.mixins.optional;

import com.stump.songcraft_instruments.entity.performer.IBandAllay;
import net.minecraft.client.model.AllayModel;
import net.minecraft.world.entity.animal.allay.Allay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Has allays playing along with a looper sway together: their dancing sway, bobbing, wing beats and arm swings,
 * which the model times by each allay's own age, are timed by the world's clock instead, as their spins are
 * (see {@link AllayMixin}). Their wing beats are also set off by how far each has flown, which is left out.
 */
@Mixin(AllayModel.class)
public abstract class AllayModelMixin {

    /**
     * The world's clock is wrapped to this many ticks, so the age stays small enough for floats to keep it smooth.
     * Each of the model's swings (18, 40 and 45 ticks long) loops a whole number of times in it, so the wrap doesn't show.
     */
    @Unique
    private static final int songcraft_instruments$SWAY_LOOP = 360;

    @Unique
    private boolean songcraft_instruments$posingInSync;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/animal/allay/Allay;FFFFF)V", at = @At("HEAD"),
        cancellable = true, require = 0)
    private void songcraft_instruments$swayInSync(Allay pEntity, float pLimbSwing, float pLimbSwingAmount,
                                                 float pAgeInTicks, float pNetHeadYaw, float pHeadPitch, CallbackInfo ci) {
        if (songcraft_instruments$posingInSync || !(pEntity instanceof IBandAllay band) || !band.songcraft_instruments$playsAlong())
            return;

        // Poses the allay again as though it were as old as the world's clock (wrapped). The model takes the partial tick
        // from its age less its tick count, so the tick count is moved along with it while it's posed
        final int offset = (int) (pEntity.level().getGameTime() % songcraft_instruments$SWAY_LOOP) - pEntity.tickCount;
        final int tickCount = pEntity.tickCount;
        songcraft_instruments$posingInSync = true;
        pEntity.tickCount = tickCount + offset;
        try {
            ((AllayModel) (Object) this).setupAnim(pEntity, 0, pLimbSwingAmount, pAgeInTicks + offset,
                pNetHeadYaw, pHeadPitch);
        } finally {
            pEntity.tickCount = tickCount;
            songcraft_instruments$posingInSync = false;
        }
        ci.cancel();
    }
}
