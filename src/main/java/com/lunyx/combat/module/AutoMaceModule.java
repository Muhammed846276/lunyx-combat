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
    private boolean swappedThisAttack = false;

    // Stun-slam follow-up
    private boolean pendingMaceFollowUp = false;
    private int followUpTargetId = -1;
    private long followUpAtMs = 0;

    /**
     * Called from mixin at HEAD of MinecraftClient.doAttack().
     * Swaps to mace (or axe for stun-slam first hit) before vanilla attack executes.
     */
    public void onAttackStart(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;
        ModConfig.Data cfg = ModConfig.get();
        if (!cfg.autoMaceEnabled) return;
        if (client.currentScreen != null) return;

        // Must be targeting a living entity
        if (!(client.crosshairTarget instanceof EntityHitResult ehr)) return;
        Entity target = ehr.getEntity();
        if (!(target instanceof LivingEntity living)) return;
        if (!target.isAttackable() || !target.isAlive()) return;

        // Only when falling enough (mace smash condition)
        float fall = (float) client.player.fallDistance;
        if (fall < (float) cfg.maceMinFallBlocks) return;

        int maceSlot = InvUtil.findMace(client);
        if (maceSlot == -1) return;

        int current = InvUtil.getSelectedSlot(client);

        // Stun slam: target blocking -> hit with axe first, schedule mace follow-up
        if (cfg.maceStunSlam && isBlocking(living)) {
            int axeSlot = InvUtil.findAxe(client);
            if (axeSlot != -1) {
                if (savedSlot == -1) savedSlot = current;
                if (axeSlot != current) {
                    InvUtil.selectSlot(client, axeSlot);
                }
                swappedThisAttack = true;
                pendingMaceFollowUp = true;
                followUpTargetId = target.getId();
                followUpAtMs = System.currentTimeMillis() + Math.max(0, cfg.maceDelayMs);
                return;
            }
            // no axe found, fall through to normal mace
        }

        // Normal mace swap
        if (current != maceSlot) {
            if (savedSlot == -1) savedSlot = current;
            InvUtil.selectSlot(client, maceSlot);
            swappedThisAttack = true;
        }
        // If already on mace, no swap/restore needed; vanilla attack proceeds with mace.
    }

    /**
     * Called from mixin at RETURN of MinecraftClient.doAttack().
     * Restores previous slot after the attack.
     */
    public void onAttackEnd(MinecraftClient client) {
        if (!swappedThisAttack) return;
        if (client.player == null) { swappedThisAttack = false; savedSlot = -1; return; }

        // If a stun-slam follow-up is pending, don't restore yet (we'll restore after mace hit)
        if (pendingMaceFollowUp) {
            swappedThisAttack = false;
            return;
        }

        restoreSlot(client);
        swappedThisAttack = false;
    }

    public void tick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;
        ModConfig.Data cfg = ModConfig.get();
        if (!cfg.autoMaceEnabled) {
            reset(client);
            return;
        }

        if (!pendingMaceFollowUp) return;

        long now = System.currentTimeMillis();
        if (now < followUpAtMs) return;

        Entity target = client.world != null ? client.world.getEntityById(followUpTargetId) : null;
        int maceSlot = InvUtil.findMace(client);
        if (maceSlot == -1 || target == null || !target.isAlive() || !(target instanceof LivingEntity)) {
            restoreSlot(client);
            clearFollowUp();
            return;
        }

        // Swap to mace and hit
        InvUtil.selectSlot(client, maceSlot);
        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);

        // Restore to original slot
        restoreSlot(client);
        clearFollowUp();
    }

    private void restoreSlot(MinecraftClient client) {
        if (client.player != null && savedSlot >= 0 && savedSlot <= 8) {
            int cur = InvUtil.getSelectedSlot(client);
            if (cur != savedSlot) {
                InvUtil.selectSlot(client, savedSlot);
            }
        }
        savedSlot = -1;
    }

    private void clearFollowUp() {
        pendingMaceFollowUp = false;
        followUpTargetId = -1;
        followUpAtMs = 0;
        swappedThisAttack = false;
    }

    private void reset(MinecraftClient client) {
        if (pendingMaceFollowUp) {
            restoreSlot(client);
        }
        clearFollowUp();
        savedSlot = -1;
        swappedThisAttack = false;
    }

    private boolean isBlocking(LivingEntity living) {
        try {
            return living.isBlocking();
        } catch (Throwable t) {
            return false;
        }
    }
}
