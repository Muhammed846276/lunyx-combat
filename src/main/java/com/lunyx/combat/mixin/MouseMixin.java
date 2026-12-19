package com.lunyx.combat.mixin;

import com.lunyx.combat.client.LunyxCombatClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
    @Shadow @Final private MinecraftClient client;

    // 1.21.11: onMouseButton(long window, MouseInput input, int action)
    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void lunyx$onMouseButton(long window, MouseInput input, int action, CallbackInfo ci) {
        // action 1 = press, button 0 = left
        if (action == 1 && input.button() == 0) {
            if (client.currentScreen == null) {
                LunyxCombatClient.AUTO_SPEAR.onLeftClick(client);
            }
        }
    }
}
