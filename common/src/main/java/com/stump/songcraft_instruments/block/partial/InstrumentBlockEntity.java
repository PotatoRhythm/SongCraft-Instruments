package com.stump.songcraft_instruments.block.partial;

import com.stump.songcraft_instruments.block.blockentity.BlockNames;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Nameable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class InstrumentBlockEntity extends BlockEntity implements Nameable {

    public Set<UUID> users = new HashSet<UUID>();

    public InstrumentBlockEntity(BlockEntityType<?> pType, BlockPos pPos, BlockState pBlockState) {
        super(pType, pPos, pBlockState);
        dyeColor = getDefaultDyeColor();
    }

    private int dyeColor;
    private @Nullable Component customName;

    /** The colour Dyeable bones show until the instrument is dyed. White leaves the texture as painted. */
    public int getDefaultDyeColor() {
        return 0xFFFFFF;
    }

    public int getDyeColor() {
        return dyeColor;
    }

    public void setDyeColor(int color) {
        dyeColor = color;

        setChanged();

        if (level != null) {
            level.sendBlockUpdated(worldPosition,
                    getBlockState(),
                    getBlockState(),
                    Block.UPDATE_ALL);
        }
    }

    //#region The name given to the instrument on an anvil, for it to keep when it is broken

    @Override
    public Component getName() {
        return (customName != null) ? customName : getBlockState().getBlock().getName();
    }
    @Override
    public @Nullable Component getCustomName() {
        return customName;
    }
    public void setCustomName(@Nullable Component name) {
        customName = name;
        setChanged();
    }

    //#endregion

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);

        tag.putInt("DyeColor", dyeColor);
        BlockNames.save(tag, customName);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);

        dyeColor = tag.contains("DyeColor") ? tag.getInt("DyeColor") : getDefaultDyeColor();
        customName = BlockNames.load(tag);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    // Overrides on Forge. Elsewhere, block entities load their update tag all the same
    public void handleUpdateTag(CompoundTag tag) {
        load(tag);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // Overrides on Forge
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        handleUpdateTag(pkt.getTag());
    }

    /**
     * @return What the block entity's renderer draws to, for it to be drawn whenever any of that is in view.
     * Null for just the block itself
     */
    public @Nullable AABB getRenderBounds() {

        // Only expand controller block entities
        if (level != null &&
                getBlockState().getBlock() instanceof MultiblockInstrumentBlock multiblock) {

            return calculateRenderBounds(multiblock);
        }

        return null;
    }


    private AABB calculateRenderBounds(MultiblockInstrumentBlock multiblock) {

        BlockPos min = worldPosition;
        BlockPos max = worldPosition;

        for (BlockPos offset : multiblock.getLayoutOffsets()) {

            BlockPos part = worldPosition.offset(
                    multiblock.rotate(
                            getBlockState().getValue(MultiblockInstrumentBlock.FACING),
                            offset
                    )
            );

            min = new BlockPos(
                    Math.min(min.getX(), part.getX()),
                    Math.min(min.getY(), part.getY()),
                    Math.min(min.getZ(), part.getZ())
            );

            max = new BlockPos(
                    Math.max(max.getX(), part.getX()),
                    Math.max(max.getY(), part.getY()),
                    Math.max(max.getZ(), part.getZ())
            );
        }


        return new AABB(min, max.offset(1,1,1));
    }
}
