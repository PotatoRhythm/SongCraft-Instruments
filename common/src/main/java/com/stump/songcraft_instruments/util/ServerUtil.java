package com.stump.songcraft_instruments.util;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

public class ServerUtil {
    // Minecraft only marks it deprecated. It does not load the chunk, which is what matters here
    @SuppressWarnings("deprecation")
    public static boolean isMaliciousPos(final Player player, final CompoundTag looperTag) {
        final BlockPos looperPos = LooperUtil.getLooperPos(looperTag);
        // A tag without a position is invalid rather than malicious: looking the looper up drops it
        return (looperPos != null) && !player.level().hasChunkAt(looperPos);
    }
}
