package com.example.matchlock_mod.mixin;

import com.example.matchlock_mod.MatchlockMod;
import com.example.matchlock_mod.MatchlockModClient;
import com.example.matchlock_mod.client.MusketArmAnimator;
import com.example.matchlock_mod.config.MatchlockModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    // Tâm bone root [0, 8.6, 5.5] quy đổi sang không gian applyEquipOffset (display scale=0.75, translate=[-1.5, 2.25, -3.5])
    private static final float ROOT_PIVOT_X = -0.09375f;
    private static final float ROOT_PIVOT_Y =  0.16875f;
    private static final float ROOT_PIVOT_Z =  0.0390625f;
    private static final float GEO_PX_TO_HELD = 0.75f / 16.0f;

    // Độ lệch tương đối của iron_sight [0, 11.0, 3.05] so với ROOT_PIVOT ở tư thế ngắm (tự bù khi đổi gunScale)
    private static final float IRON_AIM_REL_Y = 0.174613f;
    private static final float IRON_AIM_REL_Z = -0.003477f;

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void matchlockMod$hideSeparateOffhand(
        AbstractClientPlayerEntity player,
        float tickDelta,
        float pitch,
        Hand hand,
        float swingProgress,
        ItemStack item,
        float equipProgress,
        MatrixStack matrices,
        VertexConsumerProvider vertexConsumers,
        int light,
        CallbackInfo ci
    ) {
        if (hand == Hand.OFF_HAND && player.getMainHandStack().isOf(MatchlockMod.MATCHLOCK_MUSKET)) {
            ci.cancel();
        }
    }

    @Inject(
        method = "renderFirstPersonItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            shift = At.Shift.BEFORE
        )
    )
    private void matchlockMod$alignAndScaleMusket(
        AbstractClientPlayerEntity player,
        float tickDelta,
        float pitch,
        Hand hand,
        float swingProgress,
        ItemStack item,
        float equipProgress,
        MatrixStack matrices,
        VertexConsumerProvider vertexConsumers,
        int light,
        CallbackInfo ci
    ) {
        if (!item.isOf(MatchlockMod.MATCHLOCK_MUSKET) || hand != Hand.MAIN_HAND) {
            return;
        }
        MatchlockModConfig cfg = MatchlockModConfig.get();
        int side = (player.getMainArm() == Arm.RIGHT) ? 1 : -1;
        float adsT = MatchlockModClient.getSmoothAimProgress(tickDelta);
        float inspectT = MusketArmAnimator.getInspectCenterFactor();

        if (adsT > 0.001f || inspectT > 0.001f) {
            float scaleDelta = cfg.gunScale - 1.0f;
            float effAdsY = cfg.adsOffsetY - scaleDelta * IRON_AIM_REL_Y + equipProgress * 0.6f;
            float effAdsZ = cfg.adsOffsetZ - scaleDelta * IRON_AIM_REL_Z;

            float denom = Math.max(1.0f, adsT + inspectT);
            float ox = (cfg.adsOffsetX * adsT + cfg.inspectOffsetX * inspectT) / denom;
            float oy = (effAdsY * adsT + (cfg.inspectOffsetY + equipProgress * 0.6f) * inspectT) / denom;
            float oz = (effAdsZ * adsT + cfg.inspectOffsetZ * inspectT) / denom;

            // Áp dụng chung cho cả súng lẫn 2 tay trước khi tách stack phóng to súng
            matrices.translate(side * ox, oy, oz);
        }

        // Push riêng cho gunScale để chỉ phóng to súng quanh ROOT_PIVOT, không phóng to 2 tay
        matrices.push();
        float gs = cfg.gunScale;
        if (Math.abs(gs - 1.0f) > 0.001f) {
            matrices.translate(side * ROOT_PIVOT_X, ROOT_PIVOT_Y, ROOT_PIVOT_Z);
            matrices.scale(gs, gs, gs);
            matrices.translate(-side * ROOT_PIVOT_X, -ROOT_PIVOT_Y, -ROOT_PIVOT_Z);
        }
    }

    @Inject(
        method = "renderFirstPersonItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            shift = At.Shift.AFTER
        )
    )
    private void matchlockMod$renderTwoFirstPersonArms(
        AbstractClientPlayerEntity player,
        float tickDelta,
        float pitch,
        Hand hand,
        float swingProgress,
        ItemStack item,
        float equipProgress,
        MatrixStack matrices,
        VertexConsumerProvider vertexConsumers,
        int light,
        CallbackInfo ci
    ) {
        if (!item.isOf(MatchlockMod.MATCHLOCK_MUSKET) || hand != Hand.MAIN_HAND) {
            return;
        }
        // Đóng stack gunScale trước khi vẽ hai tay
        matrices.pop();

        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntityRenderer playerRenderer =
            (PlayerEntityRenderer) client.getEntityRenderDispatcher().getRenderer(player);
        Arm arm = player.getMainArm();
        int side = (arm == Arm.RIGHT) ? 1 : -1;

        MatchlockModConfig cfg = MatchlockModConfig.get();
        float follow = cfg.armFollowStrength;
        float aimT = MatchlockModClient.getSmoothAimProgress(tickDelta);
        float inspectT = MusketArmAnimator.getInspectCenterFactor();
        float posFollow = follow * (1.0f - 0.55f * inspectT);
        float rotFollow = follow * (1.0f - 0.85f * inspectT);
        float armW = cfg.armWidthScale;
        float armL = cfg.armLengthScale;
        MusketArmAnimator.ArmPose pose = MusketArmAnimator.sample(aimT);

        // Áp dụng transform bone root (giảm biên độ khi inspect để tay không vung chắn giữa màn hình)
        matrices.push();
        matrices.translate(side * ROOT_PIVOT_X, ROOT_PIVOT_Y, ROOT_PIVOT_Z);
        matrices.translate(
            side * (-pose.rootPosX) * GEO_PX_TO_HELD * posFollow,
            pose.rootPosY * GEO_PX_TO_HELD * posFollow,
            pose.rootPosZ * GEO_PX_TO_HELD * posFollow
        );
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * pose.rootRotZ * rotFollow));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -pose.rootRotY * rotFollow));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-pose.rootRotX * rotFollow));
        matrices.translate(-side * ROOT_PIVOT_X, -ROOT_PIVOT_Y, -ROOT_PIVOT_Z);

        // Tay trước đỡ ốp lót — co giãn quanh tâm bàn tay (+1/16, +10/16, 0)
        matrices.push();
        matrices.translate(
            side * (cfg.leftArmX + pose.leftAddX * follow),
            cfg.leftArmY + pose.leftAddY * follow,
            cfg.leftArmZ + pose.leftAddZ * follow
        );
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (cfg.leftArmRotY + pose.leftAddRotY * follow)));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(cfg.leftArmRotX + pose.leftAddRotX * follow));
        matrices.translate(side * 0.0625f, 0.625f, 0.0f);
        matrices.scale(armW, armL, armW);
        matrices.translate(side * -0.0625f, -0.625f, 0.0f);
        matrices.translate(side * -0.3125f, -0.125f, 0.0f);
        if (side > 0) {
            playerRenderer.renderLeftArm(matrices, vertexConsumers, light, player);
        } else {
            playerRenderer.renderRightArm(matrices, vertexConsumers, light, player);
        }
        matrices.pop();

        // Tay sau nắm cổ báng — co giãn quanh tâm bàn tay (-1/16, +10/16, 0)
        matrices.push();
        matrices.translate(
            side * (cfg.rightArmX + pose.rightAddX * follow),
            cfg.rightArmY + pose.rightAddY * follow,
            cfg.rightArmZ + pose.rightAddZ * follow
        );
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (cfg.rightArmRotY + pose.rightAddRotY * follow)));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(cfg.rightArmRotX + pose.rightAddRotX * follow));
        matrices.translate(side * -0.0625f, 0.625f, 0.0f);
        matrices.scale(armW, armL, armW);
        matrices.translate(side * 0.0625f, -0.625f, 0.0f);
        matrices.translate(side * 0.3125f, -0.125f, 0.0f);
        if (side > 0) {
            playerRenderer.renderRightArm(matrices, vertexConsumers, light, player);
        } else {
            playerRenderer.renderLeftArm(matrices, vertexConsumers, light, player);
        }
        matrices.pop();

        matrices.pop();
    }
}
