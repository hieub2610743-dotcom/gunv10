package com.example.matchlock_mod.client;

import com.example.matchlock_mod.MatchlockMod;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public class MusketRenderer extends GeoItemRenderer<MatchlockMod.MatchlockMusketItem> {
    // Khử độ lệch +0.51 block của GeckoLib 4 để tâm Y = 8 trong sung_hoa_mai.geo.json khớp display
    private static final float GECKOLIB_Y_FIX = -0.51f;

    public MusketRenderer() {
        super(new MusketGeoModel());
    }

    @Override
    public void preRender(
        MatrixStack poseStack,
        MatchlockMod.MatchlockMusketItem animatable,
        BakedGeoModel model,
        @Nullable VertexConsumerProvider bufferSource,
        @Nullable VertexConsumer buffer,
        boolean isReRender,
        float partialTick,
        int packedLight,
        int packedOverlay,
        float red,
        float green,
        float blue,
        float alpha
    ) {
        super.preRender(
            poseStack, animatable, model, bufferSource, buffer,
            isReRender, partialTick, packedLight, packedOverlay,
            red, green, blue, alpha
        );
        if (!isReRender) {
            poseStack.translate(0.0f, GECKOLIB_Y_FIX, 0.0f);
        }
    }
}
