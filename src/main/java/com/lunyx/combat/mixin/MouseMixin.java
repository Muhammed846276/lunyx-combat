package com.lunyx.combat.mixin;

import com.lunyx.combat.client.LunyxCombatClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
    @Shadow @Final private MinecraftClient client;

    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void lunyx$onMouseButton(long window, int button, int action, int mods, CallbackInfo ci) {
        // button 0 = left, action 1 = press
        if (button == 0 && action == 1) {
            if (client.currentScreen == null) {
                LunyxCombatClient.AUTO_SPEAR.onLeftClick(client);
            }
        }
    }
}
