package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.data.GangwayPolicy;
import cn.jstxjf_.rte.render.train.ConnectionOwner;
import org.mtr.core.tool.Vector;
import org.mtr.mod.render.RenderVehicles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = RenderVehicles.PreviousConnectionPositions.class, remap = false)
public abstract class PreviousConnectionPositionsMixin implements ConnectionOwner {

    @Shadow
    private Vector position1;
    @Shadow
    private Vector position2;
    @Shadow
    private Vector position3;
    @Shadow
    private Vector position4;

    @Unique
    private int rte$carNumber = GangwayPolicy.NO_CAR;

    @Override
    public void rte$enterCar(int carNumber) {
        if (GangwayPolicy.isStaleConnection(rte$carNumber, carNumber)) {
            position1 = null;
            position2 = null;
            position3 = null;
            position4 = null;
        }
        rte$carNumber = carNumber;
    }
}
