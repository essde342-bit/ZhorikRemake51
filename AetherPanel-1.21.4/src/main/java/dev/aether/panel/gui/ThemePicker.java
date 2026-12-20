package dev.aether.panel.gui;

import dev.aether.panel.PanelConfig;
import net.minecraft.client.gui.DrawContext;

public final class ThemePicker {
    public static final float SIZE = 20.0f;
    private static final float STEP = 15.0f;
    private static final float DOT = 5.0f;

    private final Anim open = new Anim(14.0f, 0.0f);
    private float x;
    private float y;

    public void layout(float x, float y) {
        this.x = x;
        this.y = y;
    }

    private float width() {
        return SIZE + (GuiTheme.accentCount() * STEP + 3.0f) * open.get();
    }

    private float dotX(int index) {
        return x + SIZE + 2.0f + index * STEP + STEP / 2.0f;
    }

    public void render(DrawContext context, int mouseX, int mouseY) {
        float progress = open.update(inside(mouseX, mouseY));
        float panelWidth = width();
        float centerY = y + SIZE / 2.0f;

        GuiRender.shadow(context, x, y + 3.0f, panelWidth, SIZE,
                SIZE / 2.0f, 10.0f, GuiTheme.SHADOW);
        GuiRender.glass(context, x, y, panelWidth, SIZE, SIZE / 2.0f);
        GuiRender.circle(context, x + SIZE / 2.0f, centerY, DOT + 1.0f, GuiTheme.accent());

        if (progress <= 0.01f) return;
        context.enableScissor((int) x, (int) y,
                (int) Math.ceil(x + panelWidth), (int) (y + SIZE));
        for (int i = 0; i < GuiTheme.accentCount(); i++) {
            if (i == PanelConfig.accentIndex) {
                GuiRender.circle(context, dotX(i), centerY,
                        DOT + 1.5f, GuiTheme.alpha(GuiTheme.TEXT, progress));
            }
            GuiRender.circle(context, dotX(i), centerY,
                    DOT, GuiTheme.alpha(GuiTheme.accent(i), progress));
        }
        context.disableScissor();
    }

    private boolean inside(double mouseX, double mouseY) {
        return mouseX >= x && mouseX <= x + width()
                && mouseY >= y && mouseY <= y + SIZE;
    }

    public boolean mouseClicked(double mouseX, double mouseY) {
        if (!inside(mouseX, mouseY)) return false;

        for (int i = 0; i < GuiTheme.accentCount() && open.get() > 0.5f; i++) {
            if (Math.abs(mouseX - dotX(i)) > STEP / 2.0f) continue;
            PanelConfig.accentIndex = i;
            PanelConfig.save();
            return true;
        }
        return true;
    }
}
