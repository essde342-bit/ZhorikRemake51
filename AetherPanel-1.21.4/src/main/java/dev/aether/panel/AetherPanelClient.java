package dev.aether.panel;

import dev.aether.panel.combat.KillAura;
import dev.aether.panel.combat.TargetEsp;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class AetherPanelClient implements ClientModInitializer {
    private static KeyBinding openPanelKey;
    private static KeyBinding killAuraKey;

    @Override
    public void onInitializeClient() {
        PanelConfig.load();

        openPanelKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aetherpanel.open",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.aetherpanel"
        ));

        killAuraKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aetherpanel.killaura",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                "category.aetherpanel"
        ));
        applyKillAuraSettings();
        KillAura.INSTANCE.setEnabled(PanelConfig.killAuraEnabled);
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            while (killAuraKey.wasPressed()) {
                PanelConfig.killAuraEnabled = !PanelConfig.killAuraEnabled;
                KillAura.INSTANCE.setEnabled(PanelConfig.killAuraEnabled);
                PanelConfig.save();
            }
            KillAura.INSTANCE.onTick();
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openPanelKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new PanelScreen());
                }
            }
        });

        WorldRenderEvents.AFTER_ENTITIES.register(TargetEsp.INSTANCE::render);
    }

    public static void applyKillAuraSettings() {
        KillAura.INSTANCE.s.range = PanelConfig.killAuraRange;
        KillAura.INSTANCE.s.fov = PanelConfig.killAuraFov;
        KillAura.INSTANCE.s.priority = KillAura.Priority.values()[PanelConfig.killAuraPriority];
        KillAura.INSTANCE.s.jumpAssist = PanelConfig.killAuraJumpAssist;
        KillAura.INSTANCE.s.attackPlayers = PanelConfig.killAuraPlayers;
        KillAura.INSTANCE.s.attackHostile = PanelConfig.killAuraHostile;
        KillAura.INSTANCE.s.critOnly = PanelConfig.killAuraCritOnly;
    }
}
