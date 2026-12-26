package com.example.matchlock_mod.mixin;

import com.example.matchlock_mod.MatchlockMod;
import com.example.matchlock_mod.MatchlockModClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    @Shadow
    @Nullable
    public ClientPlayerEntity player;

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void matchlockMod$leftClickShootOnly(CallbackInfoReturnable<Boolean> cir) {
        if (this.player != null && MatchlockMod.isHoldingMusket(this.player)) {
            MatchlockModClient.handleLeftClickShoot(this.player);
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void matchlockMod$disableBlockBreaking(boolean breaking, CallbackInfo ci) {
        if (this.player != null && MatchlockMod.isHoldingMusket(this.player)) {
            ci.cancel();
        }
    }

    @Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
    private void matchlockMod$disableRightClickBlockPlace(CallbackInfo ci) {
        if (this.player != null && MatchlockMod.isHoldingMusket(this.player)) {
            ci.cancel();
        }
    }
}
