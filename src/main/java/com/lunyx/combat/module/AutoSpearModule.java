package com.lunyx.combat.module;

import com.lunyx.combat.config.ModConfig;
import com.lunyx.combat.util.InvUtil;
import net.minecraft.client.MinecraftClient;

public class AutoSpearModule {
    private int returnSlot = -1;
    private int ticksUntilReturn = 0;
    private boolean pendingReturn = false;

    public void onLeftClick(MinecraftClient client) {
        if (client == null || client.player == null) return;
        if (!ModConfig.get().autoSpearEnabled) return;
        if (client.currentScreen != null) return;

        // Don't interfere if auto-mace is about to handle a fall attack
        if (ModConfig.get().autoMaceEnabled && client.player.fallDistance >= ModConfig.get().maceMinFallBlocks) {
            // let mace handle it
            return;
        }

        int spearSlot = InvUtil.findSpear(client);
        if (spearSlot == -1) return;

        int current = client.player.getInventory().selectedSlot;
        if (current == spearSlot) return; // already holding spear

        returnSlot = current;
        InvUtil.selectSlot(client, spearSlot);
        // return next tick so the attack this click registers with the spear
        pendingReturn = true;
        ticksUntilReturn = 1;
    }

    public void tick(MinecraftClient client) {
        if (!pendingReturn) return;
        if (client == null || client.player == null) {
            pendingReturn = false;
            return;
        }
        ticksUntilReturn--;
        if (ticksUntilReturn <= 0) {
            if (returnSlot >= 0 && returnSlot <= 8) {
                InvUtil.selectSlot(client, returnSlot);
            }
            returnSlot = -1;
            pendingReturn = false;
        }
    }
}
