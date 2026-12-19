package com.lunyx.combat.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.function.Predicate;

public final class InvUtil {
    private InvUtil() {}

    public static int findHotbarSlot(MinecraftClient client, Predicate<ItemStack> pred) {
        if (client.player == null) return -1;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (!stack.isEmpty() && pred.test(stack)) return i;
        }
        return -1;
    }

    public static int findPearl(MinecraftClient client) {
        return findHotbarSlot(client, s -> s.isOf(Items.ENDER_PEARL));
    }

    public static int findWindCharge(MinecraftClient client) {
        return findHotbarSlot(client, s -> s.isOf(Items.WIND_CHARGE));
    }

    public static int findMace(MinecraftClient client) {
        return findHotbarSlot(client, s -> s.isOf(Items.MACE));
    }

    public static int findAxe(MinecraftClient client) {
        return findHotbarSlot(client, s -> isAxe(s.getItem()));
    }

    public static int findSpear(MinecraftClient client) {
        // Name fallback; avoids hard dependency on a specific tag/translation mapping.
        return findHotbarSlot(client, s -> {
            String id = s.getItem().toString().toLowerCase();
            String name = s.getName().getString().toLowerCase();
            return id.contains("spear") || name.contains("spear");
        });
    }

    private static boolean isAxe(Item item) {
        return item == Items.WOODEN_AXE || item == Items.STONE_AXE || item == Items.COPPER_AXE
                || item == Items.IRON_AXE || item == Items.GOLDEN_AXE || item == Items.DIAMOND_AXE
                || item == Items.NETHERITE_AXE;
    }

    public static void selectSlot(MinecraftClient client, int slot) {
        if (client.player == null) return;
        if (slot < 0 || slot > 8) return;
        client.player.getInventory().setSelectedSlot(slot);
    }

    public static int getSelectedSlot(MinecraftClient client) {
        if (client.player == null) return 0;
        return client.player.getInventory().getSelectedSlot();
    }
}
