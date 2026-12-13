package com.stump.songcraft_instruments.mixins.optional;

import com.stump.songcraft_instruments.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets parrots dance to a playing looper the way they dance to a jukebox.
 * <p>Only adds onto {@code aiStep}, so it stacks with other mods' injections here.
 * Should another mod replace the method altogether, this is skipped rather than failing, and parrots just
 * don't dance to loopers. The tail does nothing unless the head ran this tick.</p>
 */
@Mixin(Parrot.class)
public abstract class ParrotMixin extends Entity {

    public ParrotMixin(EntityType<?> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    @Shadow
    private BlockPos jukebox;
    @Shadow
    private boolean partyParrot;

    @Unique
    private boolean songcraft_instruments$isLooper;
    @Unique
    private BlockPos songcraft_instruments$jukeboxBefore;
    @Unique
    private boolean songcraft_instruments$partiedBefore;

    @Inject(method = "aiStep()V", at = @At("HEAD"), require = 0)
    private void songcraft_instruments$rememberLooper(CallbackInfo ci) {
        songcraft_instruments$jukeboxBefore = jukebox;
        songcraft_instruments$isLooper = (jukebox != null) && level().getBlockState(jukebox).is(ModBlocks.LOOPER.get());
        songcraft_instruments$partiedBefore = partyParrot;
    }

    @Inject(method = "aiStep()V", at = @At("TAIL"), require = 0)
    private void songcraft_instruments$keepDancingToLooper(CallbackInfo ci) {
        if (!songcraft_instruments$isLooper)
            return;
        songcraft_instruments$isLooper = false;

        // If the parrot is not dancing to the looper, it means it has stopped playing
        if (!songcraft_instruments$partiedBefore)
            jukebox = null;
        else if (songcraft_instruments$jukeboxBefore.closerToCenterThan(position(), 3.46)) {
            partyParrot = true;
            jukebox = songcraft_instruments$jukeboxBefore;
        }
    }
}
