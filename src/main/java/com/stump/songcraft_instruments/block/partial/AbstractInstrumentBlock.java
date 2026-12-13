package com.stump.songcraft_instruments.block.partial;

import com.stump.songcraft_instruments.block.partial.client.IClientArmPoseProvider;
import com.stump.songcraft_instruments.capability.instrumentOpen.InstrumentOpenProvider;
import com.stump.songcraft_instruments.client.ModArmPose;
import com.stump.songcraft_instruments.networking.packet.instrument.util.InstrumentPacketUtil;
import com.stump.songcraft_instruments.render.util.InstrumentDyeColors;
import com.stump.songcraft_instruments.util.LooperUtil;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public abstract class AbstractInstrumentBlock extends BaseEntityBlock {

    public AbstractInstrumentBlock(Properties pProperties) {
        super(pProperties);

        if (!FMLEnvironment.dist.isDedicatedServer())
            initClientBlockUseAnim((pose) -> clientBlockArmPose = pose);
    }

    
    // Abstract implementations

    /**
     * A server-side event fired when the player has interacted with the instrument.
     * It should send a packet to the given player for opening this instrument's screen.
     */
    protected abstract void onInstrumentOpen(final ServerPlayer player);
    @Override
    public abstract InstrumentBlockEntity newBlockEntity(BlockPos pPos, BlockState pState);

    
    /**
     * An instance of {@link IClientArmPoseProvider} as defined in {@link AbstractInstrumentBlock#initClientBlockUseAnim}
     */
    private Object clientBlockArmPose;
    protected void initClientBlockUseAnim(final Consumer<ArmPose> consumer) {
        consumer.accept(ModArmPose.PLAYING_BLOCK_INSTRUMENT);
    }

    @OnlyIn(Dist.CLIENT)
    public ArmPose getClientBlockArmPose() {
        return (ArmPose)clientBlockArmPose;
    }


    @Override
    public InteractionResult use(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand,
                                 BlockHitResult pHit) {
        InteractionResult dyeResult =
                tryApplyDye(pLevel, pPos, pPlayer, pHand);

        if (dyeResult != null)
            return dyeResult;

        if (pLevel.isClientSide)
            return InteractionResult.CONSUME;

        final BlockEntity be = pLevel.getBlockEntity(pPos);
        if (!(be instanceof InstrumentBlockEntity))
            return InteractionResult.FAIL;

        if (InstrumentPacketUtil.sendOpenPacket((ServerPlayer)pPlayer, this::onInstrumentOpen, pPos)) {
            ((InstrumentBlockEntity)be).users.add(pPlayer.getUUID());
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.FAIL;
    }

    @Override
    public void onRemove(BlockState pState, Level pLevel, BlockPos pPos, BlockState pNewState, boolean pMovedByPiston) {
        final BlockEntity be = pLevel.getBlockEntity(pPos);
        if (!(be instanceof InstrumentBlockEntity)) {
            super.onRemove(pState, pLevel, pPos, pNewState, pMovedByPiston);
            return;
        }


        if (!pLevel.isClientSide && isInstrumentRemoved(pState, pNewState)) {
            closeForUsers((InstrumentBlockEntity)be, pLevel, pPos);

            // The instrument is gone (not just changing state); disconnect it from its looper
            if (!pState.is(pNewState.getBlock()))
                LooperUtil.disconnectBlockInstrument(pLevel, be);
        }

        super.onRemove(pState, pLevel, pPos, pNewState, pMovedByPiston);
    }

    /**
     * @return Whether the change from {@code state} to {@code newState} takes away the playable instrument,
     * closing it for whoever is playing it. By default, only when the block is replaced by another.
     */
    protected boolean isInstrumentRemoved(final BlockState state, final BlockState newState) {
        return !state.is(newState.getBlock());
    }

    /**
     * Closes the instrument for the online players who still have it open. Server only.
     * Players who have since logged out, left the dimension or opened something else are left alone.
     */
    private static void closeForUsers(final InstrumentBlockEntity ibe, final Level level, final BlockPos pos) {
        if (level.getServer() == null)
            return;

        for (final UUID user : List.copyOf(ibe.users)) {
            final ServerPlayer player = level.getServer().getPlayerList().getPlayer(user);
            if (player == null || player.level() != level || !InstrumentOpenProvider.isOpen(player)
                    || InstrumentOpenProvider.isItem(player) || !pos.equals(InstrumentOpenProvider.getBlockPos(player)))
                continue;

            InstrumentPacketUtil.setInstrumentClosed(player);
        }
        ibe.users.clear();
    }

    protected InteractionResult tryApplyDye(Level level, BlockPos pos, Player player, InteractionHand hand) {

        ItemStack stack = player.getItemInHand(hand);

        if (!(stack.getItem() instanceof DyeItem dye))
            return null;

        if (!level.isClientSide) {
            BlockEntity be = level.getBlockEntity(pos);

            if (be instanceof InstrumentBlockEntity instrument) {
                DyeColor dyeColor = dye.getDyeColor();
                int rgb = InstrumentDyeColors.getColor(dyeColor);

                instrument.setDyeColor(rgb);

                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public BlockPos getInstrumentPos(Level level, BlockPos pos) {
        return pos;
    }
}
