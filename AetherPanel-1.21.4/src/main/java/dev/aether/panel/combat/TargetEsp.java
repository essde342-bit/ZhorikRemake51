package dev.aether.panel.combat;

import dev.aether.panel.PanelConfig;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/**
 * Target ESP: after every KillAura hit, white glowing "ghost" strips orbit the
 * target and rise along its body, then fade out over the configured duration.
 *
 * Strips are camera-facing quads drawn in world space with the additive lightning
 * layer (untextured POSITION_COLOR). Positions are relative to the camera because
 * the world matrix stack is already translated by the camera position.
 */
public final class TargetEsp {

    public static final TargetEsp INSTANCE = new TargetEsp();

    private static final float FADE_IN_SECONDS = 0.08f;
    private static final float CORE_HALF_WIDTH = 0.035f;   // blocks
    private static final float GLOW_HALF_WIDTH = 0.16f;    // blocks
    private static final float RISE_CYCLES_PER_SECOND = 0.5f;
    private static final float BAND_FRACTION = 0.45f;      // strip length as a fraction of target height

    private LivingEntity target;
    private long hitNanos;

    private TargetEsp() {
    }

    /** Called by KillAura right after a successful attack. Restarts the ghosts for that target. */
    public void onHit(LivingEntity entity) {
        target = entity;
        hitNanos = System.nanoTime();
    }

    public void render(WorldRenderContext context) {
        if (!PanelConfig.targetEspEnabled) return;

        LivingEntity t = target;
        if (t == null) return;
        if (t.isRemoved() || !t.isAlive()) {
            target = null;
            return;
        }

        float age = (System.nanoTime() - hitNanos) / 1_000_000_000.0f;
        float duration = (float) PanelConfig.espDuration;
        if (age >= duration) {
            target = null;
            return;
        }

        float life = 1.0f - age / duration;
        float fadeIn = Math.min(1.0f, age / FADE_IN_SECONDS);
        float strength = fadeIn * life * life;
        float glow = (float) PanelConfig.espGlow;

        // TODO verify on build: tick progress accessor for 1.21.4 Yarn (used for smooth interpolation).
        float delta = context.tickCounter().getTickProgress(true);
        double px = MathHelper.lerp(delta, t.prevX, t.getX());
        double py = MathHelper.lerp(delta, t.prevY, t.getY());
        double pz = MathHelper.lerp(delta, t.prevZ, t.getZ());

        Vec3d cam = context.camera().getPos();
        Matrix4f matrix = context.matrixStack().peek().getPositionMatrix();
        VertexConsumer buffer = context.consumers().getBuffer(RenderLayer.getLightning());

        int strips = PanelConfig.espStrips;
        double radius = PanelConfig.espRadius + t.getWidth() / 2.0;
        float height = t.getHeight();
        float band = height * BAND_FRACTION;
        float bottom = (float) (py - cam.y);
        double spinBase = PanelConfig.espSpin * age;

        for (int i = 0; i < strips; i++) {
            double angle = spinBase + 2.0 * Math.PI * i / strips;
            double cx = px + Math.cos(angle) * radius - cam.x;
            double cz = pz + Math.sin(angle) * radius - cam.z;

            // Each strip rises along the body and fades at both ends of its travel.
            double phase = ((age * RISE_CYCLES_PER_SECOND) + (double) i / strips) % 1.0;
            float y0 = bottom + (float) phase * (height - band);
            float y1 = y0 + band;
            float shimmer = (float) Math.sin(phase * Math.PI);

            // Camera-facing right vector: cross(up, direction to camera), horizontal.
            double dx = -cx;
            double dz = -cz;
            double len = Math.hypot(dx, dz);
            if (len < 1.0e-6) continue;
            double rx = dz / len;
            double rz = -dx / len;

            float core = strength * shimmer;
            quad(buffer, matrix, cx, cz, rx, rz, y0, y1, CORE_HALF_WIDTH, core);
            quad(buffer, matrix, cx, cz, rx, rz, y0, y1, GLOW_HALF_WIDTH, core * glow * 0.35f);
        }
    }

    /** Two-sided white quad with the given strength (0..1) as alpha. */
    private static void quad(VertexConsumer c, Matrix4f m, double cx, double cz,
                             double rx, double rz, float y0, float y1, float halfWidth, float alpha) {
        int a = Math.round(Math.max(0.0f, Math.min(1.0f, alpha)) * 255.0f);
        if (a <= 0) return;

        float x0 = (float) (cx - rx * halfWidth);
        float z0 = (float) (cz - rz * halfWidth);
        float x1 = (float) (cx + rx * halfWidth);
        float z1 = (float) (cz + rz * halfWidth);

        // Front face
        c.vertex(m, x0, y0, z0).color(255, 255, 255, a);
        c.vertex(m, x1, y0, z1).color(255, 255, 255, a);
        c.vertex(m, x1, y1, z1).color(255, 255, 255, a);
        c.vertex(m, x0, y1, z0).color(255, 255, 255, a);
        // Back face (reverse winding) so culling cannot hide the strip
        c.vertex(m, x0, y1, z0).color(255, 255, 255, a);
        c.vertex(m, x1, y1, z1).color(255, 255, 255, a);
        c.vertex(m, x1, y0, z1).color(255, 255, 255, a);
        c.vertex(m, x0, y0, z0).color(255, 255, 255, a);
    }
}
