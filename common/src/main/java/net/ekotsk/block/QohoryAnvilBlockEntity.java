package net.ekotsk.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class QohoryAnvilBlockEntity extends BlockEntity {
    public QohoryAnvilBlockEntity(BlockPos blockPos, BlockState blockState) {
        super(ModBlockEntities.QOHORY_ANVIL_ENTITY.get(), blockPos, blockState);
    }
}
