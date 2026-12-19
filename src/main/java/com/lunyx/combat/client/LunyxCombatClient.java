package com.lunyx.combat.client;

import com.lunyx.combat.config.ModConfig;
import com.lunyx.combat.module.AimAssistModule;
import com.lunyx.combat.module.AutoMaceModule;
import com.lunyx.combat.module.AutoPearlModule;
import com.lunyx.combat.module.AutoSpearModule;
import com.lunyx.combat.module.ElytraMaceModule;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LunyxCombatClient implements ClientModInitializer {
    public static final String MOD_ID = "lunyx-combat";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final AutoPearlModule AUTO_PEARL = new AutoPearlModule();
    public static final AutoMaceModule AUTO_MACE = new AutoMaceModule();
    public static final AutoSpearModule AUTO_SPEAR = new AutoSpearModule();
    public static final AimAssistModule AIM_ASSIST = new AimAssistModule();
    public static final ElytraMaceModule ELYTRA_MACE = new ElytraMaceModule();

    private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));

    private static KeyBinding openConfigKey;
    private static KeyBinding togglePearlKey;
    private static KeyBinding toggleMaceKey;
    private static KeyBinding toggleSpearKey;
    private static KeyBinding toggleAimKey;

    @Override
    public void onInitializeClient() {
        ModConfig.load();

        openConfigKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lunyx-combat.open_config",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                CATEGORY
        ));
        togglePearlKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lunyx-combat.toggle_pearl",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                CATEGORY
        ));
        toggleMaceKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lunyx-combat.toggle_mace",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                CATEGORY
        ));
        toggleSpearKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lunyx-combat.toggle_spear",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                CATEGORY
        ));
        toggleAimKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lunyx-combat.toggle_aim",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                CATEGORY
        ));

        // START: handle input before vanilla use/attack resolves this tick (important for auto-aim pearl)
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            AUTO_PEARL.tickStart(client);
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openConfigKey.wasPressed()) {
                if (client.player != null) {
                    client.setScreen(new ConfigScreen(client.currentScreen));
                }
            }
            while (togglePearlKey.wasPressed()) {
                ModConfig.get().autoPearlEnabled = !ModConfig.get().autoPearlEnabled;
                ModConfig.save();
                notify(client, "AutoPearl", ModConfig.get().autoPearlEnabled);
            }
            while (toggleMaceKey.wasPressed()) {
                ModConfig.get().autoMaceEnabled = !ModConfig.get().autoMaceEnabled;
                ModConfig.save();
                notify(client, "AutoMace", ModConfig.get().autoMaceEnabled);
            }
            while (toggleSpearKey.wasPressed()) {
                ModConfig.get().autoSpearEnabled = !ModConfig.get().autoSpearEnabled;
                ModConfig.save();
                notify(client, "AutoSpear", ModConfig.get().autoSpearEnabled);
            }
            while (toggleAimKey.wasPressed()) {
                ModConfig.get().aimAssistEnabled = !ModConfig.get().aimAssistEnabled;
                ModConfig.save();
                notify(client, "AimAssist", ModConfig.get().aimAssistEnabled);
            }

            AUTO_PEARL.tickEnd(client);
            AUTO_MACE.tick(client);
            AUTO_SPEAR.tick(client);
            AIM_ASSIST.tick(client);
            ELYTRA_MACE.tick(client);
        });

        LOGGER.info("Lunyx Combat loaded.");
    }

    private static void notify(net.minecraft.client.MinecraftClient client, String name, boolean on) {
        if (client.player != null) {
            client.player.sendMessage(net.minecraft.text.Text.literal("[Lunyx] " + name + ": " + (on ? "ON" : "OFF")), true);
        }
    }
}
