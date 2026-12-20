package dev.aether.panel.combat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.Comparator;

/**
 * KillAura for Fabric 1.21.4 (Yarn).
 *
 * One rotation method (silent: the server gets a look packet only for the
 * swing tick, the camera never moves) and one crit method (attack only when
 * a vanilla critical hit is possible; on the ground with cooldown ready the
 * aura jumps so that the descent produces the crit).
 *
 * Call {@link #onTick()} from ClientTickEvents.START_CLIENT_TICK.
 *
 * Constants below are from vanilla 1.21.4 behaviour as I know it, not
 * measured on your build. Verify them with a test server before relying on them.
 */
public final class KillAura {

    public static final KillAura INSTANCE = new KillAura();

    public enum Priority { DISTANCE, HEALTH, ANGLE }

    /** Vanilla melee reach is 3.0 blocks from the eye to the hitbox. Values above this get rejected server-side. */
    public static final double MAX_REACH = 3.0;

    public static final class Settings {
        public double range = 2.9;               // clamped to MAX_REACH
        public double fov = 360.0;               // horizontal, degrees (360 = all around)
        public Priority priority = Priority.DISTANCE;
        public boolean attackPlayers = true;
        public boolean attackHostile = true;
        public boolean attackAnimals = false;
        public boolean attackInvisible = false;
        public boolean throughWalls = false;

        public float cooldownThreshold = 0.95f;  // weapon cooldown progress required before a hit
        public boolean requireWeapon = false;
        public boolean pauseInScreens = true;
        public boolean pauseWhileUsingItem = true;

        public boolean jumpAssist = true;        // crit-only mode: on ground and ready, jump so the next hit can crit
        /** true: only land vanilla crits (jump, then hit on the way down). false: hit whenever the cooldown is ready. */
        public boolean critOnly = true;
    }

    public final Settings s = new Settings();

    /** Vanilla: sprinting blocks the crit bonus. */
    private static final boolean CRIT_BLOCKED_BY_SPRINT = true;

    private boolean enabled;
    private LivingEntity target;
    /** True while the aura itself is holding the jump key for one tick. */
    private boolean jumpKeyHeldByAura;

    private KillAura() {}

    public boolean isEnabled() { return enabled; }
    public LivingEntity getTarget() { return target; }

    public void toggle() { setEnabled(!enabled); }

    public void setEnabled(boolean value) {
        enabled = value;
        target = null;
    }

    public void onTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        ClientWorld w = mc.world;
        target = null;

        // Release the jump key that the aura pressed on the previous tick.
        if (jumpKeyHeldByAura) {
            mc.options.jumpKey.setPressed(false);
            jumpKeyHeldByAura = false;
        }

        if (!enabled || p == null || w == null
                || mc.interactionManager == null || mc.getNetworkHandler() == null) return;
        if (!p.isAlive() || p.isSpectator()) return;
        if (s.pauseInScreens && mc.currentScreen != null) return;
        if (s.pauseWhileUsingItem && p.isUsingItem()) return;
        if (s.requireWeapon && !holdingWeapon(p)) return;

        LivingEntity best = findTarget(p, w);
        if (best == null) return;
        target = best;

        // Cooldown first: a hit before the cooldown is ready does less damage and is never a crit.
        if (p.getAttackCooldownProgress(0.5f) < s.cooldownThreshold) return;

        // Default: hit as soon as the cooldown is ready. Sprinting blocks the crit bonus, and
        // auto-sprint re-enables it every tick while W is held, so crit-only never lands in that case.
        if (!s.critOnly || canCritNow(p)) {
            attack(mc, p, best);
            return;
        }

        // In the air the only thing left that blocks the crit is sprinting: drop it, so the
        // next tick can crit (the stop-sprint packet goes out this tick, before the attack).
        if (!p.isOnGround() && p.isSprinting()) {
            p.setSprinting(false);
            return;
        }

