package com.lunyx.combat.module;

import com.lunyx.combat.config.ModConfig;
import com.lunyx.combat.util.InvUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.List;

public class AutoMaceModule {
    private int savedSlot = -1;
    private boolean swapped = false;

    // Stun-slam follow-up
    private boolean pendingMaceFollowUp = false;
    private int followUpTargetId = -1;
    private long followUpAtMs = 0;
    private int lastStunAxeTargetId = -1;

    // single-hit guard
    private int lastHitTargetId = -1;
    private long lastHitMs = 0;

    public void onAttackStart(MinecraftClient client) { }
    public void onAttackEnd(MinecraftClient client) { }

    public void tick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null || client.world == null) return;
        ModConfig.Data cfg = ModConfig.get();
        if (!cfg.autoMaceEnabled) {
            reset(client);
            return;
        }
        if (client.currentScreen != null) return;

        // Complete pending stun-slam: after delay, hit with mace once.
        if (pendingMaceFollowUp) {
            if (System.currentTimeMillis() < followUpAtMs) return;
            Entity target = client.world.getEntityById(followUpTargetId);
            int maceSlot = InvUtil.findMace(client);
            if (maceSlot != -1 && target instanceof LivingEntity living && living.isAlive() && living.isAttackable()) {
                InvUtil.selectSlot(client, maceSlot);
                attack(client, living);
            }
            restoreSlot(client);
            clearFollowUp();
            return;
        }

        LivingEntity target = findTarget(client, cfg);
        if (target == null) {
            if (swapped) restoreSlot(client);
            lastStunAxeTargetId = -1;
            // allow re-hit when target leaves range / disappears
            lastHitTargetId = -1;
            return;
        }

        // only 1 hit per target, but allow again after short cooldown
        if (lastHitTargetId == target.getId() && (System.currentTimeMillis() - lastHitMs) < 800) return;

        // Respect attack cooldown.
        if (client.player.getAttackCooldownProgress(0.0f) < 1.0f) return;

        int maceSlot = InvUtil.findMace(client);
        if (maceSlot == -1) {
            if (swapped) restoreSlot(client);
            return;
        }

        int current = InvUtil.getSelectedSlot(client);

        // Stun slam: blocking target -> axe hit first, then schedule mace hit.
        if (cfg.maceStunSlam && isBlocking(target)) {
            int axeSlot = InvUtil.findAxe(client);
            if (axeSlot != -1) {
                if (savedSlot == -1) savedSlot = current;
                InvUtil.selectSlot(client, axeSlot);
                swapped = true;
                attack(client, target);
                lastStunAxeTargetId = target.getId();
                pendingMaceFollowUp = true;
                followUpTargetId = target.getId();
                followUpAtMs = System.currentTimeMillis() + Math.max(0, cfg.maceDelayMs);
                // mark as hit so we don't repeat; follow-up will land the mace
                lastHitTargetId = target.getId();
                lastHitMs = System.currentTimeMillis();
                return;
            }
        }

        // Normal mace: swap, hit once, restore.
        if (savedSlot == -1) savedSlot = current;
        if (current != maceSlot) {
            InvUtil.selectSlot(client, maceSlot);
        }
        swapped = true;
        attack(client, target);
        lastHitTargetId = target.getId();
        lastHitMs = System.currentTimeMillis();
        restoreSlot(client);
    }

    private LivingEntity findTarget(MinecraftClient client, ModConfig.Data cfg) {
        // "range" in blocks - use maceMinFallBlocks as the configured range value.
        double range = Math.max(1.0, (double) cfg.maceMinFallBlocks);
        // Prefer crosshair target if it's a valid living entity in range.
        if (client.crosshairTarget instanceof EntityHitResult ehr) {
            Entity e = ehr.getEntity();
            if (e instanceof LivingEntity living && living.isAlive() && living.isAttackable()
                    && e != client.player && client.player.distanceTo(e) <= range) {
                return living;
            }
        }
        // Fallback: nearest living player within range (killaura-like trigger).
        Vec3d p = new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ());
        Box box = client.player.getBoundingBox().expand(range);
        List<PlayerEntity> players = client.world.getEntitiesByClass(PlayerEntity.class, box,
                pl -> pl != client.player && pl.isAlive() && pl.isAttackable() && !pl.isSpectator());
        return players.stream()
                .filter(pl -> client.player.distanceTo(pl) <= range)
                .min(Comparator.comparingDouble(pl -> pl.squaredDistanceTo(p.x, p.y, p.z)))
                .orElse(null);
    }

    private void attack(MinecraftClient client, LivingEntity target) {
        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
    }

    private void restoreSlot(MinecraftClient client) {
        if (client.player != null && savedSlot >= 0 && savedSlot <= 8) {
            int cur = InvUtil.getSelectedSlot(client);
            if (cur != savedSlot) {
                InvUtil.selectSlot(client, savedSlot);
            }
        }
        savedSlot = -1;
        swapped = false;
    }

    private void clearFollowUp() {
        pendingMaceFollowUp = false;
        followUpTargetId = -1;
        followUpAtMs = 0;
    }

    private void reset(MinecraftClient client) {
        restoreSlot(client);
        clearFollowUp();
        lastStunAxeTargetId = -1;
        lastHitTargetId = -1;
    }

    private boolean isBlocking(LivingEntity living) {
        try { return living.isBlocking(); } catch (Throwable t) { return false; }
    }
}
