package com.stump.songcraft_instruments.mixins.fabric.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.stump.songcraft_instruments.fabric.client.InstrumentKeyMapping;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

/**
 * Keeps the keys of instruments apart from the game's. The game only knows one key mapping for each key,
 * so an instrument's would otherwise keep the game's own on the same key from working.
 */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    private static final String PUT = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;";

    /** The second is the one by key; the first is by name */
    @WrapOperation(method = "<init>(Ljava/lang/String;Lcom/mojang/blaze3d/platform/InputConstants$Type;ILjava/lang/String;)V",
        at = @At(value = "INVOKE", target = PUT, ordinal = 1, remap = false))
    private Object songcraft_instruments$putNew(final Map<Object, Object> mappings, final Object key, final Object mapping,
                                                final Operation<Object> original) {
        return (mapping instanceof InstrumentKeyMapping) ? null : original.call(mappings, key, mapping);
    }
    @WrapOperation(method = "resetMapping", at = @At(value = "INVOKE", target = PUT, remap = false))
    private static Object songcraft_instruments$putAgain(final Map<Object, Object> mappings, final Object key, final Object mapping,
                                                         final Operation<Object> original) {
        return (mapping instanceof InstrumentKeyMapping) ? null : original.call(mappings, key, mapping);
    }

    @ModifyReturnValue(method = "same", at = @At("RETURN"))
    private boolean songcraft_instruments$same(final boolean original, final KeyMapping other) {
        return original && (((Object) this instanceof InstrumentKeyMapping) == (other instanceof InstrumentKeyMapping));
    }
}
