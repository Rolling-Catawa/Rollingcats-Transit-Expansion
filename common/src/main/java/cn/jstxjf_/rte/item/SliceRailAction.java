package cn.jstxjf_.rte.item;

import cn.jstxjf_.rte.data.RailExtraSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.mtr.core.data.Rail;
import org.mtr.core.tool.Utilities;
import org.mtr.mapping.holder.ServerPlayerEntity;
import org.mtr.mapping.holder.ServerWorld;
import org.mtr.mapping.mapper.TextHelper;
import org.mtr.mod.data.RailAction;
import org.mtr.mod.data.RailActionType;

import java.util.UUID;

public class SliceRailAction extends RailAction {

    private static final int COLOR = 0x47FEC4;

    private final net.minecraft.server.level.ServerLevel nativeWorld;
    private final UUID uuid;
    private final String playerName;
    private final SlicePlan plan;
    private final SliceWorldTarget target;

    public SliceRailAction(ServerWorld serverWorld, ServerPlayerEntity player, Rail rail, CompoundCreatorLogic.SliceTask task, BlockPos firstNode) {
        //#if MC>=12101
        //$$ super(serverWorld.data, player.data, RailActionType.BRIDGE, rail, 0, 0, null);
        //#else
        super(serverWorld, player, RailActionType.BRIDGE, rail, 0, 0, null);
        //#endif
        this.nativeWorld = (net.minecraft.server.level.ServerLevel) serverWorld.data;
        this.uuid = player.getUuid();
        this.playerName = player.getName().getString();
        final boolean reversed = SlicePlan.startsAtFarEnd((RailExtraSupplier) (Object) rail, firstNode);
        this.target = new SliceWorldTarget(nativeWorld);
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
            if (plan.advance(target)) {
                sendProgressMessage(100);
                return true;
            }
        }

        sendProgressMessage((float) Utilities.round(100 * plan.distance() / Math.max(plan.railLength(), 0.1), 1));
        return false;
    }

    private void sendProgressMessage(float percentage) {
        final net.minecraft.world.entity.player.Player player = nativeWorld.getPlayerByUUID(uuid);
        if (player != null) {
            player.displayClientMessage(Component.translatable("gui.mtr.percentage_complete_slice", percentage), true);
        }
    }
}
