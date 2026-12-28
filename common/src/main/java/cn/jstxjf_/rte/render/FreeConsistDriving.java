package cn.jstxjf_.rte.render;

//#if MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
//$$ import cn.jstxjf_.rte.compat.GuiGraphics;
//#endif
import cn.jstxjf_.rte.KeyMappings;
import cn.jstxjf_.rte.network.PacketConsistControl;
import cn.jstxjf_.rte.consist.PartRules;
import cn.jstxjf_.rte.physics.HandleControl;
import cn.jstxjf_.rte.physics.HandleState;
import cn.jstxjf_.rte.physics.Lever;
import cn.jstxjf_.rte.physics.SendThrottle;
import cn.jstxjf_.rte.render.console.DriverConsoleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

import java.util.List;

public final class FreeConsistDriving {

    private static final double CAB_LENGTH = 4.5;
    private static final double START_DEPTH = 1.6;
    private static final double TICK_SECONDS = 0.05;

    private static volatile long drivingId;
    private static int cabEnd = 1;
    private static boolean seated;
    private static boolean expert;
    private static final Lever COMBINED = new Lever(-1, 1, new double[]{0}, -1);
    private static final Lever POWER = new Lever(0, 1, new double[0], 0);
    private static final Lever BRAKE = new Lever(0, 1, new double[0], 1);
    private static final SendThrottle POWER_SENDER = new SendThrottle();
    private static final SendThrottle BRAKE_SENDER = new SendThrottle();
    private static HandleState handle = HandleState.NEUTRAL;
    private static double upHeld;
    private static double downHeld;
    private static double brakeUpHeld;
    private static double brakeDownHeld;

    private FreeConsistDriving() {
    }

    public static void setDriving(long id, int end, HandleState state) {
        drivingId = id;
        cabEnd = end < 0 ? -1 : 1;
        seated = false;
        applyHandle(state == null ? HandleState.NEUTRAL : state);
        if (id == 0 && Minecraft.getInstance().screen instanceof DriverConsoleScreen) {
            Minecraft.getInstance().setScreen(null);
        }
    }

    public static void syncHandle(long id, HandleState state) {
        if (id != 0 && id == drivingId && state != null) {
            applyHandle(state);
        }
    }

    public static long drivingId() {
        return drivingId;
    }

    public static HandleState handle() {
        return handle;
    }

    public static int displayNotch() {
        return handle.legacyNotch();
    }

    public static void setCombined(double value) {
        if (expert) {
            POWER.set(Math.max(value, 0), false);
            BRAKE.set(Math.max(-value, 0), false);
        } else {
            COMBINED.set(value, false);
        }
        sync();
    }

    public static void setPower(double value) {
        if (expert) {
            POWER.set(value, false);
        } else {
            COMBINED.set(value, false);
        }
        sync();
    }

    public static void setBrake(double value, boolean emergency) {
        if (expert) {
            BRAKE.set(value, emergency);
        } else {
            COMBINED.set(-value, emergency);
        }
        sync();
    }

    public static void tapPrimary(int direction) {
        (expert ? POWER : COMBINED).press(direction);
        sync();
    }

    public static void tapBrake(int direction) {
        tapBrakeLever(direction);
        sync();
    }

