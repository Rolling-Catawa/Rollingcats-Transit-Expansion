package cn.jstxjf_.rte.item;

import cn.jstxjf_.rte.data.RailExtraSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import org.mtr.core.data.Rail;
import org.mtr.core.tool.Utilities;
import org.mtr.mapping.holder.ServerPlayerEntity;
import org.mtr.mapping.holder.ServerWorld;
import org.mtr.mapping.mapper.TextHelper;
import org.mtr.mod.block.BlockNode;
import org.mtr.mod.data.RailAction;
import org.mtr.mod.data.RailActionType;

import java.util.UUID;

public class SliceRailAction extends RailAction implements SlicePlan.Target {

    private static final int COLOR = 0x47FEC4;

    private final net.minecraft.server.level.ServerLevel nativeWorld;
    private final UUID uuid;
    private final String playerName;
    private final SlicePlan plan;

    public SliceRailAction(ServerWorld serverWorld, ServerPlayerEntity player, Rail rail, CompoundCreatorLogic.SliceTask task) {
        //#if MC>=12101
        //$$ super(serverWorld.data, player.data, RailActionType.BRIDGE, rail, 0, 0, null);
        //#else
        super(serverWorld, player, RailActionType.BRIDGE, rail, 0, 0, null);
        //#endif
        this.nativeWorld = (net.minecraft.server.level.ServerLevel) serverWorld.data;
        this.uuid = player.getUuid();
        this.playerName = player.getName().getString();
        final boolean reversed = SlicePlan.walksAgainstRail(
            (RailExtraSupplier) (Object) rail, (net.minecraft.world.entity.player.Player) (Object) player.data);
        this.plan = new SlicePlan(rail, task, reversed, nativeWorld.getMinBuildHeight());
    }

    @Override
    public String getDescription() {
        return TextHelper.translatable("gui.mtr.rail_action_slice", playerName, Utilities.round(plan.railLength(), 1)).getString();
    }

    @Override
    public int getColor() {
        return COLOR;
    }

    @Override
    public boolean build() {
        final long startTime = System.currentTimeMillis();
        while (System.currentTimeMillis() - startTime < 2) {
            if (plan.advance(this)) {
                sendProgressMessage(100);
                return true;
            }
        }

        sendProgressMessage((float) Utilities.round(100 * plan.distance() / Math.max(plan.railLength(), 0.1), 1));
        return false;
    }

    @Override
    public BlockState stateAt(BlockPos pos) {
        return nativeWorld.getBlockState(pos);
    }

    @Override
    public boolean isProtected(BlockPos pos) {
        return nativeWorld.getBlockEntity(pos) != null || nativeWorld.getBlockState(pos).getBlock() instanceof BlockNode;
    }

    @Override
    public void place(BlockPos pos, BlockState state) {
        nativeWorld.setBlockAndUpdate(pos, state);
    }

    private void sendProgressMessage(float percentage) {
        final net.minecraft.world.entity.player.Player player = nativeWorld.getPlayerByUUID(uuid);
        if (player != null) {
            player.displayClientMessage(Component.translatable("gui.mtr.percentage_complete_slice", percentage), true);
        }
    }
}
