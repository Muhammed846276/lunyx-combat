package com.lunyx.combat.client;

import com.lunyx.combat.config.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public class ConfigScreen extends Screen {
    private final Screen parent;
    private int tab = 0; // 0=Pearl, 1=Mace, 2=Spear

    public ConfigScreen(Screen parent) {
        super(Text.literal("Lunyx Combat"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        buildTab();
    }

    private void buildTab() {
        this.clearChildren();
        ModConfig.Data cfg = ModConfig.get();
        int cx = this.width / 2;
        int w = 220;
        int h = 20;
        int gap = 24;

        // Tabs
        int tabW = 72;
        int tabY = 30;
        int total = tabW * 3 + 4;
        int startX = cx - total / 2;
        addDrawableChild(ButtonWidget.builder(tabLabel("Pearl", 0), b -> switchTab(0))
                .dimensions(startX, tabY, tabW, h).build());
        addDrawableChild(ButtonWidget.builder(tabLabel("Mace", 1), b -> switchTab(1))
                .dimensions(startX + tabW + 2, tabY, tabW, h).build());
        addDrawableChild(ButtonWidget.builder(tabLabel("Spear", 2), b -> switchTab(2))
                .dimensions(startX + (tabW + 2) * 2, tabY, tabW, h).build());

        int y = tabY + 34;

        if (tab == 0) {
            addDrawableChild(ButtonWidget.builder(toggleLabel("Auto Pearl", cfg.autoPearlEnabled), b -> {
                cfg.autoPearlEnabled = !cfg.autoPearlEnabled;
                b.setMessage(toggleLabel("Auto Pearl", cfg.autoPearlEnabled));
                ModConfig.save();
            }).dimensions(cx - w / 2, y, w, h).build());
            y += gap;

            addDrawableChild(new FloatSlider(cx - w / 2, y, w, h,
                    Text.literal("Yukarı bakış açısı: " + (int) (-cfg.pearlPitchMin) + "°"),
                    (-cfg.pearlPitchMin - 10f) / 80f) {
                @Override
                protected void updateMessage() {
                    int angle = (int) (10 + this.value * 80);
                    setMessage(Text.literal("Yukarı bakış açısı: " + angle + "°"));
                }
                @Override
                protected void applyValue() {
                    int angle = (int) (10 + this.value * 80);
                    cfg.pearlPitchMin = -angle;
                    ModConfig.save();
                }
            });
            y += gap;

            y += 6;
            addDrawableChild(ButtonWidget.builder(Text.literal("Bilgi: pearl atınca wind charge oto"), b -> {})
                    .dimensions(cx - w / 2, y, w, h).build()).active = false;

        } else if (tab == 1) {
            addDrawableChild(ButtonWidget.builder(toggleLabel("Auto Mace", cfg.autoMaceEnabled), b -> {
                cfg.autoMaceEnabled = !cfg.autoMaceEnabled;
                b.setMessage(toggleLabel("Auto Mace", cfg.autoMaceEnabled));
                ModConfig.save();
            }).dimensions(cx - w / 2, y, w, h).build());
            y += gap;

            addDrawableChild(new FloatSlider(cx - w / 2, y, w, h,
                    Text.literal("Min düşüş (blok): " + cfg.maceMinFallBlocks),
                    cfg.maceMinFallBlocks / 20f) {
                @Override
                protected void updateMessage() {
                    int v = Math.round((float) (this.value * 20));
                    setMessage(Text.literal("Min düşüş (blok): " + v));
                }
                @Override
                protected void applyValue() {
                    cfg.maceMinFallBlocks = Math.round((float) (this.value * 20));
                    ModConfig.save();
                }
            });
            y += gap;

            addDrawableChild(ButtonWidget.builder(toggleLabel("Stun Slam (balta + mace)", cfg.maceStunSlam), b -> {
                cfg.maceStunSlam = !cfg.maceStunSlam;
                b.setMessage(toggleLabel("Stun Slam (balta + mace)", cfg.maceStunSlam));
                ModConfig.save();
            }).dimensions(cx - w / 2, y, w, h).build());
            y += gap;

            addDrawableChild(new FloatSlider(cx - w / 2, y, w, h,
                    Text.literal("Delay: " + cfg.maceDelayMs + " ms"),
                    cfg.maceDelayMs / 500f) {
                @Override
                protected void updateMessage() {
                    int v = Math.round((float) (this.value * 500));
                    setMessage(Text.literal("Delay: " + v + " ms"));
                }
                @Override
                protected void applyValue() {
                    cfg.maceDelayMs = Math.round((float) (this.value * 500));
                    ModConfig.save();
                }
            });

        } else {
            addDrawableChild(ButtonWidget.builder(toggleLabel("Auto Spear (LMB)", cfg.autoSpearEnabled), b -> {
                cfg.autoSpearEnabled = !cfg.autoSpearEnabled;
                b.setMessage(toggleLabel("Auto Spear (LMB)", cfg.autoSpearEnabled));
                ModConfig.save();
            }).dimensions(cx - w / 2, y, w, h).build());
            y += gap;

            addDrawableChild(ButtonWidget.builder(Text.literal("Sol tık: spear'a geç -> geri dön"), b -> {})
                    .dimensions(cx - w / 2, y, w, h).build()).active = false;
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                .dimensions(cx - 100, this.height - 28, 200, h).build());
    }

    private void switchTab(int t) {
        this.tab = t;
        buildTab();
    }

    private Text tabLabel(String name, int idx) {
        return Text.literal((idx == tab ? "> " : "") + name);
    }

    private static Text toggleLabel(String name, boolean on) {
        return Text.literal(name + ": " + (on ? "ON" : "OFF"));
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(parent);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 10, 0xFFFFFF);
    }

    private abstract static class FloatSlider extends SliderWidget {
        protected FloatSlider(int x, int y, int width, int height, Text text, double value) {
            super(x, y, width, height, text, value);
        }
    }
}
