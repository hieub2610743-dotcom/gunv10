package com.example.matchlock_mod;

import com.example.matchlock_mod.client.MatchlockConfigScreen;
import com.example.matchlock_mod.client.MusketArmAnimator;
import com.example.matchlock_mod.client.MusketClientEffects;
import com.example.matchlock_mod.config.MatchlockModConfig;
import com.example.matchlock_mod.client.MusketRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import net.minecraft.client.render.item.BuiltinModelItemRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;
import software.bernie.geckolib.animatable.client.RenderProvider;

public class MatchlockModClient implements ClientModInitializer {
    private static KeyBinding reloadKey;
    private static KeyBinding inspectKey;
    private static KeyBinding configKey;
    private static boolean wasAiming = false;
    private static float aimProgress = 0.0f;
    private static float prevAimProgress = 0.0f;
    private static int handWarnCooldown = 0;

    public static float getSmoothAimProgress(float tickDelta) {
        float p = MathHelper.lerp(tickDelta, prevAimProgress, aimProgress);
        return p * p * (3.0f - 2.0f * p);
    }

    public static boolean isAimingLocal() {
        return wasAiming;
    }

    public static void handleLeftClickShoot(ClientPlayerEntity player) {
        if (!MatchlockMod.isHandsReadyForMusket(player)) {
            warnHandsNotReady(player);
            return;
        }
        if (MatchlockMod.MatchlockMusketItem.isReloading(player.getMainHandStack())) {
            return;
        }
        ClientPlayNetworking.send(MatchlockMod.SHOOT_PACKET_ID, PacketByteBufs.create());
    }

    private static void warnHandsNotReady(ClientPlayerEntity player) {
        if (handWarnCooldown > 0) {
            return;
        }
        handWarnCooldown = 20;
        if (player.getOffHandStack().isOf(MatchlockMod.MATCHLOCK_MUSKET)
            && !player.getMainHandStack().isOf(MatchlockMod.MATCHLOCK_MUSKET)) {
            player.sendMessage(
                Text.literal("Hãy cầm súng ở tay chính và để trống tay phụ!").formatted(Formatting.RED),
                true
            );
        } else {
            player.sendMessage(
                Text.literal("Cần để trống tay phụ mới có thể sử dụng súng!").formatted(Formatting.RED),
                true
            );
        }
    }

    @Override
    public void onInitializeClient() {
        MatchlockModConfig.load();

        // Viên bi đồng nhỏ gọn khi bay trong không trung
        EntityRendererRegistry.register(
            MatchlockMod.COPPER_AMMO,
            ctx -> new FlyingItemEntityRenderer<>(ctx, 0.4f, false)
        );

        // Đăng ký RenderProvider & handler âm thanh/hạt chỉ phía client
        MatchlockMod.MatchlockMusketItem.clientRendererFactory = consumer -> consumer.accept(new RenderProvider() {
            private MusketRenderer renderer;

            @Override
            public BuiltinModelItemRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new MusketRenderer();
                }
                return this.renderer;
            }
        });
        MatchlockMod.MatchlockMusketItem.clientSoundHandler = MusketClientEffects::playSound;
        MatchlockMod.MatchlockMusketItem.clientParticleHandler = MusketClientEffects::spawnParticle;

        reloadKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.matchlock_mod.reload",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "category.matchlock_mod.musket"
        ));

        inspectKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.matchlock_mod.inspect",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "category.matchlock_mod.musket"
        ));

        configKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.matchlock_mod.config",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_O,
            "category.matchlock_mod.musket"
        ));

        // Server báo giật súng khi viên đạn thực sự khai hỏa
        ClientPlayNetworking.registerGlobalReceiver(MatchlockMod.RECOIL_PACKET_ID, (client, handler, buf, sender) -> {
            float recoilPitch = buf.readFloat();
            client.execute(() -> {
                if (client.player != null) {
                    client.player.setPitch(client.player.getPitch() - recoilPitch);
                }
            });
        });

        // Server báo thoát trạng thái ngắm (ví dụ khi xịt thuốc hoặc nạp đạn)
        ClientPlayNetworking.registerGlobalReceiver(MatchlockMod.CLEAR_AIM_PACKET_ID, (client, handler, buf, sender) -> {
            client.execute(() -> {
                wasAiming = false;
            });
        });

        // Đồng bộ animation giữa server và bộ điều khiển chuyển động tay client
        ClientPlayNetworking.registerGlobalReceiver(MatchlockMod.SYNC_ANIM_PACKET_ID, (client, handler, buf, sender) -> {
            String animName = buf.readString(32);
            float durationSec = buf.readFloat();
            client.execute(() -> MusketArmAnimator.trigger(animName, durationSec));
        });

        // Đồng bộ cấu hình từ máy chủ xuống client
        ClientPlayNetworking.registerGlobalReceiver(MatchlockMod.CONFIG_SYNC_PACKET_ID, (client, handler, buf, sender) -> {
            MatchlockModConfig synced = MatchlockModConfig.fromPacket(buf);
            client.execute(() -> MatchlockModConfig.setFromSync(synced));
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (handWarnCooldown > 0) {
                handWarnCooldown--;
            }

            if (client.player == null) {
                wasAiming = false;
                aimProgress = 0.0f;
                prevAimProgress = 0.0f;
                MusketArmAnimator.clear();
                return;
            }

            boolean holdingMusket = MatchlockMod.isHoldingMusket(client.player);
            boolean handsReady = MatchlockMod.isHandsReadyForMusket(client.player);
            if (!handsReady) {
                MusketArmAnimator.clear();
            }
            boolean reloading = handsReady && MatchlockMod.MatchlockMusketItem.isReloading(client.player.getMainHandStack());

            // Chuột phải giữ để ngắm (chỉ khi không mở GUI, cả 2 tay hợp lệ, không đang nạp đạn)
            boolean rightHeld = client.currentScreen == null && client.options.useKey.isPressed();
            if (holdingMusket && !handsReady && rightHeld && !wasAiming) {
                warnHandsNotReady(client.player);
            }

            boolean aimingNow = handsReady && rightHeld && !reloading;
            if (aimingNow != wasAiming) {
                wasAiming = aimingNow;
                PacketByteBuf buf = PacketByteBufs.create();
                buf.writeBoolean(aimingNow);
                ClientPlayNetworking.send(MatchlockMod.AIM_PACKET_ID, buf);
            }

            prevAimProgress = aimProgress;
            // 0.125/tick * 8 ticks = 0.40s khớp thời lượng animation.sung_hoa_mai.aim
            float step = aimingNow ? 0.125f : -0.16f;
            aimProgress = MathHelper.clamp(aimProgress + step, 0.0f, 1.0f);

            while (reloadKey.wasPressed()) {
                if (client.currentScreen != null || !holdingMusket) {
                    continue;
                }
                if (!handsReady) {
                    warnHandsNotReady(client.player);
                    continue;
                }
                ClientPlayNetworking.send(MatchlockMod.RELOAD_PACKET_ID, PacketByteBufs.create());
            }

            while (inspectKey.wasPressed()) {
                if (client.currentScreen != null || !holdingMusket) {
                    continue;
                }
                if (!handsReady) {
                    warnHandsNotReady(client.player);
                    continue;
                }
                if (!aimingNow && !reloading) {
                    ClientPlayNetworking.send(MatchlockMod.INSPECT_PACKET_ID, PacketByteBufs.create());
                }
            }

            while (configKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new MatchlockConfigScreen(null));
                }
            }
        });
    }
}
