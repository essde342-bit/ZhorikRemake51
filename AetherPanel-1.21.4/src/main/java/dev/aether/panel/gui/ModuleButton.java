package dev.aether.panel.gui;

import dev.aether.panel.AetherText;
import net.minecraft.client.gui.DrawContext;

final class ModuleButton {
    private static final float HEIGHT = 20.0f;
    private static final float RADIUS = 5.0f;
    private static final int NAME_SIZE = 10;
    private static final float PILL_WIDTH = 18.0f;
    private static final float PILL_HEIGHT = 10.0f;

    private final PanelFeature feature;
    private final Anim hover = new Anim(18.0f, 0.0f);
    private final Anim active = new Anim(14.0f, 0.0f);
    private float x;
    private float y;
    private float width;

    ModuleButton(PanelFeature feature) {
        this.feature = feature;
    }

    float height() {
        return HEIGHT;
    }

    boolean matches(String query) {
        return feature.matches(query);
    }

    void layout(float x, float y, float width) {
        this.x = x;
        this.y = y;
        this.width = width;
    }

    void render(DrawContext context, int mouseX, int mouseY) {
        float hovered = hover.update(rowHovered(mouseX, mouseY));
        float on = active.update(feature.isEnabled());
        int accent = GuiTheme.accent();

        // Glass row: faint tint, brighter on hover.
        GuiRender.rect(context, x, y, width, HEIGHT, RADIUS,
                GuiTheme.mix(GuiTheme.ROW, GuiTheme.ROW_HOVER, hovered));
        if (on > 0.01f) {
            GuiRender.rect(context, x, y, width, HEIGHT, RADIUS,
                    GuiTheme.alpha(accent, 0.12f * on));
            GuiRender.rect(context, x + 1.0f, y + 4.0f, 2.0f, HEIGHT - 8.0f, 1.0f,
                    GuiTheme.alpha(accent, on));
        }

        int textColor = GuiTheme.mix(GuiTheme.TEXT_DIM, GuiTheme.TEXT, Math.max(on, hovered * 0.5f));
        AetherText.draw(context, feature.displayLabel(), Math.round(x + 8.0f),
                Math.round(y + (HEIGHT - NAME_SIZE) / 2.0f),
                GuiRender.fade(textColor), NAME_SIZE, false);

        if (feature.isToggle()) {
            drawSwitch(context, on, accent);
        }
    }

    /** iOS-style pill switch; the knob slides with the same easing as the row highlight. */
    private void drawSwitch(DrawContext context, float on, int accent) {
        float px = x + width - PILL_WIDTH - 7.0f;
        float py = y + (HEIGHT - PILL_HEIGHT) / 2.0f;
        int track = GuiTheme.mix(GuiTheme.TRACK_OFF, GuiTheme.alpha(accent, 0.85f), on);
        GuiRender.rect(context, px, py, PILL_WIDTH, PILL_HEIGHT, PILL_HEIGHT / 2.0f, track);

        float knobRadius = PILL_HEIGHT / 2.0f - 1.6f;
        float knobX = px + PILL_HEIGHT / 2.0f + on * (PILL_WIDTH - PILL_HEIGHT);
        GuiRender.circle(context, knobX, py + PILL_HEIGHT / 2.0f, knobRadius, GuiTheme.TEXT);
    }

    private boolean rowHovered(double mouseX, double mouseY) {
        return mouseX >= x && mouseX <= x + width
                && mouseY >= y && mouseY <= y + HEIGHT;
    }

    boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!rowHovered(mouseX, mouseY)) return false;
        if (button == 0) feature.toggle();
        return true;
    }
}
