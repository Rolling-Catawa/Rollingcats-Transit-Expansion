package cn.jstxjf_.rte.dev;

import cn.jstxjf_.rte.RTE;
import dev.architectury.event.events.client.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.TitleScreen;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class AutoTest {

    private static boolean opened;
    private static boolean packsApplied;
    private static volatile boolean packsReloaded;
    private static int worldTicks;
    private static int shots;

    private AutoTest() {
    }

    public static void install() {
        ClientTickEvent.CLIENT_POST.register(AutoTest::tick);
        RTE.LOGGER.info("[AutoTest] installed");
    }

    private static int clientTicks;

    private static void tick(Minecraft minecraft) {
        try {
            if (++clientTicks % 100 == 0) {
                RTE.LOGGER.info("[AutoTest] tick {} screen={} overlay={} level={}", clientTicks,
                    minecraft.screen == null ? "none" : minecraft.screen.getClass().getSimpleName(),
                    minecraft.getOverlay() == null ? "none" : minecraft.getOverlay().getClass().getSimpleName(), minecraft.level != null);
            }
            final Object screen = minecraft.screen;
            if (screen != null) {
                handleScreen(minecraft, screen);
            }
            if (minecraft.level == null || minecraft.player == null) {
                worldTicks = 0;
                return;
            }
            worldTicks++;
            if (worldTicks % 5 == 0) {
                pollCommandFile(minecraft);
            }
            stepFlight(minecraft);
            stepRecording(minecraft);
            if (watchRadius > 0 && worldTicks % 10 == 0) {
                final StringBuilder builder = new StringBuilder();
                for (final org.mtr.data.VehicleExtension vehicle : org.mtr.client.MinecraftClientData.getInstance().vehicles) {
                    final org.mtr.core.tool.Vector head = cn.jstxjf_.rte.compat.VehicleCompat.headPosition(vehicle);
                    if (Math.abs(head.x() - minecraft.player.getX()) + Math.abs(head.z() - minecraft.player.getZ()) < watchRadius) {
                        builder.append(String.format(" [%d head=%.1f,%.1f v=%.4f door=%.2f]", vehicle.getId() % 100000, head.x(), head.z(), vehicle.getSpeed(), vehicle.persistentVehicleData.getDoorValue()));
                    }
                }
                RTE.LOGGER.info("[AutoTest] watch frame={} {}", recordFrame, builder);
            }
            final int interval = Integer.getInteger("rte.autotest.interval", 100);
            final int warmup = Integer.getInteger("rte.autotest.warmup", 600);
            if (worldTicks == 20) {
                RTE.LOGGER.info("[AutoTest] in world at {} {} {}", minecraft.player.getX(), minecraft.player.getY(), minecraft.player.getZ());
            }
            final String[] commands = System.getProperty("rte.autotest.commands", "").isEmpty() ? new String[0] : System.getProperty("rte.autotest.commands").split(";");
            if (worldTicks >= warmup && (worldTicks - warmup) % interval == interval / 2 && shots < commands.length) {
                minecraft.player.connection.sendCommand(commands[shots]);
                RTE.LOGGER.info("[AutoTest] command {}", commands[shots]);
            }
            if (worldTicks >= warmup && (worldTicks - warmup) % interval == 0 && worldTicks > warmup && shots < Math.max(commands.length, 1)) {
                final String name = "auto_" + String.format("%02d", shots) + "_" + String.format("%.0f_%.0f_%.0f", minecraft.player.getX(), minecraft.player.getY(), minecraft.player.getZ()) + ".png";
                Screenshot.grab(minecraft.gameDirectory, name, minecraft.getMainRenderTarget(), message -> RTE.LOGGER.info("[AutoTest] {}", message.getString()));
                shots++;
            }
        } catch (Throwable e) {
            RTE.LOGGER.warn("[AutoTest] tick failed", e);
        }
    }

    private static void pollCommandFile(Minecraft minecraft) throws java.io.IOException {
        final java.nio.file.Path file = java.nio.file.Path.of(System.getProperty("rte.autotest.channel", "autotest_cmd.txt"));
        if (!java.nio.file.Files.exists(file)) {
            return;
        }
        final java.util.List<String> lines = java.nio.file.Files.readAllLines(file);
        java.nio.file.Files.delete(file);
        for (final String raw : lines) {
            final String line = raw.trim();
            if (line.startsWith("cmd ")) {
                minecraft.player.connection.sendCommand(line.substring(4));
                RTE.LOGGER.info("[AutoTest] command {}", line.substring(4));
            } else if (line.startsWith("shot ")) {
                Screenshot.grab(minecraft.gameDirectory, line.substring(5) + ".png", minecraft.getMainRenderTarget(), message -> RTE.LOGGER.info("[AutoTest] {}", message.getString()));
            } else if (line.startsWith("look ")) {
                final String[] parts = line.substring(5).split(" ");
                minecraft.player.setYRot(Float.parseFloat(parts[0]));
                minecraft.player.setXRot(Float.parseFloat(parts[1]));
            } else if (line.equals("dump")) {
                final org.mtr.client.MinecraftClientData data = org.mtr.client.MinecraftClientData.getInstance();
                RTE.LOGGER.info("[AutoTest] vehicles={} player={} {} {}", data.vehicles.size(), minecraft.player.getX(), minecraft.player.getY(), minecraft.player.getZ());
                final int[] registered = {0};
                org.mtr.client.CustomResourceLoader.iterateVehicles(org.mtr.core.data.TransportMode.TRAIN, resource -> {
                    registered[0]++;
                    if (resource.getId().contains("dlmtr5") || resource.getId().contains("dldt1g") || resource.getId().contains("custom")) {
                        RTE.LOGGER.info("[AutoTest]   registered id {}", resource.getId());
                    }
                });
                RTE.LOGGER.info("[AutoTest] registered train resources={}", registered[0]);
                RTE.LOGGER.info("[AutoTest] status {}", cn.jstxjf_.rte.render.RenderUtil.getRenderStatusMessage().replace((char) 10, ' '));
                for (final org.mtr.data.VehicleExtension vehicle : data.vehicles) {
                    final org.mtr.core.tool.Vector head = cn.jstxjf_.rte.compat.VehicleCompat.headPosition(vehicle);
                    final org.mtr.render.PositionAndRotation car0 = cn.jstxjf_.rte.scripting.train.ScriptedTrainRenderers.getCarPositionAndRotation(vehicle, 0);
                    RTE.LOGGER.info("[AutoTest]   rte car0 pose {}", car0 == null ? "null" : String.format("%.1f %.1f %.1f yaw=%.2f", car0.position.x(), car0.position.y(), car0.position.z(), car0.yaw));
                    RTE.LOGGER.info("[AutoTest] vehicle {} cars={} head={} {} {} speed={}", vehicle.getId(), vehicle.vehicleExtraData.immutableVehicleCars.size(), (int) head.x(), (int) head.y(), (int) head.z(), vehicle.getSpeed());
                    for (final org.mtr.core.data.VehicleCar car : vehicle.vehicleExtraData.immutableVehicleCars) {
                        final boolean[] found = {false, false};
                        org.mtr.client.CustomResourceLoader.getVehicleById(vehicle.getTransportMode(), car.getVehicleId(), pair -> {
                            found[0] = pair != null;
                            found[1] = pair != null && pair.rightBoolean();
                        });
                        RTE.LOGGER.info("[AutoTest]   car {} resource={} flag={}", car.getVehicleId(), found[0], found[1]);
                    }
                }
            } else if (line.startsWith("fly ")) {
                final String[] parts = line.substring(4).trim().split(" +");
                flight = new double[11];
                for (int i = 0; i < 11; i++) {
                    flight[i] = Double.parseDouble(parts[i]);
                }
                flightTick = 0;
            } else if (line.startsWith("rec start ")) {
                recordDirectory = java.nio.file.Path.of(line.substring(10).trim());
                java.nio.file.Files.createDirectories(recordDirectory);
                recordFrame = 0;
                RTE.LOGGER.info("[AutoTest] recording to {}", recordDirectory);
            } else if (line.startsWith("watch ")) {
                watchRadius = Double.parseDouble(line.substring(6).trim());
            } else if (line.equals("rec stop")) {
                RTE.LOGGER.info("[AutoTest] recording stopped after {} frames", recordFrame);
                recordDirectory = null;
            } else if (line.startsWith("window ")) {
                final String[] parts = line.substring(7).split(" ");
                minecraft.getWindow().setWindowed(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
            } else if (line.equals("hud off")) {
                minecraft.options.hideGui = true;
            } else if (line.equals("resume")) {
                minecraft.options.pauseOnLostFocus = false;
                minecraft.setScreen(null);
            }
        }
    }

    private static double[] flight;
    private static int flightTick;
    private static java.nio.file.Path recordDirectory;
    private static int recordFrame;
    private static double watchRadius;

    private static void stepFlight(Minecraft minecraft) {
        if (flight == null) {
            return;
        }
        final double t = Math.min(1, flightTick / Math.max(1, flight[10]));
        final double eased = t * t * (3 - 2 * t);
        final double x = flight[0] + (flight[5] - flight[0]) * eased;
        final double y = flight[1] + (flight[6] - flight[1]) * eased;
        final double z = flight[2] + (flight[7] - flight[2]) * eased;
        final float yaw = (float) (flight[3] + (flight[8] - flight[3]) * eased);
        final float pitch = (float) (flight[4] + (flight[9] - flight[4]) * eased);
        minecraft.player.setPos(x, y, z);
        minecraft.player.setYRot(yaw);
        minecraft.player.setXRot(pitch);
        minecraft.player.setYHeadRot(yaw);
        if (flightTick == 0) {
            minecraft.player.xo = x;
            minecraft.player.yo = y;
            minecraft.player.zo = z;
            minecraft.player.xOld = x;
            minecraft.player.yOld = y;
            minecraft.player.zOld = z;
            minecraft.player.yRotO = yaw;
            minecraft.player.xRotO = pitch;
        }
        flightTick++;
        if (flightTick > flight[10]) {
            flight = null;
        }
    }

    private static void stepRecording(Minecraft minecraft) {
        if (recordDirectory == null) {
            return;
        }
        final com.mojang.blaze3d.platform.NativeImage image = Screenshot.takeScreenshot(minecraft.getMainRenderTarget());
        final java.nio.file.Path target = recordDirectory.resolve(String.format("f%05d.png", recordFrame++));
        net.minecraft.Util.ioPool().execute(() -> {
            try {
                image.writeToFile(target);
            } catch (Exception e) {
                RTE.LOGGER.warn("[AutoTest] frame write failed", e);
            } finally {
                image.close();
            }
        });
    }

    private static void handleScreen(Minecraft minecraft, Object screen) throws ReflectiveOperationException {
        if (screen instanceof TitleScreen && !packsApplied && minecraft.level == null) {
            packsApplied = true;
            final net.minecraft.server.packs.repository.PackRepository repository = minecraft.getResourcePackRepository();
            repository.reload();
            final java.util.List<String> wanted = new java.util.ArrayList<>(minecraft.options.resourcePacks);
            wanted.removeIf(id -> repository.getPack(id) == null);
            final String filter = System.getProperty("rte.autotest.packs", "");
            if (!filter.isEmpty()) {
                final java.util.List<String> keys = java.util.Arrays.asList(filter.split(","));
                wanted.removeIf(id -> id.startsWith("file/") && keys.stream().noneMatch(id::contains));
            }
            RTE.LOGGER.info("[AutoTest] available packs {}", repository.getAvailableIds());
            repository.setSelected(wanted);
            RTE.LOGGER.info("[AutoTest] selected packs {}", repository.getSelectedIds());
            minecraft.reloadResourcePacks().thenRun(() -> packsReloaded = true);
            return;
        }
        if (screen instanceof TitleScreen && packsReloaded && !opened && minecraft.level == null) {
            opened = true;
            RTE.LOGGER.info("[AutoTest] opening world {}", System.getProperty("rte.autotest.world", "rtetest"));
            minecraft.createWorldOpenFlows().openWorld(System.getProperty("rte.autotest.world", "rtetest"), () -> minecraft.setScreen(new TitleScreen()));
            return;
        }
        final String name = screen.getClass().getSimpleName();
        if (name.equals("BetaWarningScreen")) {
            minecraft.setScreen(new TitleScreen());
            RTE.LOGGER.info("[AutoTest] skipped MTR beta warning");
            return;
        }
        if (name.equals("BackupConfirmScreen")) {
            final Field field = screen.getClass().getDeclaredField("onProceed");
            field.setAccessible(true);
            final Object listener = field.get(screen);
            for (final Method method : listener.getClass().getMethods()) {
                if (method.getParameterCount() == 2 && method.getParameterTypes()[0] == boolean.class) {
                    method.setAccessible(true);
                    method.invoke(listener, false, false);
                    RTE.LOGGER.info("[AutoTest] proceeded past backup screen");
                    return;
                }
            }
        } else if (screen instanceof ConfirmScreen) {
            final Field field = ConfirmScreen.class.getDeclaredField("callback");
            field.setAccessible(true);
            ((it.unimi.dsi.fastutil.booleans.BooleanConsumer) field.get(screen)).accept(true);
            RTE.LOGGER.info("[AutoTest] confirmed {}", name);
        }
    }
}
