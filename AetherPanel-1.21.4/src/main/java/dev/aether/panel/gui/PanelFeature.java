package dev.aether.panel.gui;

import dev.aether.panel.AetherPanelClient;
import dev.aether.panel.PanelConfig;
import dev.aether.panel.combat.KillAura;

import java.util.Locale;

public enum PanelFeature {
    KILLAURA("KillAura", "AURA", Category.COMBAT),
    AURA_RANGE("Range", "RANGE", Category.COMBAT),
    AURA_FOV("FOV", "FOV", Category.COMBAT),
    AURA_PLAYERS("Target players", "PLAYERS", Category.COMBAT),
    AURA_HOSTILE("Target hostile", "HOSTILE", Category.COMBAT),
    AURA_PRIORITY("Priority", "PRIORITY", Category.COMBAT),
    AURA_JUMP("Crit jump assist", "JUMP", Category.COMBAT),
    AURA_CRIT_ONLY("Crit only", "CRIT", Category.COMBAT),

    TARGET_ESP("Target ESP", "ESP", Category.COMBAT),
    ESP_STRIPS("Ghost strips", "STRIPS", Category.COMBAT),
    ESP_RADIUS("Ghost radius", "RADIUS", Category.COMBAT),
    ESP_DURATION("Ghost duration", "TIME", Category.COMBAT),
    ESP_GLOW("Glow", "GLOW", Category.COMBAT),
    ESP_SPIN("Ghost spin", "SPIN", Category.COMBAT);

    private static final double[] RANGE_STEPS = {1.0, 1.5, 2.0, 2.5, 2.9, 3.0};
    private static final double[] FOV_STEPS = {60.0, 90.0, 120.0, 180.0, 360.0};
    private static final int[] STRIP_STEPS = {3, 4, 6, 8, 12};
    private static final double[] RADIUS_STEPS = {0.4, 0.6, 0.8, 1.2};
    private static final double[] DURATION_STEPS = {0.6, 1.0, 1.2, 2.0, 3.0};
    private static final double[] GLOW_STEPS = {0.25, 0.5, 0.6, 1.0};
    private static final double[] SPIN_STEPS = {0.0, 0.75, 1.5, 3.0, 6.0};

    public enum Category {
        COMBAT("Combat");

        final String title;

        Category(String title) {
            this.title = title;
        }
    }

    final String label;
    final String compactLabel;
    final Category category;

    PanelFeature(String label, String compactLabel, Category category) {
        this.label = label;
        this.compactLabel = compactLabel;
        this.category = category;
    }

    /** Rows that are on/off switches. The rest are value rows that cycle through steps on click. */
    boolean isToggle() {
        return switch (this) {
            case KILLAURA, AURA_PLAYERS, AURA_HOSTILE, AURA_JUMP, AURA_CRIT_ONLY, TARGET_ESP -> true;
            default -> false;
        };
    }

    boolean isEnabled() {
        return switch (this) {
            case KILLAURA -> PanelConfig.killAuraEnabled;
            case AURA_PLAYERS -> PanelConfig.killAuraPlayers;
            case AURA_HOSTILE -> PanelConfig.killAuraHostile;
            case AURA_JUMP -> PanelConfig.killAuraJumpAssist;
            case AURA_CRIT_ONLY -> PanelConfig.killAuraCritOnly;
            case TARGET_ESP -> PanelConfig.targetEspEnabled;
            // Value rows: lit when the value differs from its default.
            case AURA_RANGE -> PanelConfig.killAuraRange != 2.9;
            case AURA_FOV -> PanelConfig.killAuraFov != 360.0;
            case AURA_PRIORITY -> PanelConfig.killAuraPriority != 0;
            case ESP_STRIPS -> PanelConfig.espStrips != 6;
            case ESP_RADIUS -> PanelConfig.espRadius != 0.8;
            case ESP_DURATION -> PanelConfig.espDuration != 1.2;
            case ESP_GLOW -> PanelConfig.espGlow != 0.6;
            case ESP_SPIN -> PanelConfig.espSpin != 1.5;
        };
    }

