package com.lunyx.combat.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("lunyx-combat.json");

    private static Data INSTANCE = new Data();

    public static Data get() {
        return INSTANCE;
    }

    public static void load() {
        if (Files.exists(PATH)) {
            try (Reader r = Files.newBufferedReader(PATH)) {
                Data d = GSON.fromJson(r, Data.class);
                if (d != null) {
                    INSTANCE = d;
                    clamp();
                }
            } catch (Exception e) {
                System.err.println("[LunyxCombat] Failed to load config: " + e.getMessage());
            }
        } else {
            save();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer w = Files.newBufferedWriter(PATH)) {
                GSON.toJson(INSTANCE, w);
            }
        } catch (IOException e) {
            System.err.println("[LunyxCombat] Failed to save config: " + e.getMessage());
        }
    }

    public static void clamp() {
        if (INSTANCE.maceMinFallBlocks < 0) INSTANCE.maceMinFallBlocks = 0;
        if (INSTANCE.maceMinFallBlocks > 20) INSTANCE.maceMinFallBlocks = 20;
        if (INSTANCE.maceDelayMs < 0) INSTANCE.maceDelayMs = 0;
        if (INSTANCE.maceDelayMs > 500) INSTANCE.maceDelayMs = 500;
        if (INSTANCE.pearlPitchMin < -90) INSTANCE.pearlPitchMin = -90;
        if (INSTANCE.pearlPitchMin > 0) INSTANCE.pearlPitchMin = 0;
    }

    public static class Data {
        // Auto Pearl
        public boolean autoPearlEnabled = true;
        // Trigger when looking up: pitch <= this value (pitch is negative when looking up)
        public float pearlPitchMin = -60f;

        // Auto Mace
        public boolean autoMaceEnabled = true;
        public int maceMinFallBlocks = 3; // minimum fall distance before switching to mace
        public boolean maceStunSlam = true; // if target is blocking, axe then mace
        public int maceDelayMs = 100; // delay between actions (0-500)

        // Auto Spear
        public boolean autoSpearEnabled = true;
    }
}
