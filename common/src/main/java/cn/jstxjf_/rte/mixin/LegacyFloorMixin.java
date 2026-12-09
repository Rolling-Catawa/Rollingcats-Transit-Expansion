package cn.jstxjf_.rte.mixin;

import org.mtr.libraries.it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectImmutableList;
import org.mtr.mapping.holder.Box;
import org.mtr.mod.resource.VehicleResource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = VehicleResource.class, remap = false)
public class LegacyFloorMixin {

    private static int rte$logged = 0;

    @ModifyArg(
        method = "getCachedVehicleResource",
        at = @At(
            value = "INVOKE",
            target = "Lorg/mtr/mod/resource/VehicleResourceCache;<init>(Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/ObjectImmutableList;Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/ObjectImmutableList;Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/Object2ObjectOpenHashMap;Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/Object2ObjectOpenHashMap;Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/Object2ObjectOpenHashMap;Lorg/mtr/libraries/it/unimi/dsi/fastutil/objects/Object2ObjectOpenHashMap;)V"
        ),
        index = 0,
        require = 0
    )
    private ObjectImmutableList<Box> rte$synthesiseFloor(ObjectImmutableList<Box> floors, ObjectImmutableList<Box> doorways,
                                                         Object2ObjectOpenHashMap<?, ?> optimizedModels,
                                                         Object2ObjectOpenHashMap<?, ?> optimizedModelsDoorsClosed,
                                                         Object2ObjectOpenHashMap<?, ?> optimizedModelsBogie1,
                                                         Object2ObjectOpenHashMap<?, ?> optimizedModelsBogie2) {
        try {
            if (!cn.jstxjf_.rte.ClientConfig.legacyWalkways && !cn.jstxjf_.rte.ClientConfig.legacyDoorways) {
                return floors;
            }
            if (floors == null || doorways == null || !floors.isEmpty() || doorways.isEmpty()) {
                return floors;
            }
            final Box floor = rte$slabFromDoorways(doorways, ((VehicleResource) (Object) this).getWidth());
            if (floor == null) {
                return floors;
            }
            final List<Box> replacement = new ArrayList<>();
            replacement.add(floor);
            final ObjectImmutableList<Box> synthesised = new ObjectImmutableList<>(replacement);
            if (++rte$logged <= 10) {
                cn.jstxjf_.rte.RTE.LOGGER.info(
                    "[LegacyFloor] floor slab x[{}, {}] y[{}, {}] z[{}, {}] from {} doorways",
                    rte$round(floor.getMinXMapped()), rte$round(floor.getMaxXMapped()),
                    rte$round(floor.getMinYMapped()), rte$round(floor.getMaxYMapped()),
                    rte$round(floor.getMinZMapped()), rte$round(floor.getMaxZMapped()),
                    doorways.size());
            }
            return synthesised;
        } catch (Throwable e) {
            cn.jstxjf_.rte.RTE.LOGGER.warn("[LegacyFloor] synthesis failed", e);
            return floors;
        }
    }

    private static double rte$round(double value) {
        return Math.round(value * 100) / 100.0;
    }

    private static Box rte$slabFromDoorways(ObjectImmutableList<Box> doorways, double width) {
        final List<double[]> boxes = new ArrayList<>();
        for (final Box doorway : doorways) {
            boxes.add(new double[]{doorway.getMinXMapped(), doorway.getMinYMapped(), doorway.getMinZMapped(),
                doorway.getMaxXMapped(), doorway.getMaxYMapped(), doorway.getMaxZMapped()});
        }
        final double[] slab = cn.jstxjf_.rte.util.LegacyFloorSlab.fromDoorways(boxes, width);
        return slab == null ? null : new Box(slab[0], slab[1], slab[2], slab[3], slab[4], slab[5]);
    }
}
