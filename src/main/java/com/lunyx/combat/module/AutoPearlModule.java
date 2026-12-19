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
    private long windAtMs = 0;

    public void tick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;
        ModConfig.Data cfg = ModConfig.get();

        // Handle pending wind-charge throw after pearl
        if (pendingWindSlot != -1) {
            long now = System.currentTimeMillis();
            if (now >= windAtMs) {
                doWindThrow(client);
            }
            return;
        }

        if (!cfg.autoPearlEnabled) {
            wasUsePressed = client.options.useKey.isPressed();
            return;
        }

        boolean usePressed = client.options.useKey.isPressed();
        boolean justPressed = usePressed && !wasUsePressed;
        wasUsePressed = usePressed;

        if (!justPressed) return;
        if (client.currentScreen != null) return;

        // Condition: looking up enough and holding ender pearl
        float pitch = client.player.getPitch();
        if (pitch > cfg.pearlPitchMin) return; // not looking up enough (up is negative)
        if (!client.player.getMainHandStack().isOf(Items.ENDER_PEARL)) return;

        int windSlot = InvUtil.findWindCharge(client);
        if (windSlot == -1) return; // no wind charge, let vanilla pearl throw happen

        // Schedule wind charge throw right after this tick (pearl throw happens this tick via vanilla use)
        pendingWindSlot = windSlot;
        returnSlot = client.player.getInventory().selectedSlot;
        // small delay so the pearl use packet goes first; keeps order stable
        windAtMs = System.currentTimeMillis() + 50;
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
