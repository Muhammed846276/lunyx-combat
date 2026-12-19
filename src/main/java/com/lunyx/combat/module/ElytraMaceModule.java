package com.lunyx.combat.module;

import com.lunyx.combat.config.ModConfig;
import com.lunyx.combat.util.InvUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.List;

public class ElytraMaceModule {
    private enum State { IDLE, CHASE, DROP, DONE }

    private State state = State.IDLE;
    private int targetId = -1;
    private int fireworkCooldown = 0;
    private int savedMaceSlot = -1;
    private boolean didHit = false;
    private long stateSinceMs = 0;

    public void tick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null || client.world == null) return;
        ModConfig.Data cfg = ModConfig.get();
        if (!cfg.elytraMaceEnabled) {
            reset();
            return;
        }
        if (client.currentScreen != null) return;

        PlayerEntity target = findTarget(client, cfg);
        if (target == null) {
            // keep chasing last target briefly? no, reset
            if (state != State.IDLE) reset();
            return;
        }
        targetId = target.getId();

        boolean wearingElytra = client.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
        boolean gliding = client.player.isGliding();

        // Aim toward target always while active (even if aim assist off)
        aimAt(client, new Vec3d(target.getX(), target.getY(), target.getZ()).add(0, target.getHeight() * 0.5, 0));

        if (state == State.IDLE || state == State.DONE) {
            if (didHit && client.player.distanceTo(target) > 2.0f) {
                // wait until out of range/reset
            }
            if (wearingElytra) {
                state = State.CHASE;
                stateSinceMs = System.currentTimeMillis();
                didHit = false;
            } else {
                // If not wearing elytra but maybe gliding/has one, try to equip? skip.
                return;
            }
        }

        if (state == State.CHASE) {
            // Start gliding if airborne
            if (wearingElytra && !gliding && !client.player.isOnGround() && client.player.getVelocity().y < 0) {
                // client will start gliding on its own when jumping in air in vanilla; we can try sending start fall flying
                try {
                    client.player.startGliding();
                } catch (Throwable ignored) {}
            }

            // Use firework to boost toward/above target
            if (fireworkCooldown > 0) fireworkCooldown--;
            double dy = (client.player.getY() - target.getY());
            double horizontal = horizontalDist(new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ()), new Vec3d(target.getX(), target.getY(), target.getZ()));
            boolean needBoost = horizontal > 4.0 || dy < 2.0;
            if (needBoost && fireworkCooldown <= 0) {
                useFirework(client);
                fireworkCooldown = Math.max(2, cfg.elytraMaceFireworkDelayTicks);
            }

            // Transition to DROP when above target and close horizontally
            if (client.player.getY() > target.getY() + 2.0 && horizontal < 6.0) {
                state = State.DROP;
                stateSinceMs = System.currentTimeMillis();
            }
            // timeout safety
            if (System.currentTimeMillis() - stateSinceMs > 15000) {
                reset();
            }
            return;
        }

        if (state == State.DROP) {
            // keep aiming at target
            aimAt(client, new Vec3d(target.getX(), target.getY(), target.getZ()).add(0, target.getHeight() * 0.5, 0));
            double yDiff = client.player.getY() - target.getY();
            double horizontal = horizontalDist(new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ()), new Vec3d(target.getX(), target.getY(), target.getZ()));

            // when 1-2 blocks above and close, equip armor + mace and hit
            if (!didHit && yDiff >= 1.0 && yDiff <= 3.5 && horizontal < 4.5) {
                equipBestChestplate(client); // swap elytra -> armor
                doMaceHit(client, target);
                didHit = true;
                state = State.DONE;
                stateSinceMs = System.currentTimeMillis();
                return;
            }

            // If we fell past target or too far, reset
            if (yDiff < 0.5 || horizontal > 10.0 || client.player.isOnGround()) {
                if (!didHit && horizontal < 4.0 && yDiff >= 0 && yDiff < 4.0) {
                    equipBestChestplate(client);
                    doMaceHit(client, target);
                    didHit = true;
                }
                state = State.DONE;
                stateSinceMs = System.currentTimeMillis();
            }
            return;
        }

        if (state == State.DONE) {
            // reset once far away so it can trigger again
            if (System.currentTimeMillis() - stateSinceMs > 1500) {
                reset();
            }
        }
    }

    private PlayerEntity findTarget(MinecraftClient client, ModConfig.Data cfg) {
        double range = Math.max(5.0, cfg.elytraMaceRange);
        Vec3d p = new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ());
        Box box = client.player.getBoundingBox().expand(range);
        List<PlayerEntity> players = client.world.getEntitiesByClass(PlayerEntity.class, box,
                pl -> pl != client.player && pl.isAlive() && pl.isAttackable() && !pl.isSpectator());
        return players.stream()
                .filter(pl -> client.player.distanceTo(pl) <= range)
                .min(Comparator.comparingDouble(pl -> pl.squaredDistanceTo(p.x, p.y, p.z)))
                .orElse(null);
    }

    private void aimAt(MinecraftClient client, Vec3d targetPos) {
        Vec3d eye = client.player.getEyePos();
        Vec3d d = targetPos.subtract(eye);
        double horiz = Math.sqrt(d.x * d.x + d.z * d.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(d.y, horiz)));
        client.player.setYaw(yaw);
        client.player.setPitch(pitch);
    }

    private void useFirework(MinecraftClient client) {
        int slot = InvUtil.findHotbarSlot(client, s -> s.isOf(Items.FIREWORK_ROCKET));
        if (slot == -1) return;
        int cur = InvUtil.getSelectedSlot(client);
        InvUtil.selectSlot(client, slot);
        client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
        client.player.swingHand(Hand.MAIN_HAND);
        InvUtil.selectSlot(client, cur);
    }

    private void equipBestChestplate(MinecraftClient client) {
        try {
            if (client.player == null || client.interactionManager == null) return;
            ItemStack chest = client.player.getEquippedStack(EquipmentSlot.CHEST);
            if (!chest.isOf(Items.ELYTRA)) return; // already armor or something else
            // Find chestplate in player inventory (main + hotbar)
            int invSlot = findChestplateSlot(client);
            if (invSlot == -1) return;
            // Convert to screen slot index for player inventory: armor chest is 6 in player screen handling.
            // In PlayerScreenHandler: 0 craft output,1-4 craft,5 helmet,6 chest,7 legs,8 boots,9-35 main,36-44 hotbar
            int screenSlot = invSlotToScreenSlot(invSlot);
            if (screenSlot == -1) return;
            int syncId = client.player.currentScreenHandler.syncId;
            // pickup chestplate, place on chest armor slot (6), pickup elytra, place back
            client.interactionManager.clickSlot(syncId, screenSlot, 0, SlotActionType.PICKUP, client.player);
            client.interactionManager.clickSlot(syncId, 6, 0, SlotActionType.PICKUP, client.player);
            client.interactionManager.clickSlot(syncId, screenSlot, 0, SlotActionType.PICKUP, client.player);
        } catch (Throwable ignored) {
        }
    }

    private int findChestplateSlot(MinecraftClient client) {
        // search hotbar then main inventory (skip armor/offhand)
        for (int i = 0; i < 36; i++) {
            ItemStack s = client.player.getInventory().getStack(i);
            if (s.isEmpty()) continue;
            if (s.isOf(Items.NETHERITE_CHESTPLATE) || s.isOf(Items.DIAMOND_CHESTPLATE)
                    || s.isOf(Items.IRON_CHESTPLATE) || s.isOf(Items.GOLDEN_CHESTPLATE)
                    || s.isOf(Items.CHAINMAIL_CHESTPLATE) || s.isOf(Items.LEATHER_CHESTPLATE)) {
                return i;
            }
        }
        return -1;
    }

    private int invSlotToScreenSlot(int invSlot) {
        // invSlot 0-8 hotbar -> screen 36-44, 9-35 main -> screen 9-35
        if (invSlot >= 0 && invSlot <= 8) return invSlot + 36;
        if (invSlot >= 9 && invSlot <= 35) return invSlot;
        return -1;
    }

    private void doMaceHit(MinecraftClient client, PlayerEntity target) {
        int maceSlot = InvUtil.findMace(client);
        if (maceSlot == -1) return;
        int cur = InvUtil.getSelectedSlot(client);
        savedMaceSlot = cur;
        InvUtil.selectSlot(client, maceSlot);
        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        // restore slot
        InvUtil.selectSlot(client, cur);
    }

    private double horizontalDist(Vec3d a, Vec3d b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private void reset() {
        state = State.IDLE;
        targetId = -1;
        fireworkCooldown = 0;
        savedMaceSlot = -1;
        // didHit stays until a new chase starts
    }
}
