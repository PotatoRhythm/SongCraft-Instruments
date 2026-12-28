package com.stump.songcraft_instruments.mixins.fabric;

import com.stump.songcraft_instruments.capability.InstrumentOpen;
import com.stump.songcraft_instruments.capability.RecordingCapability;
import com.stump.songcraft_instruments.event.CommonHooks;
import com.stump.songcraft_instruments.fabric.PlayerData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin implements PlayerData {
    @Unique
    private final InstrumentOpen songcraft_instruments$instrumentOpen = new InstrumentOpen();
    @Unique
    private final RecordingCapability songcraft_instruments$recordingData = new RecordingCapability();

    @Override
    public InstrumentOpen songcraft_instruments$getInstrumentOpen() {
        return songcraft_instruments$instrumentOpen;
    }
    @Override
    public RecordingCapability songcraft_instruments$getRecordingData() {
        return songcraft_instruments$recordingData;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void songcraft_instruments$load(final CompoundTag tag, final CallbackInfo ci) {
        PlayerData.load(this, tag);
    }
    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void songcraft_instruments$save(final CompoundTag tag, final CallbackInfo ci) {
        PlayerData.save(this, tag);
    }

    /**
     * Before the entity or the item held handle it, but not for spectators. Fabric's own event is called for each
     * packet of an interaction, of which there are two.
     */
    @Inject(method = "interactOn", cancellable = true, at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/world/entity/player/Player;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private void songcraft_instruments$onInteract(final Entity target, final InteractionHand hand,
                                                  final CallbackInfoReturnable<InteractionResult> cir) {
        final Player player = (Player) (Object) this;
        InteractionResult result = CommonHooks.onEntityInteractFirst(player, target, hand);
        if (result == null)
            result = CommonHooks.onEntityInteract(player, target, hand);
        if (result != null)
            cir.setReturnValue(result);
    }
}
