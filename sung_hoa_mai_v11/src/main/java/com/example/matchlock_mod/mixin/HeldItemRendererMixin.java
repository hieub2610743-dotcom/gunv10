package com.example.matchlock_mod.mixin;

import com.example.matchlock_mod.MatchlockMod;
import com.example.matchlock_mod.MatchlockModClient;
import com.example.matchlock_mod.client.MusketArmAnimator;
import com.example.matchlock_mod.config.MatchlockModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.PlayerModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    // Khớp display.firstperson_righthand trong matchlock_musket.json:
    //   translation = [-1.5, 2.25, -3.5], scale = [0.75, 0.75, 0.75]
    private static final float DISP_X = -1.5f / 16.0f;
    private static final float DISP_Y =  2.25f / 16.0f;
    private static final float DISP_Z = -3.5f / 16.0f;
    private static final float GEO_PX_TO_HELD = 0.75f / 16.0f;

    // Tâm bone root [0, 8.6, 5.5] quy đổi sang không gian held-item
    private static final float ROOT_PIVOT_X = -0.09375f;
    private static final float ROOT_PIVOT_Y =  0.16875f;
    private static final float ROOT_PIVOT_Z =  0.0390625f;

    // Độ lệch tương đối của iron_sight [0, 11.0, 3.05] so với ROOT_PIVOT (tự bù khi đổi gunScale)
    private static final float IRON_AIM_REL_Y = 0.174613f;
    private static final float IRON_AIM_REL_Z = -0.003477f;

    // Vị trí vai cố định trong không gian camera-head (đã kiểm thử verify_v11_final.png)
    private static final float L_SH_X = -0.68f, L_SH_Y = -0.76f, L_SH_Z = -0.02f;
    private static final float R_SH_X =  0.68f, R_SH_Y = -0.82f, R_SH_Z = -0.02f;
    private static final float L_UP_X =  0.30f, L_UP_Y =  1.00f, L_UP_Z =  0.00f;
    private static final float R_UP_X = -0.30f, R_UP_Y =  1.00f, R_UP_Z =  0.00f;

    @Unique
    private final Matrix4f matchlockMod$headMatrix = new Matrix4f();

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void matchlockMod$captureHeadAndHideOffhand(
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
            return;
        }
        if (hand == Hand.MAIN_HAND && item.isOf(MatchlockMod.MATCHLOCK_MUSKET)) {
            this.matchlockMod$headMatrix.set(matrices.peek().getPositionMatrix());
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

            matrices.translate(side * ox, oy, oz);
        }

        // Giữ stack gunScale mở xuyên suốt renderItem lẫn renderTwoFirstPersonArms
        // để điểm nắm trên súng và bàn tay dùng chung đúng 1 không gian tọa độ!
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

        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntityRenderer playerRenderer =
            (PlayerEntityRenderer) client.getEntityRenderDispatcher().getRenderer(player);
        PlayerEntityModel<AbstractClientPlayerEntity> model = playerRenderer.getModel();
        boolean isSlim = "slim".equals(player.getModel());
        int side = (player.getMainArm() == Arm.RIGHT) ? 1 : -1;

        MatchlockModConfig cfg = MatchlockModConfig.get();
        float gs = Math.max(0.1f, cfg.gunScale);
        float aimT = MatchlockModClient.getSmoothAimProgress(tickDelta);
        MusketArmAnimator.ArmPose pose = MusketArmAnimator.sample(aimT, cfg.armFollowStrength);

        // Áp dụng đầy đủ transform bone root (100% bám theo khẩu súng kể cả khi Inspect/Reload)
        matrices.push();
        matrices.translate(side * ROOT_PIVOT_X, ROOT_PIVOT_Y, ROOT_PIVOT_Z);
        matrices.translate(
            side * (-pose.rootPosX) * GEO_PX_TO_HELD,
            pose.rootPosY * GEO_PX_TO_HELD,
            pose.rootPosZ * GEO_PX_TO_HELD
        );
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * pose.rootRotZ));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -pose.rootRotY));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-pose.rootRotX));
        matrices.translate(-side * ROOT_PIVOT_X, -ROOT_PIVOT_Y, -ROOT_PIVOT_Z);

        // Chuyển đổi tọa độ vai từ không gian camera-head vào không gian held-item của khẩu súng
        Matrix4f gunMatrix = new Matrix4f(matrices.peek().getPositionMatrix());
        if (Math.abs(gunMatrix.determinant()) > 1.0e-7f) {
            Matrix4f headToGun = new Matrix4f(gunMatrix).invert().mul(this.matchlockMod$headMatrix);

            // Quy đổi tọa độ MC-geo sang held-item + cộng độ lệch tinh chỉnh của người dùng (mặc định 0)
            Vector3f leftFist = new Vector3f(
                side * (DISP_X + pose.leftTargetX * GEO_PX_TO_HELD + cfg.leftArmX),
                DISP_Y + (pose.leftTargetY - 8.0f) * GEO_PX_TO_HELD + cfg.leftArmY,
                DISP_Z + pose.leftTargetZ * GEO_PX_TO_HELD + cfg.leftArmZ
            );
            Vector3f rightFist = new Vector3f(
                side * (DISP_X + pose.rightTargetX * GEO_PX_TO_HELD + cfg.rightArmX),
                DISP_Y + (pose.rightTargetY - 8.0f) * GEO_PX_TO_HELD + cfg.rightArmY,
                DISP_Z + pose.rightTargetZ * GEO_PX_TO_HELD + cfg.rightArmZ
            );

            Vector3f leftShoulder = headToGun.transformPosition(new Vector3f(side * L_SH_X, L_SH_Y, L_SH_Z));
            Vector3f leftHintUp = headToGun.transformDirection(new Vector3f(side * L_UP_X, L_UP_Y, L_UP_Z));
            renderIkArm(
                matrices, vertexConsumers, light, player, model,
                side > 0, isSlim, side,
                leftFist, leftShoulder, leftHintUp,
                gs, cfg.armWidthScale, cfg.armLengthScale,
                cfg.leftArmRotX, cfg.leftArmRotY
            );

            Vector3f rightShoulder = headToGun.transformPosition(new Vector3f(side * R_SH_X, R_SH_Y, R_SH_Z));
            Vector3f rightHintUp = headToGun.transformDirection(new Vector3f(side * R_UP_X, R_UP_Y, R_UP_Z));
            renderIkArm(
                matrices, vertexConsumers, light, player, model,
                side < 0, isSlim, side,
                rightFist, rightShoulder, rightHintUp,
                gs, cfg.armWidthScale, cfg.armLengthScale,
                cfg.rightArmRotX, cfg.rightArmRotY
            );
        }

        matrices.pop(); // đóng stack root
        matrices.pop(); // đóng stack gunScale
    }

    @Unique
    private static void renderIkArm(
        MatrixStack matrices,
        VertexConsumerProvider vertexConsumers,
        int light,
        AbstractClientPlayerEntity player,
        PlayerEntityModel<AbstractClientPlayerEntity> model,
        boolean isLeftModel,
        boolean isSlim,
        int side,
        Vector3f fistGun,
        Vector3f shoulderGun,
        Vector3f hintUpGun,
        float gunScale,
        float armWidthScale,
        float armLengthScale,
        float extraRotX,
        float extraRotY
    ) {
        Vector3f diff = new Vector3f(fistGun).sub(shoulderGun);
        float dist = diff.length();
        if (dist < 1.0e-4f) {
            return;
        }

        Vector3f axisY = new Vector3f(diff).div(dist);
        Vector3f hup = new Vector3f(hintUpGun);
        if (hup.lengthSquared() < 1.0e-6f) {
            hup.set(0.0f, 1.0f, 0.0f);
        } else {
            hup.normalize();
        }

        Vector3f axisX = new Vector3f(hup).cross(axisY);
        if (axisX.lengthSquared() < 1.0e-6f) {
            axisX.set(1.0f, 0.0f, 0.0f).cross(axisY);
            if (axisX.lengthSquared() < 1.0e-6f) {
                axisX.set(0.0f, 0.0f, 1.0f).cross(axisY);
            }
        }
        axisX.normalize();
        Vector3f axisZ = new Vector3f(axisX).cross(axisY).normalize();

        // Dùng Quaternionf từ Matrix3f trực chuẩn để MatrixStack cập nhật đúng cả position lẫn normal lighting
        Matrix3f rotMat = new Matrix3f(axisX, axisY, axisZ);
        Quaternionf basisQuat = new Quaternionf().setFromNormalized(rotMat);

        float invGs = 1.0f / Math.max(0.1f, gunScale);
        float scaleXZ = armWidthScale * invGs;
        // Khoảng cách Y gốc của ModelPart tay = 12/16 = 0.75 block (từ vai -2/16 tới bàn tay +10/16)
        float scaleY = Math.max(0.75f, (dist / 0.75f) * armLengthScale);

        // Tâm trục X bàn tay: Steve (wide 4px) = ±1px (0.0625), Alex (slim 3px) = ±0.5px (0.03125)
        float halfPx = isSlim ? 0.03125f : 0.0625f;
        float handCX = isLeftModel ? halfPx : -halfPx;

        matrices.push();
        matrices.translate(fistGun.x, fistGun.y, fistGun.z);
        matrices.multiply(basisQuat);
        if (Math.abs(extraRotY) > 0.01f) {
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * extraRotY));
        }
        if (Math.abs(extraRotX) > 0.01f) {
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(extraRotX));
        }
        matrices.scale(scaleXZ, scaleY, scaleXZ);
        matrices.translate(-handCX, -0.625f, 0.0f);

        renderCleanArmPart(matrices, vertexConsumers, light, player, model, isLeftModel);
        matrices.pop();
    }

    // Vẽ trực tiếp ModelPart với góc xoay (0, 0, 0) để tránh góc yaw dư của CrossbowPosing
    // trong PlayerEntityRenderer.renderArm (giữ nguyên tư thế góc nhìn thứ ba).
    @Unique
    private static void renderCleanArmPart(
        MatrixStack matrices,
        VertexConsumerProvider vertexConsumers,
        int light,
        AbstractClientPlayerEntity player,
        PlayerEntityModel<AbstractClientPlayerEntity> model,
        boolean isLeftModel
    ) {
        ModelPart arm = isLeftModel ? model.leftArm : model.rightArm;
        ModelPart sleeve = isLeftModel ? model.leftSleeve : model.rightSleeve;
        PlayerModelPart sleevePart = isLeftModel ? PlayerModelPart.LEFT_SLEEVE : PlayerModelPart.RIGHT_SLEEVE;

        // Lưu trạng thái cũ để không ảnh hưởng hiển thị góc nhìn thứ ba
        float apx = arm.pivotX, apy = arm.pivotY, apz = arm.pivotZ;
        float ap = arm.pitch, ay = arm.yaw, ar = arm.roll;
        boolean av = arm.visible;

        float spx = sleeve.pivotX, spy = sleeve.pivotY, spz = sleeve.pivotZ;
        float sp = sleeve.pitch, sy = sleeve.yaw, sr = sleeve.roll;
        boolean sv = sleeve.visible;

        arm.setPivot(0.0f, 0.0f, 0.0f);
        arm.setAngles(0.0f, 0.0f, 0.0f);
        arm.visible = true;

        sleeve.setPivot(0.0f, 0.0f, 0.0f);
        sleeve.setAngles(0.0f, 0.0f, 0.0f);
        sleeve.visible = player.isPartVisible(sleevePart);

        Identifier skin = player.getSkinTexture();
        arm.render(
            matrices,
            vertexConsumers.getBuffer(RenderLayer.getEntitySolid(skin)),
            light,
            OverlayTexture.DEFAULT_UV
        );
        if (sleeve.visible) {
            sleeve.render(
                matrices,
                vertexConsumers.getBuffer(RenderLayer.getEntityTranslucent(skin)),
                light,
                OverlayTexture.DEFAULT_UV
            );
        }

        arm.setPivot(apx, apy, apz);
        arm.setAngles(ap, ay, ar);
        arm.visible = av;

        sleeve.setPivot(spx, spy, spz);
        sleeve.setAngles(sp, sy, sr);
        sleeve.visible = sv;
    }
}