    public static void toggleHandleMode() {
        final long id = drivingId;
        if (id == 0) {
            return;
        }
        final FreeConsistClient.View view = FreeConsistClient.view(id);
        if (view == null || view.speed() != 0) {
            final Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null) {
                minecraft.player.displayClientMessage(Component.translatable("gui.rte.consist.mode_moving"), true);
            }
            return;
        }
        final Integer power = POWER_SENDER.force(powerValue(handle));
        if (power != null) {
            send(HandleControl.POWER, id, power);
        }
        final Integer brake = BRAKE_SENDER.force(brakeValue(handle));
        if (brake != null) {
            send(HandleControl.BRAKE, id, brake);
        }
        applyHandle(handle.withExpert(!expert));
        send(HandleControl.HANDLE_MODE, id, expert ? 1 : 0);
    }

    public static void branch(int step) {
        final long id = drivingId;
        if (id != 0) {
            send(PacketConsistControl.BRANCH, id, step);
        }
    }

    public static boolean toggleReverser() {
        final long id = drivingId;
        if (id == 0) {
            return false;
        }
        send(PacketConsistControl.REVERSER, id, 0);
        return true;
    }

    public static void leave() {
        final long id = drivingId;
        if (id == 0) {
            return;
        }
        send(PacketConsistControl.LEAVE, id, 0);
        setDriving(0, 1, HandleState.NEUTRAL);
    }

    public static void tick() {
        FreeConsistRiding.tick();
        final Minecraft minecraft = Minecraft.getInstance();
        final long id = drivingId;
        if (id == 0 || minecraft.player == null) {
            return;
        }
        final FreeConsistClient.View view = FreeConsistClient.view(id);
        if (!seated && view != null) {
            FreeConsistRiding.boardAt(id, cabEnd > 0 ? 0 : view.cars() - 1, START_DEPTH, cabEnd < 0);
            seated = FreeConsistRiding.ridingId() == id;
        }
        if (seated) {
            if (FreeConsistRiding.ridingId() != id) {
                leave();
                return;
            }
            final double[] cab = FreeConsistRiding.cabLocal(id, cabEnd);
            if (cab != null && cab[0] > CAB_LENGTH) {
                leave();
                return;
            }
        }
        readHandles(minecraft.screen == null, minecraft.screen instanceof DriverConsoleScreen);
        while (KeyMappings.BRANCH_LEFT.consumeClick()) {
            branch(-1);
        }
        while (KeyMappings.BRANCH_RIGHT.consumeClick()) {
            branch(1);
        }
        while (KeyMappings.DRIVER_CONSOLE.consumeClick()) {
            minecraft.setScreen(new DriverConsoleScreen());
        }
    }

    public static DriverDashboard.State state(String hints) {
        final long id = drivingId;
        final FreeConsistClient.View view = FreeConsistClient.view(id);
        if (view == null) {
            return new DriverDashboard.State(I18n.get("gui.rte.consist.hud.lost", id), 0, Double.NaN, Double.NaN, Double.NaN, -1, 0,
                displayNotch(), 0, List.of(), -1, -1, hints);
        }
        final boolean lowerAhead = Double.isFinite(view.nextLimitKph()) && (!Double.isFinite(view.limitKph()) || view.nextLimitKph() < view.limitKph());
        return new DriverDashboard.State(I18n.get("gui.rte.dashboard.consist", id), view.speed() * 3.6, view.limitKph(),
            lowerAhead ? view.nextLimitKph() : Double.NaN, lowerAhead ? view.nextLimitDistance() : Double.NaN, -1, view.limitKph(),
            displayNotch(), view.direction() * cabEnd, view.branches(), view.selected(), view.junctionDistance(), hints, extras(view));
    }

    private static DriverDashboard.Extras extras(FreeConsistClient.View view) {
        final int cars = view.cars();
        final boolean[] powered = new boolean[cars];
        final boolean[] left = new boolean[cars];
        final boolean[] right = new boolean[cars];
        final boolean[] pantograph = new boolean[cars];
        for (int i = 0; i < cars; i++) {
            final int source = cabEnd < 0 ? cars - 1 - i : i;
            final java.util.Map<String, Double> parts = FreeConsistClient.parts(view.id(), source);
            final boolean leftOpen = PartRules.value(parts, PartRules.DOOR_LEFT) >= 0.5;
            final boolean rightOpen = PartRules.value(parts, PartRules.DOOR_RIGHT) >= 0.5;
            powered[i] = FreeConsistClient.powered(view.id(), source);
            left[i] = cabEnd < 0 ? rightOpen : leftOpen;
            right[i] = cabEnd < 0 ? leftOpen : rightOpen;
            pantograph[i] = powered[i] && PartRules.value(parts, PartRules.PANTOGRAPH) >= 0.5;
        }
        return new DriverDashboard.Extras(cars, powered, left, right, pantograph, view.massKg(), view.tractionN(), view.brakeN(), view.appliedBrake(),
            view.gradePermille(), view.platform(), view.platformDistance(), view.nextLimitKph(), view.nextLimitDistance(), true);
    }

    public static void renderHud(GuiGraphics graphics) {
        if (drivingId == 0 || Minecraft.getInstance().screen instanceof DriverConsoleScreen) {
            return;
        }
        final FreeConsistClient.View view = FreeConsistClient.view(drivingId);
        if (view == null) {
            DriverDashboard.render(graphics, state(I18n.get("gui.rte.consist.hud.keys")));
            return;
        }
        cn.jstxjf_.rte.render.console.TswHud.render(graphics, view, handle, view.direction() * cabEnd);
    }

    private static void readHandles(boolean active, boolean console) {
        if (console) {
            readConsoleHandles();
            return;
        }
        if (!active) {
            upHeld = 0;
            downHeld = 0;
            brakeUpHeld = 0;
            brakeDownHeld = 0;
            sync();
            return;
        }
        while (KeyMappings.HANDLE_MODE.consumeClick()) {
            toggleHandleMode();
        }
        while (KeyMappings.DOOR_LEFT.consumeClick()) {
            actuateNamedPart(-1, PartRules.DOOR_LEFT, 1);
        }
        while (KeyMappings.DOOR_RIGHT.consumeClick()) {
            actuateNamedPart(-1, PartRules.DOOR_RIGHT, 1);
        }
        while (KeyMappings.HEADLIGHT.consumeClick()) {
            actuateNamedPart(-1, PartRules.HEADLIGHT, 1);
        }
        while (KeyMappings.PANTOGRAPH.consumeClick()) {
            actuateNamedPart(-1, PartRules.PANTOGRAPH, 1);
        }
        while (KeyMappings.HORN.consumeClick()) {
            actuateNamedPart(-1, PartRules.HORN, 1);
        }
        final Lever primary = expert ? POWER : COMBINED;
        while (KeyMappings.NOTCH_UP.consumeClick()) {
            primary.press(1);
        }
        while (KeyMappings.NOTCH_DOWN.consumeClick()) {
            primary.press(-1);
        }
        while (KeyMappings.BRAKE_UP.consumeClick()) {
            tapBrakeLever(1);
        }
        while (KeyMappings.BRAKE_DOWN.consumeClick()) {
            tapBrakeLever(-1);
        }
        upHeld = held(KeyMappings.NOTCH_UP, upHeld);
        downHeld = held(KeyMappings.NOTCH_DOWN, downHeld);
        brakeUpHeld = held(KeyMappings.BRAKE_UP, brakeUpHeld);
        brakeDownHeld = held(KeyMappings.BRAKE_DOWN, brakeDownHeld);
        if (upHeld > 0) {
            primary.hold(1, upHeld, TICK_SECONDS);
        }
        if (downHeld > 0) {
            primary.hold(-1, downHeld, TICK_SECONDS);
        }
        if (brakeUpHeld > 0) {
            holdBrakeLever(1, brakeUpHeld);
        }
        if (brakeDownHeld > 0) {
            holdBrakeLever(-1, brakeDownHeld);
        }
        sync();
    }

    public static int cabEnd() {
        return cabEnd;
    }

    public static int carCount() {
        final FreeConsistClient.View view = FreeConsistClient.view(drivingId);
        return view == null ? 0 : view.cars();
    }

    public static int sourceCar(int displayCar, int cars) {
        if (displayCar < 0 || displayCar >= cars) {
            return cn.jstxjf_.rte.network.PacketConsistPart.ALL_CARS;
        }
        return cabEnd < 0 ? cars - 1 - displayCar : displayCar;
    }

    public static String actualPartName(String uiName) {
        if (cabEnd < 0) {
            if (PartRules.DOOR_LEFT.equals(uiName)) {
                return PartRules.DOOR_RIGHT;
            }
            if (PartRules.DOOR_RIGHT.equals(uiName)) {
                return PartRules.DOOR_LEFT;
            }
        }
        return uiName;
    }

    public static List<cn.jstxjf_.rte.consist.VehicleParts.Spec> partControls(int displayCar) {
        final long id = drivingId;
        final FreeConsistClient.View view = FreeConsistClient.view(id);
        if (id == 0 || view == null || view.cars() <= 0) {
            return cn.jstxjf_.rte.consist.VehicleParts.controlsFor(List.of(), List.of());
        }
        final List<String> types = new java.util.ArrayList<>();
        final java.util.Set<String> runtime = new java.util.LinkedHashSet<>();
        if (displayCar >= 0 && displayCar < view.cars()) {
            final int src = sourceCar(displayCar, view.cars());
            final FreeConsistClient.Definition def = FreeConsistClient.definition(id, src);
            if (def != null) {
                types.add(def.type());
            }
            runtime.addAll(FreeConsistClient.parts(id, src).keySet());
        } else {
            for (int i = 0; i < view.cars(); i++) {
                final FreeConsistClient.Definition def = FreeConsistClient.definition(id, i);
                if (def != null) {
                    types.add(def.type());
                }
                runtime.addAll(FreeConsistClient.parts(id, i).keySet());
            }
        }
        return cn.jstxjf_.rte.consist.VehicleParts.controlsFor(types, runtime);
    }

    public static double partValue(int displayCar, cn.jstxjf_.rte.consist.VehicleParts.Spec spec) {
        final long id = drivingId;
        final FreeConsistClient.View view = FreeConsistClient.view(id);
        if (id == 0 || view == null || view.cars() <= 0 || spec == null) {
            return 0;
        }
        final String name = actualPartName(spec.name());
        if (displayCar >= 0 && displayCar < view.cars()) {
            final int src = sourceCar(displayCar, view.cars());
            final FreeConsistClient.Definition def = FreeConsistClient.definition(id, src);
            return cn.jstxjf_.rte.consist.VehicleParts.valueOf(def == null ? "" : def.type(), FreeConsistClient.parts(id, src), name);
        }
        if (spec.kind() == cn.jstxjf_.rte.consist.VehicleParts.Kind.TOGGLE) {
            for (int i = 0; i < view.cars(); i++) {
                final FreeConsistClient.Definition def = FreeConsistClient.definition(id, i);
                if (cn.jstxjf_.rte.consist.VehicleParts.valueOf(def == null ? "" : def.type(), FreeConsistClient.parts(id, i), name) >= 0.5) {
                    return 1;
                }
            }
            return 0;
        }
        final int first = sourceCar(0, view.cars());
        final FreeConsistClient.Definition def = FreeConsistClient.definition(id, first);
        return cn.jstxjf_.rte.consist.VehicleParts.valueOf(def == null ? "" : def.type(), FreeConsistClient.parts(id, first), name);
    }

    public static void actuateNamedPart(int displayCar, String uiName, int direction) {
        for (final cn.jstxjf_.rte.consist.VehicleParts.Spec spec : partControls(displayCar)) {
            if (spec.name().equals(uiName)) {
                actuatePart(displayCar, spec, direction);
                return;
            }
        }
    }

    public static void actuatePart(int displayCar, cn.jstxjf_.rte.consist.VehicleParts.Spec spec, int direction) {
        final long id = drivingId;
        final FreeConsistClient.View view = FreeConsistClient.view(id);
        if (id == 0 || view == null || spec == null) {
            return;
        }
        if (spec.kind() == cn.jstxjf_.rte.consist.VehicleParts.Kind.TRIGGER) {
            playTriggerSound(spec.sound());
            return;
        }
        final double current = partValue(displayCar, spec);
        final double next = cn.jstxjf_.rte.consist.VehicleParts.nextValue(spec, current, direction);
        setPartValue(displayCar, spec, next);
    }

    public static void setPartValue(int displayCar, cn.jstxjf_.rte.consist.VehicleParts.Spec spec, double rawValue) {
        final long id = drivingId;
        final FreeConsistClient.View view = FreeConsistClient.view(id);
        if (id == 0 || view == null || spec == null) {
            return;
        }
        final double clamped = switch (spec.kind()) {
            case TOGGLE -> rawValue >= 0.5 ? 1 : 0;
            case STEPS -> Math.max(0, Math.min(spec.steps() - 1, Math.round(rawValue)));
            case VALUE -> Math.round(Math.max(0, Math.min(1, rawValue)) * 100.0) / 100.0;
            case TRIGGER -> 1;
        };
        final String name = actualPartName(spec.name());
        final int targetCar = sourceCar(displayCar, view.cars());
        FreeConsistClient.applyLocalPart(id, targetCar, view.cars(), name, clamped);
        cn.jstxjf_.rte.bridge.network.RteClientNetwork.sendToServer(new cn.jstxjf_.rte.network.PacketConsistPart(id, targetCar, name, clamped));
    }

    private static void playTriggerSound(String soundId) {
        final String chosen = soundId == null || soundId.isEmpty() ? cn.jstxjf_.rte.consist.VehicleParts.DEFAULT_HORN_SOUND : soundId;
        try {
            final net.minecraft.sounds.SoundEvent event = cn.jstxjf_.rte.compat.McCompat.soundEvent(cn.jstxjf_.rte.compat.McCompat.id(chosen));
            Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(event, 0.95F, 1.0F));
        } catch (Exception ignored) {
        }
    }

    public static void togglePart(String name) {
        actuateNamedPart(-1, name, 1);
    }

    private static void tapBrakeLever(int direction) {
        if (expert) {
            BRAKE.press(direction);
        } else {
            COMBINED.press(-direction);
        }
    }

    private static void holdBrakeLever(int direction, double heldSeconds) {
        if (expert) {
            BRAKE.hold(direction, heldSeconds, TICK_SECONDS);
        } else {
            COMBINED.hold(-direction, heldSeconds, TICK_SECONDS);
        }
    }

    private static double held(KeyMapping key, double previous) {
        return key.isDown() ? previous + TICK_SECONDS : 0;
    }

    private static void readConsoleHandles() {
        final long window = Minecraft.getInstance().getWindow().getWindow();
        final Lever primary = expert ? POWER : COMBINED;
        final double up = physicallyHeld(window, KeyMappings.NOTCH_UP, upHeld);
        final double down = physicallyHeld(window, KeyMappings.NOTCH_DOWN, downHeld);
        final double brakeUp = physicallyHeld(window, KeyMappings.BRAKE_UP, brakeUpHeld);
        final double brakeDown = physicallyHeld(window, KeyMappings.BRAKE_DOWN, brakeDownHeld);
        if (up > 0 && upHeld == 0) {
            primary.press(1);
        }
        if (down > 0 && downHeld == 0) {
            primary.press(-1);
        }
        if (brakeUp > 0 && brakeUpHeld == 0) {
            tapBrakeLever(1);
        }
        if (brakeDown > 0 && brakeDownHeld == 0) {
            tapBrakeLever(-1);
        }
        upHeld = up;
        downHeld = down;
        brakeUpHeld = brakeUp;
        brakeDownHeld = brakeDown;
        if (upHeld > 0) {
            primary.hold(1, upHeld, TICK_SECONDS);
        }
        if (downHeld > 0) {
            primary.hold(-1, downHeld, TICK_SECONDS);
        }
        if (brakeUpHeld > 0) {
            holdBrakeLever(1, brakeUpHeld);
        }
        if (brakeDownHeld > 0) {
            holdBrakeLever(-1, brakeDownHeld);
        }
        sync();
    }

    private static double physicallyHeld(long window, KeyMapping key, double previous) {
        if (key == null) {
            return 0;
        }
        final com.mojang.blaze3d.platform.InputConstants.Key bound = ((cn.jstxjf_.rte.mixin.KeyMappingAccessor) key).rte$getKey();
        final boolean down = bound != null && bound.getType() == com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM
            && bound.getValue() > 0 && com.mojang.blaze3d.platform.InputConstants.isKeyDown(window, bound.getValue());
        return down ? previous + TICK_SECONDS : 0;
    }

    private static void applyHandle(HandleState state) {
        handle = state;
        expert = state.expert();
        COMBINED.set(state.combined(), state.emergency());
        POWER.set(state.power(), false);
        BRAKE.set(state.brake(), state.emergency());
        POWER_SENDER.reset(powerValue(state));
        BRAKE_SENDER.reset(brakeValue(state));
        upHeld = 0;
        downHeld = 0;
        brakeUpHeld = 0;
        brakeDownHeld = 0;
    }

    private static void sync() {
        if (expert) {
            handle = new HandleState(true, POWER.value(), BRAKE.value(), BRAKE.emergency());
        } else {
            final double value = COMBINED.value();
            handle = new HandleState(false, Math.max(value, 0), Math.max(-value, 0), COMBINED.emergency());
        }
        final long id = drivingId;
        if (id == 0) {
            return;
        }
        final long now = System.currentTimeMillis();
        final int power = powerValue(handle);
        final int brake = brakeValue(handle);
        if (POWER_SENDER.offer(power, now)) {
            send(HandleControl.POWER, id, power);
        }
        if (BRAKE_SENDER.offer(brake, now)) {
            send(HandleControl.BRAKE, id, brake);
        }
        final Integer pendingPower = POWER_SENDER.flush(now);
        if (pendingPower != null) {
            send(HandleControl.POWER, id, pendingPower);
        }
        final Integer pendingBrake = BRAKE_SENDER.flush(now);
        if (pendingBrake != null) {
            send(HandleControl.BRAKE, id, pendingBrake);
        }
    }

    private static int powerValue(HandleState state) {
        return (int) Math.round(state.power() * 100);
    }

    private static int brakeValue(HandleState state) {
        return state.emergency() ? HandleControl.EMERGENCY_VALUE : (int) Math.round(state.brake() * 100);
    }

    private static void send(int mode, long id, int value) {
        cn.jstxjf_.rte.bridge.network.RteClientNetwork.sendToServer(new PacketConsistControl(mode, id, value));
    }

}
