package dev.aether.panel.gui;

import dev.aether.panel.AetherText;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Panel {
    private static final float HEADER = 30.0f;
    private static final float PAD = 5.0f;
    private static final float GAP = 4.0f;
    private static final float RADIUS = 8.0f;
    private static final float TITLE_SIZE = 12.0f;
    private static final float SCROLL_STEP = 24.0f;

    private final PanelFeature.Category category;
    private final List<ModuleButton> buttons = new ArrayList<>();
    private final Anim x = new Anim(14.0f, 0.0f);
    private final Anim shown = new Anim(14.0f, 0.0f);
    private final Anim scroll = new Anim(18.0f, 0.0f);
    private List<ModuleButton> filtered = List.of();
    private float targetX;
    private float y;
    private float width;
    private float height;
    private float scrollTarget;
    private boolean placed;

    public Panel(PanelFeature.Category category) {
        this.category = category;
        for (PanelFeature feature : PanelFeature.values()) {
            if (feature.category == category) buttons.add(new ModuleButton(feature));
        }
        filtered = List.copyOf(buttons);
    }

    public void filter(String query) {
        filtered = buttons.stream().filter(button -> button.matches(query)).toList();
    }

    public boolean visible() {
        return !filtered.isEmpty();
    }

    public void snap() {
        placed = false;
        shown.set(visible() ? 1.0f : 0.0f);
    }

    public void place(float x, float y, float width, float height) {
        if (!placed) this.x.set(x);
        placed = true;
        this.targetX = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public void render(DrawContext context, int mouseX, int mouseY, float alpha) {
        float visibility = shown.update(visible());
        float panelX = x.update(targetX);
        if (visibility <= 0.01f) return;

        GuiRender.setAlpha(alpha * visibility);
        GuiRender.shadow(context, panelX, y + 4.0f, width, height, RADIUS, 14.0f, GuiTheme.SHADOW);
        GuiRender.glass(context, panelX, y, width, height, RADIUS);
        // Accent light line across the top edge of the glass.
        GuiRender.rect(context, panelX + 10.0f, y, width - 20.0f, 1.5f, 0.75f,
                GuiTheme.alpha(GuiTheme.accent(), 0.85f));

        context.enableScissor((int) Math.floor(panelX), (int) Math.floor(y),
                (int) Math.ceil(panelX + width), (int) Math.ceil(y + HEADER));
        GuiRender.rect(context, panelX, y, width, HEADER + RADIUS,
                RADIUS, GuiTheme.HEADER);
        context.disableScissor();

        String title = category.title.toLowerCase(Locale.ROOT);
        AetherText.draw(context, title,
                Math.round(panelX + (width - AetherText.width(title, 12, true)) / 2.0f),
                Math.round(y + 9.0f), GuiRender.fade(GuiTheme.TITLE), 12, true);

        float contentHeight = PAD * 2.0f - GAP;
        for (ModuleButton button : filtered) contentHeight += button.height() + GAP;
        scrollTarget = Math.max(0.0f,
                Math.min(scrollTarget, Math.max(0.0f, contentHeight - (height - HEADER))));

        float currentY = y + HEADER + PAD - scroll.update(scrollTarget);
        context.enableScissor((int) Math.floor(panelX), (int) (y + HEADER),
                (int) Math.ceil(panelX + width),
                (int) (y + height - RADIUS / 2.0f));
        for (ModuleButton button : filtered) {
            button.layout(panelX + PAD, currentY, width - PAD * 2.0f);
            button.render(context, mouseX, mouseY);
            currentY += button.height() + GAP;
        }
        context.disableScissor();
        GuiRender.setAlpha(1.0f);
    }

    private boolean inside(double mouseX, double mouseY) {
        return visible() && mouseX >= targetX && mouseX <= targetX + width
                && mouseY >= y && mouseY <= y + height;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!inside(mouseX, mouseY)) return false;
        if (mouseY > y + HEADER) {
            for (ModuleButton moduleButton : filtered) {
                if (moduleButton.mouseClicked(mouseX, mouseY, button)) break;
            }
        }
        return true;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (!inside(mouseX, mouseY)) return false;
        scrollTarget -= (float) amount * SCROLL_STEP;
        return true;
    }
}
