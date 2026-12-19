package com.lunyx.combat.module;

import com.lunyx.combat.config.ModConfig;
import com.lunyx.combat.util.InvUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

public class AutoMaceModule {
    private int savedSlot = -1;
    private boolean swapped = false;

    // Stun-slam follow-up
    private boolean pendingMaceFollowUp = false;
    private int followUpTargetId = -1;
    private long followUpAtMs = 0;
    private int lastStunAxeTargetId = -1;

    /**
     * Called from mixin at HEAD of MinecraftClient.doAttack().
     * Kept for compatibility; main logic runs in tick().
     */
    public void onAttackStart(MinecraftClient client) {
        // no-op: auto mace is handled in tick()
    }

    /**
     * Called from mixin at RETURN of MinecraftClient.doAttack().
     */
    public void onAttackEnd(MinecraftClient client) {
        // no-op: auto mace is handled in tick()
    }

    public void tick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;
        ModConfig.Data cfg = ModConfig.get();
        if (!cfg.autoMaceEnabled) {
            reset(client);
            return;
        }
        if (client.currentScreen != null) return;

        // Complete pending stun-slam: after delay, hit with mace.
        if (pendingMaceFollowUp) {
            if (System.currentTimeMillis() < followUpAtMs) return;
            Entity target = client.world != null ? client.world.getEntityById(followUpTargetId) : null;
            int maceSlot = InvUtil.findMace(client);
            if (maceSlot != -1 && target instanceof LivingEntity living && living.isAlive() && living.isAttackable()) {
                InvUtil.selectSlot(client, maceSlot);
                client.interactionManager.attackEntity(client.player, target);
                client.player.swingHand(Hand.MAIN_HAND);
            }
            restoreSlot(client);
            clearFollowUp();
            return;
        }

        float fall = (float) client.player.fallDistance;
        if (fall < (float) cfg.maceMinFallBlocks) {
            // below threshold: restore if we swapped for some reason
            if (swapped) restoreSlot(client);
            lastStunAxeTargetId = -1;
            return;
        }

        if (!(client.crosshairTarget instanceof EntityHitResult ehr)) {
            if (swapped) restoreSlot(client);
            lastStunAxeTargetId = -1;
            return;
        }
        Entity target = ehr.getEntity();
        if (!(target instanceof LivingEntity living) || !target.isAttackable() || !target.isAlive()) {
            if (swapped) restoreSlot(client);
            lastStunAxeTargetId = -1;
            return;
        }
        // if target changed or stopped blocking, allow stun-slam again
        if (lastStunAxeTargetId != -1 && (lastStunAxeTargetId != living.getId() || !isBlocking(living))) {
            lastStunAxeTargetId = -1;
        }

        // Respect attack cooldown so we don't spam every tick.
        if (client.player.getAttackCooldownProgress(0.0f) < 1.0f) return;

        int maceSlot = InvUtil.findMace(client);
        if (maceSlot == -1) {
            if (swapped) restoreSlot(client);
            return;
        }

        int current = InvUtil.getSelectedSlot(client);

        // Stun slam: blocking target -> axe hit first, then schedule mace hit.
        if (cfg.maceStunSlam && isBlocking(living) && lastStunAxeTargetId != living.getId()) {
            int axeSlot = InvUtil.findAxe(client);
            if (axeSlot != -1) {
                if (savedSlot == -1) savedSlot = current;
                InvUtil.selectSlot(client, axeSlot);
                swapped = true;
                client.interactionManager.attackEntity(client.player, target);
                client.player.swingHand(Hand.MAIN_HAND);
                lastStunAxeTargetId = living.getId();
                pendingMaceFollowUp = true;
                followUpTargetId = target.getId();
                followUpAtMs = System.currentTimeMillis() + Math.max(0, cfg.maceDelayMs);
                // If delay is 0, we'll do the follow-up on the next tick.
                return;
            }
            // no axe -> fall through to normal mace
        }

        // Normal mace: swap, hit, restore.
        if (savedSlot == -1) savedSlot = current;
        if (current != maceSlot) {
            InvUtil.selectSlot(client, maceSlot);
        }
        swapped = true;
        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        restoreSlot(client);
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
    }

    private boolean isBlocking(LivingEntity living) {
        try {
            return living.isBlocking();
        } catch (Throwable t) {
            return false;
        }
    }
}
