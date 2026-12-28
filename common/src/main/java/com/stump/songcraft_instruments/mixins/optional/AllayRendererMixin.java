package com.stump.songcraft_instruments.mixins.optional;

import com.stump.songcraft_instruments.client.mob.VanillaAllayLook;
import net.minecraft.client.renderer.entity.AllayRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.allay.Allay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives allays drawn with vanilla's model for their instrument the texture that goes with it (see {@link VanillaAllayLook}) */
@Mixin(AllayRenderer.class)
public abstract class AllayRendererMixin {

    @Inject(method = "getTextureLocation(Lnet/minecraft/world/entity/animal/allay/Allay;)Lnet/minecraft/resources/ResourceLocation;",
        at = @At("RETURN"), cancellable = true, require = 0)
    private void songcraft_instruments$vanillaTexture(Allay entity, CallbackInfoReturnable<ResourceLocation> cir) {
        if (((AllayRenderer) (Object) this).getModel() == VanillaAllayLook.model())
            cir.setReturnValue(VanillaAllayLook.texture(cir.getReturnValue()));
    }
}
