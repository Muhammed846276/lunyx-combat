package com.lunyx.combat.module;

import com.lunyx.combat.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class AimAssistModule {

    public void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        ModConfig.Data cfg = ModConfig.get();
        if (!cfg.aimAssistEnabled) return;
        if (client.currentScreen != null) return;
        if (cfg.aimAssistRequireClick && !client.options.attackKey.isPressed()) return;

        LivingEntity target = findTarget(client, cfg);
        if (target == null) return;

        // Aim at upper chest / head area for combat relevance
        double aimY = target.getBodyY(0.65);
        Vec3d aimPoint = new Vec3d(target.getX(), aimY, target.getZ());
        Vec3d eye = client.player.getEyePos();
        Vec3d delta = aimPoint.subtract(eye);

        double dx = delta.x;
        double dy = delta.y;
        double dz = delta.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        if (horiz < 1.0E-6 && Math.abs(dy) < 1.0E-6) return;

        float desiredYaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
        float desiredPitch = (float) (-(MathHelper.atan2(dy, horiz) * (180.0 / Math.PI)));

        float currentYaw = client.player.getYaw();
        float currentPitch = client.player.getPitch();
        float yawDiff = MathHelper.wrapDegrees(desiredYaw - currentYaw);
        float pitchDiff = desiredPitch - currentPitch;

        // Small deadzone to avoid jitter when already on target
        if (Math.abs(yawDiff) < 0.3f && Math.abs(pitchDiff) < 0.3f) return;

        float strength = MathHelper.clamp(cfg.aimAssistStrength, 0.05f, 1.0f);
        float newYaw = currentYaw + yawDiff * strength;
        float newPitch = MathHelper.clamp(currentPitch + pitchDiff * strength, -90.0f, 90.0f);

        client.player.setYaw(newYaw);
        client.player.setPitch(newPitch);
    }

    private LivingEntity findTarget(MinecraftClient client, ModConfig.Data cfg) {
        if (client.player == null || client.world == null) return null;
        Vec3d eye = client.player.getEyePos();
        Vec3d look = client.player.getRotationVec(1.0f);
        double range = cfg.aimAssistRange;

        Box box = client.player.getBoundingBox().stretch(look.multiply(range)).expand(1.5, 1.5, 1.5);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;

        for (Entity e : client.world.getOtherEntities(client.player, box, this::isLiving)) {
            LivingEntity living = (LivingEntity) e;
            if (!living.isAlive() || living.isRemoved()) continue;
            if (cfg.aimAssistPlayersOnly && !(living instanceof PlayerEntity)) continue;
            if (living instanceof PlayerEntity p && p.isSpectator()) continue;

            Vec3d aimPoint = new Vec3d(living.getX(), living.getBodyY(0.65), living.getZ());
            double dist = eye.distanceTo(aimPoint);
            if (dist > range || dist < 0.2) continue;

            Vec3d toTarget = aimPoint.subtract(eye).normalize();
            double dot = look.dotProduct(toTarget); // 1 = perfectly centered
            if (dot < 0.25) continue; // outside a reasonable cone

            // Prefer centered + close targets
            double score = (1.0 - dot) * 2.0 + (dist / range) * 0.25;
            if (score < bestScore) {
                bestScore = score;
                best = living;
            }
        }
        return best;
    }

    private boolean isLiving(Entity e) {
        return e instanceof LivingEntity && e.isAttackable();
    }
}
