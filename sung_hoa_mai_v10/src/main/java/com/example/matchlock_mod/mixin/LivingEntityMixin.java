package com.example.matchlock_mod.mixin;

import com.example.matchlock_mod.MatchlockMod;
import com.example.matchlock_mod.config.MatchlockModConfig;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "tryUseTotem", at = @At("HEAD"), cancellable = true)
    private void matchlockMod$blockTotemWhileHoldingMusket(
        DamageSource source,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if ((Object) this instanceof PlayerEntity player
            && MatchlockModConfig.get().disableOffhandTotem
            && MatchlockMod.isHoldingMusket(player)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "setCurrentHand", at = @At("HEAD"), cancellable = true)
    private void matchlockMod$blockOffhandUseWhileHoldingMusket(Hand hand, CallbackInfo ci) {
        if ((Object) this instanceof PlayerEntity player
            && MatchlockModConfig.get().disableOffhandUse
            && hand == Hand.OFF_HAND
            && player.getMainHandStack().isOf(MatchlockMod.MATCHLOCK_MUSKET)) {
            ci.cancel();
        }
    }
}
