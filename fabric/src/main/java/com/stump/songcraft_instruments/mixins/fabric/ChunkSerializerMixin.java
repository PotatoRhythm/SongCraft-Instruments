package com.stump.songcraft_instruments.mixins.fabric;

import com.stump.songcraft_instruments.event.CommonHooks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tells of the data of chunks loaded, which Fabric's own event doesn't have
 */
@Mixin(ChunkSerializer.class)
public abstract class ChunkSerializerMixin {
    @Inject(method = "read", at = @At("RETURN"))
    private static void songcraft_instruments$onRead(final ServerLevel level, final PoiManager poiManager, final ChunkPos pos,
                                                     final CompoundTag tag, final CallbackInfoReturnable<ProtoChunk> cir) {
        // Only chunks that are fully generated
        if (cir.getReturnValue() instanceof ImposterProtoChunk)
            CommonHooks.onChunkLoad(tag);
    }
}
