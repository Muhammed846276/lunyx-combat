package com.lunyx.combat.module;

import com.lunyx.combat.config.ModConfig;
import com.lunyx.combat.util.InvUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

public class AutoPearlModule {
    private boolean wasUsePressed = false;
    private int pendingWindSlot = -1;
    private int returnSlot = -1;
    private int windDelayTicks = 0;

    public void tickStart(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;
        ModConfig.Data cfg = ModConfig.get();

        // Handle pending wind-charge throw after pearl
        if (pendingWindSlot != -1) {
            windDelayTicks--;
            if (windDelayTicks <= 0) {
                doWindThrow(client);
            }
            // Don't process new pearl triggers while a wind throw is pending
            wasUsePressed = client.options.useKey.isPressed();
            return;
        }

        boolean usePressed = client.options.useKey.isPressed();
        boolean justPressed = usePressed && !wasUsePressed;
        wasUsePressed = usePressed;

        if (!cfg.autoPearlEnabled) return;
        if (!justPressed) return;
        if (client.currentScreen != null) return;
        if (!client.player.getMainHandStack().isOf(Items.ENDER_PEARL)) return;

        float pitch = client.player.getPitch();
        boolean lookingUp = pitch <= cfg.pearlPitchMin;

        // Auto aim-up: snap view up before vanilla handles the use this tick
        boolean aimedUp = false;
        if (cfg.pearlAutoAimUp) {
            client.player.setPitch(-Math.abs(cfg.pearlAimPitch));
            aimedUp = true;
        } else if (!lookingUp) {
            // not looking up and auto-aim disabled -> do nothing special
            return;
        }

        int windSlot = InvUtil.findWindCharge(client);
        if (windSlot == -1) {
            // No wind charge: still allow the (possibly aim-adjusted) pearl throw to proceed.
            return;
        }

        // Schedule wind charge throw next tick (pearl throw happens this tick via vanilla use)
        pendingWindSlot = windSlot;
        returnSlot = InvUtil.getSelectedSlot(client);
        windDelayTicks = 1;
    }

    public void tickEnd(MinecraftClient client) {
        // reserved (kept for symmetry / future use)
    }

    private void doWindThrow(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) {
            pendingWindSlot = -1;
            return;
        }
        int wind = pendingWindSlot;
        int back = returnSlot;
        pendingWindSlot = -1;
        returnSlot = -1;

        // Verify wind charge is still there
        if (wind < 0 || wind > 8) return;
        if (!client.player.getInventory().getStack(wind).isOf(Items.WIND_CHARGE)) return;

        InvUtil.selectSlot(client, wind);
        // Throw wind charge
        client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);

        // Return to previous slot (pearl slot) if still valid
        if (back >= 0 && back <= 8) {
            InvUtil.selectSlot(client, back);
        }
    }
}
