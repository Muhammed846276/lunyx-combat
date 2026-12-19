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
        if (INSTANCE.pearlAimPitch < 10) INSTANCE.pearlAimPitch = 10;
        if (INSTANCE.pearlAimPitch > 90) INSTANCE.pearlAimPitch = 90;
        if (INSTANCE.aimAssistRange < 1f) INSTANCE.aimAssistRange = 1f;
        if (INSTANCE.aimAssistRange > 12f) INSTANCE.aimAssistRange = 12f;
        if (INSTANCE.aimAssistStrength < 0.05f) INSTANCE.aimAssistStrength = 0.05f;
        if (INSTANCE.aimAssistStrength > 1f) INSTANCE.aimAssistStrength = 1f;
        if (INSTANCE.elytraMaceRange < 5) INSTANCE.elytraMaceRange = 5;
        if (INSTANCE.elytraMaceRange > 120) INSTANCE.elytraMaceRange = 120;
        if (INSTANCE.elytraMaceFireworkDelayTicks < 2) INSTANCE.elytraMaceFireworkDelayTicks = 2;
        if (INSTANCE.elytraMaceFireworkDelayTicks > 40) INSTANCE.elytraMaceFireworkDelayTicks = 40;
    }

    public static class Data {
        // Auto Pearl
        public boolean autoPearlEnabled = true;
        // Trigger when looking up: pitch <= this value (pitch is negative when looking up)
        public float pearlPitchMin = -60f;
        // Auto aim-up on pearl right click
        public boolean pearlAutoAimUp = true;
        public int pearlAimPitch = 75; // degrees up (applied as -pearlAimPitch)

        // Auto Mace
        public boolean autoMaceEnabled = true;
        public int maceMinFallBlocks = 3; // range in blocks to trigger (distance to target)
        public boolean maceStunSlam = true; // if target is blocking, axe then mace
        public int maceDelayMs = 100; // delay between actions (0-500)

        // Elytra Mace
        public boolean elytraMaceEnabled = false;
        public int elytraMaceRange = 30; // blocks to start chasing
        public int elytraMaceFireworkDelayTicks = 10; // ticks between firework boosts

        // Auto Spear
        public boolean autoSpearEnabled = true;

        // Aim Assist
        public boolean aimAssistEnabled = false;
        public float aimAssistRange = 4.5f; // blocks
        public float aimAssistStrength = 0.35f; // 0.05-1.0 (1.0 = snap)
        public boolean aimAssistPlayersOnly = true;
        public boolean aimAssistRequireClick = false; // when true, only while attack key held
    }
}
