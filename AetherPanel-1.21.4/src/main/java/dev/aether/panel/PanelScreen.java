package dev.aether.panel;

import dev.aether.panel.gui.Anim;
import dev.aether.panel.gui.GuiRender;
import dev.aether.panel.gui.GuiTheme;
import dev.aether.panel.gui.Panel;
import dev.aether.panel.gui.PanelFeature;
import dev.aether.panel.gui.SearchBar;
import dev.aether.panel.gui.ThemePicker;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.List;

/**
 * ClickGUI adapted from the Redwire interface for Minecraft 1.21.4.
 * Only the Combat module remains: KillAura and Target ESP.
 */
public final class PanelScreen extends Screen {
    private static final List<Panel> PANELS = Arrays.stream(PanelFeature.Category.values())
            .map(Panel::new).toList();

    private static final float MARGIN = 2.0f;
    private static final float GAP = 4.0f;
    private static final float BOTTOM_GAP = 5.0f;
    private static final float MIN_WIDTH = 60.0f;
    private static final float MAX_WIDTH = 130.0f;

    private final SearchBar search = new SearchBar();
    private final ThemePicker picker = new ThemePicker();
    private final Anim open = new Anim(12.0f, 0.0f);
    private boolean closing;
    private float logoY = -1.0f;

    public PanelScreen() {
        super(Text.literal("ZhorikClient"));
    }

    public static int accentColor() {
        return GuiTheme.accent();
    }

    @Override
    protected void init() {
        layoutPanels();
        PANELS.forEach(Panel::snap);
    }

    private void layoutPanels() {
        logoY = -1.0f;
        PANELS.forEach(panel -> panel.filter(search.query()));
        List<Panel> visible = PANELS.stream().filter(Panel::visible).toList();
        if (visible.isEmpty()) {
            search.layout((width - SearchBar.WIDTH - 6.0f - ThemePicker.SIZE) / 2.0f,
                    height / 2.0f + 32.0f);
            picker.layout((width - SearchBar.WIDTH - 6.0f - ThemePicker.SIZE) / 2.0f
                    + SearchBar.WIDTH + 6.0f, height / 2.0f + 32.0f);
            return;
        }

        float panelWidth = Math.clamp(
                (width - MARGIN * 2.0f - GAP * (PANELS.size() - 1)) / PANELS.size(),
                MIN_WIDTH, MAX_WIDTH);
        float panelHeight = Math.max(120.0f,
                Math.min(height * 0.70f,
                        height - MARGIN * 2.0f - BOTTOM_GAP - SearchBar.HEIGHT));
        float top = (height - panelHeight - BOTTOM_GAP - SearchBar.HEIGHT) / 2.0f;
        float left = (width - visible.size() * (panelWidth + GAP) + GAP) / 2.0f;

        for (int i = 0; i < visible.size(); i++) {
            visible.get(i).place(left + i * (panelWidth + GAP),
                    top, panelWidth, panelHeight);
        }

        logoY = top;
        float bottomY = top + panelHeight + BOTTOM_GAP;
        float bottomX = (width - SearchBar.WIDTH - 6.0f - ThemePicker.SIZE) / 2.0f;
        search.layout(bottomX, bottomY);
        picker.layout(bottomX + SearchBar.WIDTH + 6.0f, bottomY);
    }

    @Override
    public void tick() {
        if (closing && open.get() < 0.05f) {
            super.close();
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        float progress = open.update(!closing);

        GuiRender.setAlpha(1.0f);
        GuiRender.rect(context, 0.0f, 0.0f, width, height,
                0.0f, GuiTheme.alpha(GuiTheme.OVERLAY, progress));

        layoutPanels();
        for (Panel panel : PANELS) {
            panel.render(context, mouseX, mouseY, progress);
        }

        if (PANELS.stream().noneMatch(Panel::visible)) {
            String nothingFound = "Nothing found";
            int textWidth = AetherText.width(nothingFound, 10, false);
            AetherText.draw(context, nothingFound, (width - textWidth) / 2,
                    height / 2 - 20, GuiRender.fade(GuiTheme.TEXT_DIM), 10, false);
        }

        if (logoY >= 0.0f) {
            int logoHeight = 24;
            int logoTop = Math.round(logoY) - logoHeight - 6;
            if (logoTop >= 2) {
                AetherText.drawLogo(context, (width - logoHeight * 2) / 2, logoTop,
                        logoHeight * 2, logoHeight);
            }
        }

        GuiRender.setAlpha(progress);
        search.render(context);
        picker.render(context, mouseX, mouseY);
        GuiRender.setAlpha(1.0f);
    }

    @Override
    public void close() {
        if (closing) return;
        closing = true;
        PanelConfig.save();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (closing) return false;
        if (search.mouseClicked(mouseX, mouseY) || picker.mouseClicked(mouseX, mouseY)) {
            return true;
        }
        for (Panel panel : PANELS) {
            if (panel.mouseClicked(mouseX, mouseY, button)) return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY,
                                 double horizontalAmount, double verticalAmount) {
        for (Panel panel : PANELS) {
            if (panel.mouseScrolled(mouseX, mouseY, verticalAmount)) return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (search.isEmpty()) close();
            else search.clear();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            search.backspace();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (!closing) search.type(chr);
        return true;
    }
}
