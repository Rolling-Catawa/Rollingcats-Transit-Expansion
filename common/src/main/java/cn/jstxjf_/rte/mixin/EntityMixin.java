package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.util.RailCollisionManager;
import cn.jstxjf_.rte.util.OrientedBox;
import cn.jstxjf_.rte.util.OrientedCollider;
import cn.jstxjf_.rte.util.TrainCollisionManager;
import net.minecraft.world.entity.Entity;
//#if MC>=11904
import net.minecraft.world.entity.Interaction;
//#endif
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(Entity.class)
public abstract class EntityMixin {

    @Shadow
    private static Vec3 collideWithShapes(Vec3 movement, AABB box, List<VoxelShape> shapes) {
        throw new AssertionError();
    }

    @Inject(method = "collideBoundingBox", at = @At("RETURN"), cancellable = true)
    private static void rte$collideWithRailBoxes(Entity entity, Vec3 movement, AABB box, Level level,
                                                  List<VoxelShape> entityShapes, CallbackInfoReturnable<Vec3> cir) {
        //#if MC>=11904
        if (entity == null || entity.noPhysics || entity.isSpectator() || entity instanceof Interaction) {
        //#else
        //$$ if (entity == null || entity.noPhysics || entity.isSpectator()) {
        //#endif
            return;
        }
        final Vec3 vanilla = cir.getReturnValue();
        if (vanilla == null) {
            return;
        }
        final AABB query = box.expandTowards(vanilla).inflate(0.5);
        final List<OrientedBox> railBoxes = RailCollisionManager.getBoxes(level, query);
        final List<OrientedBox> trainBoxes = level != null && level.isClientSide()
            ? TrainCollisionManager.getClientBoxes(entity, query)
            : List.of();
        if (railBoxes.isEmpty() && trainBoxes.isEmpty()) {
            return;
        }
        final List<OrientedBox> boxes = new ArrayList<>(railBoxes.size() + trainBoxes.size());
        boxes.addAll(railBoxes);
        boxes.addAll(trainBoxes);
        final double[] clipped = OrientedCollider.collide(vanilla.x, vanilla.y, vanilla.z, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, boxes);
        if (clipped[0] == vanilla.x && clipped[1] == vanilla.y && clipped[2] == vanilla.z) {
            return;
        }
        final Vec3 adjusted = new Vec3(clipped[0], clipped[1], clipped[2]);
        if (level == null) {
            cir.setReturnValue(adjusted);
            return;
        }
        final List<VoxelShape> blocks = new ArrayList<>();
        level.getBlockCollisions(entity, box.expandTowards(adjusted)).forEach(blocks::add);
        cir.setReturnValue(blocks.isEmpty() ? adjusted : collideWithShapes(adjusted, box, blocks));
    }
}
