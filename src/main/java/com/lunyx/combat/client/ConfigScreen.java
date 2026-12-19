package com.lunyx.combat.client;

import com.lunyx.combat.config.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public class ConfigScreen extends Screen {
    private final Screen parent;
    private int tab = 0; // 0=Pearl, 1=Mace, 2=Spear, 3=Aim, 4=Elytra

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
        int w = 240;
        int h = 20;
        int gap = 24;

        // Tabs
        String[] names = {"Pearl", "Mace", "Spear", "Aim", "Elytra"};
        int tabW = 50;
        int tabY = 30;
        int total = names.length * tabW + (names.length - 1) * 2;
        int startX = cx - total / 2;
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            addDrawableChild(ButtonWidget.builder(tabLabel(names[i], idx), b -> switchTab(idx))
                    .dimensions(startX + i * (tabW + 2), tabY, tabW, h).build());
        }

        int y = tabY + 34;

        if (tab == 0) {
            addDrawableChild(ButtonWidget.builder(toggleLabel("Auto Pearl", cfg.autoPearlEnabled), b -> {
                cfg.autoPearlEnabled = !cfg.autoPearlEnabled;
                b.setMessage(toggleLabel("Auto Pearl", cfg.autoPearlEnabled));
                ModConfig.save();
            }).dimensions(cx - w / 2, y, w, h).build());
            y += gap;

            addDrawableChild(ButtonWidget.builder(toggleLabel("Oto yukarı bak (sağ tık)", cfg.pearlAutoAimUp), b -> {
                cfg.pearlAutoAimUp = !cfg.pearlAutoAimUp;
                b.setMessage(toggleLabel("Oto yukarı bak (sağ tık)", cfg.pearlAutoAimUp));
                ModConfig.save();
            }).dimensions(cx - w / 2, y, w, h).build());
            y += gap;

            addDrawableChild(new FloatSlider(cx - w / 2, y, w, h,
                    Text.literal("Atış açısı (yukarı): " + cfg.pearlAimPitch + "°"),
                    (cfg.pearlAimPitch - 10f) / 80f) {
                @Override
                protected void updateMessage() {
                    int angle = (int) (10 + this.value * 80);
                    setMessage(Text.literal("Atış açısı (yukarı): " + angle + "°"));
                }
                @Override
                protected void applyValue() {
                    int angle = (int) (10 + this.value * 80);
                    cfg.pearlAimPitch = angle;
                    ModConfig.save();
                }
            });
            y += gap;

            addDrawableChild(new FloatSlider(cx - w / 2, y, w, h,
                    Text.literal("Tetik bakış eşiği: " + (int) (-cfg.pearlPitchMin) + "°"),
                    (-cfg.pearlPitchMin - 10f) / 80f) {
                @Override
                protected void updateMessage() {
                    int angle = (int) (10 + this.value * 80);
                    setMessage(Text.literal("Tetik bakış eşiği: " + angle + "°"));
                }
                @Override
                protected void applyValue() {
                    int angle = (int) (10 + this.value * 80);
                    cfg.pearlPitchMin = -angle;
                    ModConfig.save();
                }
            });
            y += gap + 4;
            addDrawableChild(ButtonWidget.builder(Text.literal("Pearl -> oto wind charge -> eski slot"), b -> {})
                    .dimensions(cx - w / 2, y, w, h).build()).active = false;

        } else if (tab == 1) {
            addDrawableChild(ButtonWidget.builder(toggleLabel("Auto Mace", cfg.autoMaceEnabled), b -> {
                cfg.autoMaceEnabled = !cfg.autoMaceEnabled;
                b.setMessage(toggleLabel("Auto Mace", cfg.autoMaceEnabled));
                ModConfig.save();
            }).dimensions(cx - w / 2, y, w, h).build());
            y += gap;

            addDrawableChild(new FloatSlider(cx - w / 2, y, w, h,
                    Text.literal("Menzil (blok): " + cfg.maceMinFallBlocks),
                    cfg.maceMinFallBlocks / 20f) {
                @Override
                protected void updateMessage() {
                    int v = Math.round((float) (this.value * 20));
                    setMessage(Text.literal("Menzil (blok): " + v));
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

        } else if (tab == 2) {
            addDrawableChild(ButtonWidget.builder(toggleLabel("Auto Spear (LMB)", cfg.autoSpearEnabled), b -> {
                cfg.autoSpearEnabled = !cfg.autoSpearEnabled;
                b.setMessage(toggleLabel("Auto Spear (LMB)", cfg.autoSpearEnabled));
                ModConfig.save();
            }).dimensions(cx - w / 2, y, w, h).build());
            y += gap;

            addDrawableChild(ButtonWidget.builder(Text.literal("Sol tık: spear'a geç -> vur -> geri dön"), b -> {})
                    .dimensions(cx - w / 2, y, w, h).build()).active = false;

        } else if (tab == 3) {
            addDrawableChild(ButtonWidget.builder(toggleLabel("Aim Assist", cfg.aimAssistEnabled), b -> {
                cfg.aimAssistEnabled = !cfg.aimAssistEnabled;
                b.setMessage(toggleLabel("Aim Assist", cfg.aimAssistEnabled));
                ModConfig.save();
            }).dimensions(cx - w / 2, y, w, h).build());
            y += gap;

            addDrawableChild(new FloatSlider(cx - w / 2, y, w, h,
                    Text.literal("Menzil: " + String.format("%.1f", cfg.aimAssistRange) + " blok"),
                    (cfg.aimAssistRange - 1f) / 11f) {
                @Override
                protected void updateMessage() {
                    float v = 1f + (float) this.value * 11f;
                    setMessage(Text.literal("Menzil: " + String.format("%.1f", v) + " blok"));
                }
                @Override
                protected void applyValue() {
                    cfg.aimAssistRange = 1f + (float) this.value * 11f;
                    ModConfig.save();
                }
            });
            y += gap;

            addDrawableChild(new FloatSlider(cx - w / 2, y, w, h,
                    Text.literal("Güç: " + Math.round(cfg.aimAssistStrength * 100) + "%"),
                    (cfg.aimAssistStrength - 0.05f) / 0.95f) {
                @Override
                protected void updateMessage() {
                    int v = Math.round((0.05f + (float) this.value * 0.95f) * 100);
                    setMessage(Text.literal("Güç: " + v + "%"));
                }
                @Override
                protected void applyValue() {
                    cfg.aimAssistStrength = 0.05f + (float) this.value * 0.95f;
                    ModConfig.save();
                }
            });
            y += gap;

            addDrawableChild(ButtonWidget.builder(toggleLabel("Sadece oyuncular", cfg.aimAssistPlayersOnly), b -> {
                cfg.aimAssistPlayersOnly = !cfg.aimAssistPlayersOnly;
                b.setMessage(toggleLabel("Sadece oyuncular", cfg.aimAssistPlayersOnly));
                ModConfig.save();
            }).dimensions(cx - w / 2, y, w, h).build());
            y += gap;

            addDrawableChild(ButtonWidget.builder(toggleLabel("Sadece saldırırken", cfg.aimAssistRequireClick), b -> {
                cfg.aimAssistRequireClick = !cfg.aimAssistRequireClick;
                b.setMessage(toggleLabel("Sadece saldırırken", cfg.aimAssistRequireClick));
                ModConfig.save();
            }).dimensions(cx - w / 2, y, w, h).build());
        } else if (tab == 4) {
            addDrawableChild(ButtonWidget.builder(toggleLabel("Elytra Mace", cfg.elytraMaceEnabled), b -> {
                cfg.elytraMaceEnabled = !cfg.elytraMaceEnabled;
                b.setMessage(toggleLabel("Elytra Mace", cfg.elytraMaceEnabled));
                ModConfig.save();
            }).dimensions(cx - w / 2, y, w, h).build());
            y += gap;

            addDrawableChild(new FloatSlider(cx - w / 2, y, w, h,
                    Text.literal("Hedef menzil: " + cfg.elytraMaceRange + " blok"),
                    (cfg.elytraMaceRange - 5f) / 115f) {
                @Override
                protected void updateMessage() {
                    int v = Math.round(5f + (float) this.value * 115f);
                    setMessage(Text.literal("Hedef menzil: " + v + " blok"));
                }
                @Override
                protected void applyValue() {
                    cfg.elytraMaceRange = Math.round(5f + (float) this.value * 115f);
                    ModConfig.save();
                }
            });
            y += gap;

            addDrawableChild(new FloatSlider(cx - w / 2, y, w, h,
                    Text.literal("Fişek aralığı: " + cfg.elytraMaceFireworkDelayTicks + " tick"),
                    (cfg.elytraMaceFireworkDelayTicks - 2f) / 38f) {
                @Override
                protected void updateMessage() {
                    int v = Math.round(2f + (float) this.value * 38f);
                    setMessage(Text.literal("Fişek aralığı: " + v + " tick"));
                }
                @Override
                protected void applyValue() {
                    cfg.elytraMaceFireworkDelayTicks = Math.round(2f + (float) this.value * 38f);
                    ModConfig.save();
                }
            });
            y += gap + 4;
            addDrawableChild(ButtonWidget.builder(Text.literal("Elytra ile hedefe gidip üstten mace vurur"), b -> {})
                    .dimensions(cx - w / 2, y, w, h).build()).active = false;
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Kapat"), b -> close())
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
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 10, 0xCFA8FF);
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("§7RSHIFT menü | v1.0.9"), this.width / 2, 20, 0x888888);
    }

    private abstract static class FloatSlider extends SliderWidget {
        protected FloatSlider(int x, int y, int width, int height, Text text, double value) {
            super(x, y, width, height, text, value);
        }
    }
}