        // Not falling yet. Jump-assist only from the ground, while the weapon is ready and no crit block is active.
        // LivingEntity#jump() is protected, so the aura presses the jump key for one tick instead.
        if (s.jumpAssist && p.isOnGround() && canStartCritJump(p)) {
            p.setSprinting(false);
            mc.options.jumpKey.setPressed(true);
            jumpKeyHeldByAura = true;
        }
        // Otherwise wait. We do not attack without a crit, so a missed window costs time, not damage.
    }

    // ---------------------------------------------------------------- attack

    private void attack(MinecraftClient mc, ClientPlayerEntity p, LivingEntity t) {
        Vec3d eye = p.getEyePos();
        float[] rot = rotationTo(eye, closestPoint(eye, t.getBoundingBox()));
        // Silent rotation: look at the target for this one packet, then restore the real look.
        sendLook(mc, p, rot[0], rot[1]);
        mc.interactionManager.attackEntity(p, t);
        p.swingHand(Hand.MAIN_HAND);
        TargetEsp.INSTANCE.onHit(t);
        sendLook(mc, p, p.getYaw(), p.getPitch());
    }

    // ---------------------------------------------------------------- crit checks

    /** Vanilla crit: falling (fallDistance > 0), airborne, not sprinting and no block that cancels the bonus. */
    private boolean canCritNow(ClientPlayerEntity p) {
        return p.fallDistance > 0.0f
                && !p.isOnGround()
                && !p.isClimbing()
                && !p.isTouchingWater()
                && !p.hasStatusEffect(StatusEffects.BLINDNESS)
                && !p.hasVehicle()
                && !(CRIT_BLOCKED_BY_SPRINT && p.isSprinting());
    }

    private boolean canStartCritJump(ClientPlayerEntity p) {
        return !p.isClimbing()
                && !p.isTouchingWater()
                && !p.isInLava()
                && !p.hasVehicle()
                && !p.hasStatusEffect(StatusEffects.BLINDNESS)
                && !p.getAbilities().flying
                && !p.horizontalCollision;
    }

    // ---------------------------------------------------------------- targets

    private LivingEntity findTarget(ClientPlayerEntity p, ClientWorld w) {
        Vec3d eye = p.getEyePos();
        double maxRange = Math.min(MAX_REACH, Math.max(0.5, s.range));
        Box search = p.getBoundingBox().expand(maxRange + 1.0);

        Comparator<LivingEntity> cmp = switch (s.priority) {
            case DISTANCE -> Comparator.comparingDouble(e -> distanceTo(eye, e));
            case HEALTH -> Comparator.comparingDouble(LivingEntity::getHealth);
            case ANGLE -> Comparator.comparingDouble(e -> yawDelta(p, eye, e));
        };

        return w.getOtherEntities(p, search, e -> isValidTarget(p, e)).stream()
                .map(e -> (LivingEntity) e)
                .filter(e -> distanceTo(eye, e) <= maxRange)
                .filter(e -> s.fov >= 360.0 || yawDelta(p, eye, e) <= s.fov / 2.0)
                .filter(e -> s.throughWalls || canSee(p, w, eye, e))
                .min(cmp)
                .orElse(null);
    }

    private boolean isValidTarget(ClientPlayerEntity p, Entity e) {
        if (!(e instanceof LivingEntity le) || e == p) return false;
        if (!le.isAlive() || le.isRemoved() || le.getHealth() <= 0.0f) return false;
        if (le instanceof ArmorStandEntity) return false;
        if (le.isInvisible() && !s.attackInvisible) return false;
        if (le instanceof PlayerEntity pe) return s.attackPlayers && !pe.isSpectator();
        if (le instanceof Monster) return s.attackHostile;
        if (le instanceof net.minecraft.entity.passive.AnimalEntity) return s.attackAnimals;
        return false;
    }

    private boolean holdingWeapon(ClientPlayerEntity p) {
        return p.getMainHandStack().isIn(ItemTags.SWORDS) || p.getMainHandStack().isIn(ItemTags.AXES);
    }

    private boolean canSee(ClientPlayerEntity p, ClientWorld w, Vec3d eye, LivingEntity e) {
        Vec3d to = closestPoint(eye, e.getBoundingBox());
        RaycastContext ctx = new RaycastContext(eye, to,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p);
        return w.raycast(ctx).getType() == HitResult.Type.MISS;
    }

    // ---------------------------------------------------------------- math
    // Minecraft coordinates: Y up, yaw 0 = +Z, pitch -90 = straight up, degrees.

    private static Vec3d closestPoint(Vec3d eye, Box b) {
        return new Vec3d(
                MathHelper.clamp(eye.x, b.minX, b.maxX),
                MathHelper.clamp(eye.y, b.minY, b.maxY),
                MathHelper.clamp(eye.z, b.minZ, b.maxZ));
    }

    private static double distanceTo(Vec3d eye, LivingEntity e) {
        return eye.distanceTo(closestPoint(eye, e.getBoundingBox()));
    }

    static float[] rotationTo(Vec3d from, Vec3d to) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = MathHelper.wrapDegrees((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
        float pitch = MathHelper.clamp((float) -Math.toDegrees(Math.atan2(dy, horizontal)), -90.0f, 90.0f);
        return new float[]{yaw, pitch};
    }

    private double yawDelta(ClientPlayerEntity p, Vec3d eye, LivingEntity e) {
        float yawToTarget = rotationTo(eye, closestPoint(eye, e.getBoundingBox()))[0];
        return Math.abs(MathHelper.wrapDegrees(yawToTarget - p.getYaw()));
    }

    // ---------------------------------------------------------------- network

    private static void sendLook(MinecraftClient mc, ClientPlayerEntity p, float yaw, float pitch) {
        mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                yaw, pitch, p.isOnGround(), p.horizontalCollision));
    }
}
