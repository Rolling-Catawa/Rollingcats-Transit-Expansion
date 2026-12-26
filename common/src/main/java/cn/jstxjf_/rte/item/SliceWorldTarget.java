package cn.jstxjf_.rte.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.mtr.mod.block.BlockNode;

public record SliceWorldTarget(Level level) implements SlicePlan.Target {

    @Override
    public BlockState stateAt(BlockPos pos) {
        return level.getBlockState(pos);
    }

    @Override
    public boolean isProtected(BlockPos pos) {
        return level.getBlockEntity(pos) != null || level.getBlockState(pos).getBlock() instanceof BlockNode;
    }

    @Override
    public void place(BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, state);
    }
}
