package dev.aether.panel.gui;

import dev.aether.panel.AetherText;
import net.minecraft.client.gui.DrawContext;

import java.util.Locale;

public final class SearchBar {
    public static final float WIDTH = 110.0f;
    public static final float HEIGHT = 20.0f;
    private static final float RADIUS = 6.0f;
    private static final int TEXT_SIZE = 9;
    private static final int MAX_LENGTH = 24;

    private final StringBuilder text = new StringBuilder();
    private final Anim clearFade = new Anim(14.0f, 0.0f);
    private float x;
    private float y;

    public void layout(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public String query() {
        return text.toString().trim().toLowerCase(Locale.ROOT);
    }

    public boolean isEmpty() {
        return text.isEmpty();
    }

    public void type(int codePoint) {
        if (codePoint >= 32 && !Character.isISOControl(codePoint)
                && text.codePointCount(0, text.length()) < MAX_LENGTH) {
            text.appendCodePoint(codePoint);
        }
    }

    public void backspace() {
        if (!text.isEmpty()) {
            text.setLength(text.offsetByCodePoints(text.length(), -1));
        }
    }

    public void clear() {
        text.setLength(0);
    }

    public void render(DrawContext context) {
        float centerY = y + HEIGHT / 2.0f;
        float textY = y + 5.0f;
        float clearAlpha = clearFade.update(!isEmpty());

        GuiRender.shadow(context, x, y + 3.0f, WIDTH, HEIGHT, RADIUS, 10.0f, GuiTheme.SHADOW);
        GuiRender.glass(context, x, y, WIDTH, HEIGHT, RADIUS);

        GuiRender.circle(context, x + 12.0f, centerY - 0.6f, 3.4f, GuiTheme.accent());
        GuiRender.circle(context, x + 12.0f, centerY - 0.6f, 2.2f, GuiTheme.GLASS);
        GuiRender.line(context, x + 14.3f, centerY + 1.7f,
                x + 16.0f, centerY + 3.4f, 1.3f, GuiTheme.accent());

        context.enableScissor((int) (x + 22.0f), (int) y,
                (int) (x + WIDTH - 18.0f), (int) (y + HEIGHT));
        String value = isEmpty() ? "search" : text.toString();
        int color = isEmpty() ? GuiTheme.TEXT_DIM : GuiTheme.TEXT;
        AetherText.draw(context, value, Math.round(x + 22.0f),
                Math.round(textY), GuiRender.fade(color), TEXT_SIZE, false);

        if (System.currentTimeMillis() / 500L % 2L == 0L && !isEmpty()) {
            int cursorX = Math.round(x + 22.0f + AetherText.width(text.toString(), TEXT_SIZE, false));
            GuiRender.rect(context, cursorX, centerY - 4.0f, 1.0f, 8.0f,
                    0.5f, GuiTheme.accent());
        }
        context.disableScissor();

        if (clearAlpha > 0.01f) {
            int colorCross = GuiTheme.alpha(GuiTheme.TEXT_DIM, clearAlpha);
            float crossX = x + WIDTH - 11.0f;
            GuiRender.line(context, crossX - 2.5f, centerY - 2.5f,
                    crossX + 2.5f, centerY + 2.5f, 1.1f, colorCross);
            GuiRender.line(context, crossX - 2.5f, centerY + 2.5f,
                    crossX + 2.5f, centerY - 2.5f, 1.1f, colorCross);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY) {
        if (mouseX < x || mouseX > x + WIDTH || mouseY < y || mouseY > y + HEIGHT) {
            return false;
        }
        if (mouseX >= x + WIDTH - 20.0f) clear();
        return true;
    }
}
