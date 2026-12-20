package dev.aether.panel;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** All persisted ZhorikClient settings. Only the Combat module (KillAura + Target ESP) remains. */
public final class PanelConfig {
    private static final Path FILE = FabricLoader.getInstance()
            .getConfigDir().resolve("aether-panel.properties");

    // Interface
    public static int accentIndex = 0;

    // KillAura
    public static boolean killAuraEnabled = false;
    public static double killAuraRange = 2.9;
    public static double killAuraFov = 360.0;
    public static int killAuraPriority = 0;
    public static boolean killAuraJumpAssist = true;
    public static boolean killAuraPlayers = true;
    public static boolean killAuraHostile = true;
    public static boolean killAuraCritOnly = true;

    // Target ESP: ghost strips that appear around the target on every KillAura hit
    public static boolean targetEspEnabled = true;
    public static int espStrips = 6;
    public static double espRadius = 0.8;
    public static double espDuration = 1.2;
    public static double espGlow = 0.6;
    public static double espSpin = 1.5;

    private PanelConfig() {
    }

    public static void load() {
        if (!Files.isRegularFile(FILE)) {
            save();
            return;
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            properties.load(input);

            accentIndex = clamp(parseInt(properties.getProperty("ui.accent"), 0), 0, 5);

            killAuraEnabled = getBoolean(properties, "combat.killaura.enabled", false);
            killAuraRange = clamp(parseDouble(properties.getProperty("combat.killaura.range"), 2.9), 1.0, 3.0);
            killAuraFov = clamp(parseDouble(properties.getProperty("combat.killaura.fov"), 360.0), 30.0, 360.0);
            killAuraPriority = clamp(parseInt(properties.getProperty("combat.killaura.priority"), 0), 0, 2);
            killAuraJumpAssist = getBoolean(properties, "combat.killaura.jump_assist", true);
            killAuraPlayers = getBoolean(properties, "combat.killaura.players", true);
            killAuraHostile = getBoolean(properties, "combat.killaura.hostile", true);
            killAuraCritOnly = getBoolean(properties, "combat.killaura.crit_only", true);

            targetEspEnabled = getBoolean(properties, "combat.esp.enabled", true);
            espStrips = clamp(parseInt(properties.getProperty("combat.esp.strips"), 6), 1, 12);
            espRadius = clamp(parseDouble(properties.getProperty("combat.esp.radius"), 0.8), 0.3, 2.0);
            espDuration = clamp(parseDouble(properties.getProperty("combat.esp.duration"), 1.2), 0.2, 5.0);
            espGlow = clamp(parseDouble(properties.getProperty("combat.esp.glow"), 0.6), 0.0, 1.0);
            espSpin = clamp(parseDouble(properties.getProperty("combat.esp.spin"), 1.5), 0.0, 8.0);
        } catch (IOException exception) {
            System.err.println("[ZhorikClient] Could not load config: " + exception.getMessage());
        }
    }

    public static void save() {
        Properties properties = new Properties();
        properties.setProperty("ui.accent", Integer.toString(clamp(accentIndex, 0, 5)));

        properties.setProperty("combat.killaura.enabled", Boolean.toString(killAuraEnabled));
        properties.setProperty("combat.killaura.range", Double.toString(clamp(killAuraRange, 1.0, 3.0)));
        properties.setProperty("combat.killaura.fov", Double.toString(clamp(killAuraFov, 30.0, 360.0)));
        properties.setProperty("combat.killaura.priority", Integer.toString(clamp(killAuraPriority, 0, 2)));
        properties.setProperty("combat.killaura.jump_assist", Boolean.toString(killAuraJumpAssist));
        properties.setProperty("combat.killaura.players", Boolean.toString(killAuraPlayers));
        properties.setProperty("combat.killaura.hostile", Boolean.toString(killAuraHostile));
        properties.setProperty("combat.killaura.crit_only", Boolean.toString(killAuraCritOnly));

        properties.setProperty("combat.esp.enabled", Boolean.toString(targetEspEnabled));
        properties.setProperty("combat.esp.strips", Integer.toString(clamp(espStrips, 1, 12)));
        properties.setProperty("combat.esp.radius", Double.toString(clamp(espRadius, 0.3, 2.0)));
        properties.setProperty("combat.esp.duration", Double.toString(clamp(espDuration, 0.2, 5.0)));
        properties.setProperty("combat.esp.glow", Double.toString(clamp(espGlow, 0.0, 1.0)));
        properties.setProperty("combat.esp.spin", Double.toString(clamp(espSpin, 0.0, 8.0)));

        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "ZhorikClient settings");
            }
        } catch (IOException exception) {
            System.err.println("[ZhorikClient] Could not save config: " + exception.getMessage());
        }
    }

    public static void reset() {
        accentIndex = 0;
        killAuraEnabled = false;
        killAuraRange = 2.9;
        killAuraFov = 360.0;
        killAuraPriority = 0;
        killAuraJumpAssist = true;
        killAuraPlayers = true;
        killAuraHostile = true;
        killAuraCritOnly = true;
        targetEspEnabled = true;
        espStrips = 6;
        espRadius = 0.8;
        espDuration = 1.2;
        espGlow = 0.6;
        espSpin = 1.5;
        save();
    }

    private static boolean getBoolean(Properties properties, String key, boolean fallback) {
        String value = properties.getProperty(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static double parseDouble(String value, double fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            double parsed = Double.parseDouble(value);
            return Double.isFinite(parsed) ? parsed : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