    void toggle() {
        switch (this) {
            case KILLAURA -> {
                PanelConfig.killAuraEnabled = !PanelConfig.killAuraEnabled;
                KillAura.INSTANCE.setEnabled(PanelConfig.killAuraEnabled);
            }
            case AURA_PLAYERS -> PanelConfig.killAuraPlayers = !PanelConfig.killAuraPlayers;
            case AURA_HOSTILE -> PanelConfig.killAuraHostile = !PanelConfig.killAuraHostile;
            case AURA_JUMP -> PanelConfig.killAuraJumpAssist = !PanelConfig.killAuraJumpAssist;
            case AURA_CRIT_ONLY -> PanelConfig.killAuraCritOnly = !PanelConfig.killAuraCritOnly;
            case TARGET_ESP -> PanelConfig.targetEspEnabled = !PanelConfig.targetEspEnabled;
            case AURA_RANGE -> PanelConfig.killAuraRange = nextDouble(PanelConfig.killAuraRange, RANGE_STEPS);
            case AURA_FOV -> PanelConfig.killAuraFov = nextDouble(PanelConfig.killAuraFov, FOV_STEPS);
            case AURA_PRIORITY -> PanelConfig.killAuraPriority = (PanelConfig.killAuraPriority + 1) % 3;
            case ESP_STRIPS -> PanelConfig.espStrips = nextInt(PanelConfig.espStrips, STRIP_STEPS);
            case ESP_RADIUS -> PanelConfig.espRadius = nextDouble(PanelConfig.espRadius, RADIUS_STEPS);
            case ESP_DURATION -> PanelConfig.espDuration = nextDouble(PanelConfig.espDuration, DURATION_STEPS);
            case ESP_GLOW -> PanelConfig.espGlow = nextDouble(PanelConfig.espGlow, GLOW_STEPS);
            case ESP_SPIN -> PanelConfig.espSpin = nextDouble(PanelConfig.espSpin, SPIN_STEPS);
        }
        AetherPanelClient.applyKillAuraSettings();
        PanelConfig.save();
    }

    String displayLabel() {
        return switch (this) {
            case AURA_RANGE -> "Range: " + String.format(Locale.ROOT, "%.1f", PanelConfig.killAuraRange);
            case AURA_FOV -> "FOV: " + (int) PanelConfig.killAuraFov;
            case AURA_PLAYERS -> "Target players: " + onOff(PanelConfig.killAuraPlayers);
            case AURA_HOSTILE -> "Target hostile: " + onOff(PanelConfig.killAuraHostile);
            case AURA_PRIORITY -> "Priority: " + new String[]{"DISTANCE", "HEALTH", "ANGLE"}[PanelConfig.killAuraPriority];
            case AURA_JUMP -> "Crit jump assist: " + onOff(PanelConfig.killAuraJumpAssist);
            case AURA_CRIT_ONLY -> "Crit only: " + onOff(PanelConfig.killAuraCritOnly);
            case ESP_STRIPS -> "Ghost strips: " + PanelConfig.espStrips;
            case ESP_RADIUS -> "Ghost radius: " + String.format(Locale.ROOT, "%.1f", PanelConfig.espRadius);
            case ESP_DURATION -> "Ghost duration: " + String.format(Locale.ROOT, "%.1fs", PanelConfig.espDuration);
            case ESP_GLOW -> "Glow: " + Math.round(PanelConfig.espGlow * 100) + "%";
            case ESP_SPIN -> "Ghost spin: " + String.format(Locale.ROOT, "%.2f", PanelConfig.espSpin);
            case TARGET_ESP -> "Target ESP: " + onOff(PanelConfig.targetEspEnabled);
            default -> label;
        };
    }

    boolean matches(String query) {
        String normalized = query.toLowerCase(Locale.ROOT);
        return displayLabel().toLowerCase(Locale.ROOT).contains(normalized)
                || compactLabel.toLowerCase(Locale.ROOT).contains(normalized)
                || category.title.toLowerCase(Locale.ROOT).contains(normalized);
    }

    private static String onOff(boolean value) {
        return value ? "ON" : "OFF";
    }

    /** Next step after the current value; unknown values restart at the first step. */
    private static double nextDouble(double current, double[] steps) {
        for (int i = 0; i < steps.length; i++) {
            if (Math.abs(steps[i] - current) < 1.0e-6) return steps[(i + 1) % steps.length];
        }
        return steps[0];
    }

    private static int nextInt(int current, int[] steps) {
        for (int i = 0; i < steps.length; i++) {
            if (steps[i] == current) return steps[(i + 1) % steps.length];
        }
        return steps[0];
    }
}
