package cn.jstxjf_.rte.mixin;

import cn.jstxjf_.rte.render.RenderUtil;
import net.minecraft.world.phys.AABB;
import org.mtr.data.VehicleExtension;
import org.mtr.libraries.it.unimi.dsi.fastutil.ints.Int2ObjectAVLTreeMap;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectImmutableList;
import org.mtr.model.BuiltVehicleModelHolder;
import org.mtr.render.StoredMatrixTransformations;
import org.mtr.resource.VehicleResource;
import org.mtr.resource.VehicleResourceCache;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.util.Arrays;

@Mixin(value = VehicleResource.class, remap = false)
public class VehicleResourceMixin {

    @Unique
    private static final double RTE_FLOOR_THICKNESS = 0.5;
    @Unique
    private static final double RTE_END_MARGIN = 2.5;
    @Unique
    private static final double RTE_MIN_PLAUSIBLE_FLOOR = 0.5;
    @Unique
    private static final double RTE_MAX_OUTLIER_FRACTION = 0.1;
    @Unique
    private static Field rte$builtModelsField;
    @Unique
    private static Field rte$builtDoorDetailsField;
    @Unique
    private static boolean rte$refreshFailed;

    @Shadow
    @Final
    private Int2ObjectAVLTreeMap<Int2ObjectAVLTreeMap<VehicleResourceCache>> vehicleResourceCacheByCarNumberAndTotalCars;

    @Inject(method = "queueBogie", at = @At("HEAD"), cancellable = true)
    private void rte$skipQueuedBogieRender(
        int bogieIndex,
        StoredMatrixTransformations storedMatrixTransformations,
        VehicleExtension vehicle,
        boolean isWithinHalfRenderDistance,
        int light,
        CallbackInfo ci
    ) {
        if (RenderUtil.shouldSkipRenderTrain(vehicle)) {
            ci.cancel();
        }
    }

    @Inject(method = "getCachedVehicleResource", at = @At("RETURN"), cancellable = true, require = 0)
    private void rte$refreshStaleDoorways(int carNumber, int totalCars, CallbackInfoReturnable<VehicleResourceCache> cir) {
        final VehicleResourceCache cache = cir.getReturnValue();
        if (cache == null || !cache.doorways.isEmpty() || rte$refreshFailed) {
            return;
        }
        try {
            final ObjectArrayList<BuiltVehicleModelHolder> models = rte$builtModels(cache);
            final ObjectArrayList<AABB> doorways = new ObjectArrayList<>();
            final ObjectArrayList<AABB> floors = new ObjectArrayList<>();
            for (final BuiltVehicleModelHolder model : models) {
                doorways.addAll(model.doorways);
                floors.addAll(model.floors);
            }
            if (doorways.isEmpty()) {
                return;
            }
            for (final BuiltVehicleModelHolder model : models) {
                rte$builtDoorDetails(model).clear();
                model.mapDoors(doorways);
            }
            if (floors.isEmpty() && cn.jstxjf_.rte.ClientConfig.legacyWalkways) {
                final AABB floor = rte$slabFromDoorways(doorways);
                if (floor != null) {
                    floors.add(floor);
                }
            }
            final VehicleResourceCache refreshed = new VehicleResourceCache(models, cache.builtBogie1Models, cache.builtBogie2Models,
                new ObjectImmutableList<>(floors), new ObjectImmutableList<>(doorways));
            vehicleResourceCacheByCarNumberAndTotalCars.values().forEach(byTotal -> byTotal.replaceAll((total, value) -> value == cache ? refreshed : value));
            cir.setReturnValue(refreshed);
        } catch (Throwable e) {
            rte$refreshFailed = true;
            cn.jstxjf_.rte.RTE.LOGGER.warn("[LegacyDoorways] failed to refresh vehicle cache", e);
        }
    }

    @Unique
    @SuppressWarnings("unchecked")
    private static ObjectArrayList<BuiltVehicleModelHolder> rte$builtModels(VehicleResourceCache cache) throws ReflectiveOperationException {
        if (rte$builtModelsField == null) {
            rte$builtModelsField = VehicleResourceCache.class.getDeclaredField("builtModels");
            rte$builtModelsField.setAccessible(true);
        }
        return (ObjectArrayList<BuiltVehicleModelHolder>) rte$builtModelsField.get(cache);
    }

    @Unique
    private static ObjectArrayList<?> rte$builtDoorDetails(BuiltVehicleModelHolder model) throws ReflectiveOperationException {
        if (rte$builtDoorDetailsField == null) {
            rte$builtDoorDetailsField = BuiltVehicleModelHolder.class.getDeclaredField("builtDoorModelDetailsList");
            rte$builtDoorDetailsField.setAccessible(true);
        }
        return (ObjectArrayList<?>) rte$builtDoorDetailsField.get(model);
    }

    @Unique
    private static AABB rte$slabFromDoorways(ObjectArrayList<AABB> doorways) {
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        final double[] bottoms = new double[doorways.size()];
        int index = 0;
        for (final AABB doorway : doorways) {
            minX = Math.min(minX, doorway.minX);
            maxX = Math.max(maxX, doorway.maxX);
            minZ = Math.min(minZ, doorway.minZ);
            maxZ = Math.max(maxZ, doorway.maxZ);
            bottoms[index++] = doorway.minY;
        }
        if (minX > maxX || minZ > maxZ || index == 0) {
            return null;
        }
        Arrays.sort(bottoms, 0, index);
        int lowOutliers = 0;
        while (lowOutliers < index && bottoms[lowOutliers] < RTE_MIN_PLAUSIBLE_FLOOR) {
            lowOutliers++;
        }
        final boolean dropOutliers = lowOutliers < index && lowOutliers <= index * RTE_MAX_OUTLIER_FRACTION;
        final double floorY = bottoms[dropOutliers ? lowOutliers : 0];
        return new AABB(minX, floorY - RTE_FLOOR_THICKNESS, minZ - RTE_END_MARGIN, maxX, floorY, maxZ + RTE_END_MARGIN);
    }
}
