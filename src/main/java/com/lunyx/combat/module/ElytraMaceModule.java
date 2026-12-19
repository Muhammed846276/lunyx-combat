package com.lunyx.combat.module;

import com.lunyx.combat.config.ModConfig;
import com.lunyx.combat.util.InvUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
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
    private enum State { IDLE, APPROACH, BOOSTED, FALLING, DONE }

    private State state = State.IDLE;
    private boolean didHit = false;
    private boolean boosted = false;
    private int fireworkCooldown = 0;
    private int savedSlot = -1;
    private long stateSinceMs = 0;

    public void tick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null || client.world == null) return;
        ModConfig.Data cfg = ModConfig.get();
        if (!cfg.elytraMaceEnabled) {
            reset(client);
            return;
        }
        if (client.currentScreen != null) return;

        PlayerEntity target = findTarget(client, cfg);
        if (target == null) {
            if (state != State.IDLE) reset(client);
            return;
        }

        // Aim toward target generally; during boost we aim up.

        boolean wearingElytra = client.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
        boolean gliding = client.player.isGliding();
        double horizontal = horizontalDist(new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ()), new Vec3d(target.getX(), target.getY(), target.getZ()));
        double yDiff = client.player.getY() - target.getY();

        if (state == State.DONE) {
            // allow retrigger when far away again
            if (horizontal > 15.0 || System.currentTimeMillis() - stateSinceMs > 2000) {
                reset(client);
            }
            return;
        }

        if (state == State.IDLE) {
            // Start when elytra equipped/gliding and moving toward target
            if (wearingElytra || gliding) {
                state = State.APPROACH;
                stateSinceMs = System.currentTimeMillis();
                didHit = false;
                boosted = false;
            } else {
                return;
            }
        }

        if (state == State.APPROACH) {
            if (!wearingElytra && !gliding) { reset(client); return; }

            // Fly toward target
            aimAt(client, new Vec3d(target.getX(), target.getY(), target.getZ()).add(0, target.getHeight() * 0.5, 0));

            // When within 10 blocks horizontally, look up and boost with firework
            if (horizontal <= 10.0 && !boosted) {
                if (fireworkCooldown > 0) fireworkCooldown--;
                // aim upward for boost
                client.player.setPitch(-80f);
                if (fireworkCooldown <= 0) {
                    boolean used = useFirework(client);
                    boosted = true;
                    fireworkCooldown = Math.max(2, cfg.elytraMaceFireworkDelayTicks);
                    state = State.BOOSTED;
                    stateSinceMs = System.currentTimeMillis();
                }
                return;
            } else {
                // keep nudging forward with occasional firework if far
                if (fireworkCooldown > 0) fireworkCooldown--;
                if (horizontal > 15.0 && fireworkCooldown <= 0 && wearingElytra) {
                    useFirework(client);
                    fireworkCooldown = Math.max(10, cfg.elytraMaceFireworkDelayTicks);
                }
            }

            // If we somehow got above target already, go to falling
            if (client.player.getY() > target.getY() + 3.0 && horizontal < 8.0) {
                state = State.BOOSTED;
                stateSinceMs = System.currentTimeMillis();
            }
            if (System.currentTimeMillis() - stateSinceMs > 20000) reset(client);
            return;
        }

        if (state == State.BOOSTED) {
            // After boost, wait until we are above target and starting to fall
            aimAt(client, new Vec3d(target.getX(), target.getY(), target.getZ()).add(0, target.getHeight() * 0.5, 0));
            if (client.player.getVelocity().y < 0 && client.player.getY() > target.getY() + 1.5) {
                state = State.FALLING;
                stateSinceMs = System.currentTimeMillis();
            }
            // timeout -> try falling logic anyway
            if (System.currentTimeMillis() - stateSinceMs > 3000) {
                state = State.FALLING;
                stateSinceMs = System.currentTimeMillis();
            }
            return;
        }

        if (state == State.FALLING) {
            aimAt(client, new Vec3d(target.getX(), target.getY(), target.getZ()).add(0, target.getHeight() * 0.5, 0));
            yDiff = client.player.getY() - target.getY();
            horizontal = horizontalDist(new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ()), new Vec3d(target.getX(), target.getY(), target.getZ()));

            // 2 blocks above target's head: equip armor and switch to mace, then hit
            if (!didHit && yDiff <= 2.5 && yDiff >= 0.0 && horizontal < 3.5) {
                equipBestChestplate(client);
                selectMace(client);
                // hit when close enough
                if (horizontal < 3.0 && yDiff <= 3.0) {
                    doMaceHit(client, target);
                    didHit = true;
                }
                state = State.DONE;
                stateSinceMs = System.currentTimeMillis();
                restoreSlot(client);
                return;
            }

            // If already very close / passed through
            if (!didHit && horizontal < 2.5 && yDiff < 1.0 && yDiff > -1.0) {
                equipBestChestplate(client);
                selectMace(client);
                doMaceHit(client, target);
                didHit = true;
                state = State.DONE;
                stateSinceMs = System.currentTimeMillis();
                restoreSlot(client);
                return;
            }

            // missed
            if (client.player.isOnGround() || yDiff < -2.0 || horizontal > 12.0) {
                restoreSlot(client);
                state = State.DONE;
                stateSinceMs = System.currentTimeMillis();
            }
            return;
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

    private boolean useFirework(MinecraftClient client) {
        int slot = InvUtil.findHotbarSlot(client, s -> s.isOf(Items.FIREWORK_ROCKET));
        if (slot == -1) return false;
        int cur = InvUtil.getSelectedSlot(client);
        InvUtil.selectSlot(client, slot);
        client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
        client.player.swingHand(Hand.MAIN_HAND);
        InvUtil.selectSlot(client, cur);
        return true;
    }

    private void equipBestChestplate(MinecraftClient client) {
        try {
            if (client.player == null || client.interactionManager == null) return;
            ItemStack chest = client.player.getEquippedStack(EquipmentSlot.CHEST);
            if (!chest.isOf(Items.ELYTRA)) return;
            int invSlot = findChestplateSlot(client);
            if (invSlot == -1) return;
            int screenSlot = invSlotToScreenSlot(invSlot);
            if (screenSlot == -1) return;
            int syncId = client.player.currentScreenHandler.syncId;
            client.interactionManager.clickSlot(syncId, screenSlot, 0, SlotActionType.PICKUP, client.player);
            client.interactionManager.clickSlot(syncId, 6, 0, SlotActionType.PICKUP, client.player);
            client.interactionManager.clickSlot(syncId, screenSlot, 0, SlotActionType.PICKUP, client.player);
        } catch (Throwable ignored) { }
    }

    private int findChestplateSlot(MinecraftClient client) {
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
        if (invSlot >= 0 && invSlot <= 8) return invSlot + 36;
        if (invSlot >= 9 && invSlot <= 35) return invSlot;
        return -1;
    }

    private void selectMace(MinecraftClient client) {
        int maceSlot = InvUtil.findMace(client);
        if (maceSlot == -1) return;
        int cur = InvUtil.getSelectedSlot(client);
        if (savedSlot == -1) savedSlot = cur;
        InvUtil.selectSlot(client, maceSlot);
    }

    private void doMaceHit(MinecraftClient client, PlayerEntity target) {
        if (client.interactionManager == null || client.player == null) return;
        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
    }

    private void restoreSlot(MinecraftClient client) {
        if (client.player != null && savedSlot >= 0 && savedSlot <= 8) {
            InvUtil.selectSlot(client, savedSlot);
        }
        savedSlot = -1;
    }

    private double horizontalDist(Vec3d a, Vec3d b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private void reset(MinecraftClient client) {
        restoreSlot(client);
        state = State.IDLE;
        didHit = false;
        boosted = false;
        fireworkCooldown = 0;
        stateSinceMs = 0;
    }
}
