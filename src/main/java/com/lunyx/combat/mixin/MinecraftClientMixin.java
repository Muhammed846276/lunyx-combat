package com.lunyx.combat.mixin;

import com.lunyx.combat.client.LunyxCombatClient;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {

    // Yarn 1.21.x: doAttack() returns boolean. Name is stable across recent versions.
    @Inject(method = "doAttack", at = @At("HEAD"))
    private void lunyx$beforeAttack(CallbackInfoReturnable<Boolean> cir) {
        LunyxCombatClient.AUTO_MACE.onAttackStart((MinecraftClient) (Object) this);
    }

    @Inject(method = "doAttack", at = @At("RETURN"))
    private void lunyx$afterAttack(CallbackInfoReturnable<Boolean> cir) {
        LunyxCombatClient.AUTO_MACE.onAttackEnd((MinecraftClient) (Object) this);
    }
}
