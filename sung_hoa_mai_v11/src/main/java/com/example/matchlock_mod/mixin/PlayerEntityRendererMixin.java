package com.example.matchlock_mod.mixin;

import com.example.matchlock_mod.MatchlockMod;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntityRenderer.class)
public class PlayerEntityRendererMixin {
    @Inject(method = "getArmPose", at = @At("HEAD"), cancellable = true)
    private static void matchlockMod$twoHandedMusketPose(
        AbstractClientPlayerEntity player,
        Hand hand,
        CallbackInfoReturnable<BipedEntityModel.ArmPose> cir
    ) {
        ItemStack stack = player.getStackInHand(hand);
        if (stack.isOf(MatchlockMod.MATCHLOCK_MUSKET)) {
            if (MatchlockMod.MatchlockMusketItem.isReloading(stack)) {
                cir.setReturnValue(BipedEntityModel.ArmPose.CROSSBOW_CHARGE);
            } else {
                cir.setReturnValue(BipedEntityModel.ArmPose.CROSSBOW_HOLD);
            }
            return;
        }
        Hand otherHand = (hand == Hand.MAIN_HAND) ? Hand.OFF_HAND : Hand.MAIN_HAND;
        if (player.getStackInHand(otherHand).isOf(MatchlockMod.MATCHLOCK_MUSKET)) {
            cir.setReturnValue(BipedEntityModel.ArmPose.EMPTY);
        }
    }
}
