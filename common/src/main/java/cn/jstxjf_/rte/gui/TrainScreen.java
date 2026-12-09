package cn.jstxjf_.rte.gui;

import cn.jstxjf_.rte.KeyMappings;
import cn.jstxjf_.rte.data.TrainExtraSupplier;
import cn.jstxjf_.rte.gui.imgui.ImGuiTrainScreen;
import cn.jstxjf_.rte.gui.imgui.RteImGuiHost;
import cn.jstxjf_.rte.mixin.VehicleRidingMovementAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import org.mtr.mod.client.MinecraftClientData;
import org.mtr.mod.data.VehicleExtension;

public class TrainScreen {

    public static void tick() {
        cn.jstxjf_.rte.render.FreeConsistDriving.tick();
        if (KeyMappings.REVERSER != null) {
            while (KeyMappings.REVERSER.consumeClick()) {
                if (cn.jstxjf_.rte.render.FreeConsistDriving.toggleReverser()) {
                    continue;
                }
                final long riding = VehicleRidingMovementAccessor.rte$getRidingVehicleId();
                if (riding != 0) {
                    cn.jstxjf_.rte.bridge.network.RteClientNetwork.sendToServer(cn.jstxjf_.rte.network.PacketReverser.toggle(riding));
                }
            }
        }
        if (KeyMappings.TRAIN_SCREEN == null) {
            return;
        }

        while (KeyMappings.TRAIN_SCREEN.consumeClick()) {
            final Minecraft client = Minecraft.getInstance();
            final LocalPlayer player = client.player;
            if (player == null || client.screen != null) {
                return;
            }

            final long ridingVehicleId = VehicleRidingMovementAccessor.rte$getRidingVehicleId();
            if (ridingVehicleId == 0) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("gui.rte.train_screen.not_riding"), true);
                return;
            }

            for (final VehicleExtension vehicle : MinecraftClientData.getInstance().vehicles) {
                if (vehicle.getId() == ridingVehicleId) {
                    client.setScreen(createScreen(vehicle, client.screen));
                    return;
                }
            }
        }
    }

    public static Screen createScreen(Object vehicle, Screen parent) {
        if (!(vehicle instanceof TrainExtraSupplier)) return parent;
        if (!RteImGuiHost.isAvailable()) {
            RteImGuiHost.notifyUnavailable();
            return parent;
        }
        return new ImGuiTrainScreen(vehicle, parent);
    }
}
