package com.example.matchlock_mod.client;

import net.minecraft.util.math.MathHelper;

public final class MusketArmAnimator {
    // Tọa độ điểm nắm gốc theo hệ tọa độ Bedrock (đồng bộ trực tiếp với sung_hoa_mai.geo.json).
    // Khi quy đổi sang held-item sẽ đảo dấu X để khớp với GeckoLib.
    public static final float[] LEFT_HOLD_B  = {0.0f, 8.05f, -5.5f}; // giữa mặt dưới ốp lót gỗ trước
    public static final float[] RIGHT_HOLD_B = {0.0f, 7.50f,  5.2f}; // giữa mặt dưới cổ báng & ổ khóa

    public static final class ArmPose {
        // Transform bone root (pixel & độ của animation.sung_hoa_mai.*)
        public float rootPosX, rootPosY, rootPosZ;
        public float rootRotX, rootRotY, rootRotZ;

        // Điểm bám mục tiêu của 2 bàn tay trong không gian Bedrock geo
        public float leftBedrockX = LEFT_HOLD_B[0];
        public float leftBedrockY = LEFT_HOLD_B[1];
        public float leftBedrockZ = LEFT_HOLD_B[2];

        public float rightBedrockX = RIGHT_HOLD_B[0];
        public float rightBedrockY = RIGHT_HOLD_B[1];
        public float rightBedrockZ = RIGHT_HOLD_B[2];
    }

    private static volatile String activeAnim = "";
    private static volatile long startNanos = 0L;
    private static volatile float animDurationSec = 1.0f;

    // --- Keyframe root tách riêng pos_t/rot_t khớp 100% sung_hoa_mai.animation.json ---
    private static final float[] RELOAD_POS_T = {0.0f, 0.38f, 0.65f, 0.88f, 1.08f, 1.32f, 1.48f, 1.66f, 2.15f, 2.7f, 2.96f, 3.24f, 3.54f, 4.15f, 4.48f, 4.78f, 5.0f};
    private static final float[][] RELOAD_POS = {
        {0f, 0f, 0f}, {-0.5f, -1.75f, 1.5f}, {-0.55f, -1.85f, 1.6f}, {-0.5f, -1.7f, 1.55f},
        {-0.2f, -2.4f, 1.8f}, {0.85f, -3.55f, 2.2f}, {0.85f, -3.72f, 2.15f}, {0.82f, -3.5f, 2.2f},
        {0.75f, -3.45f, 2.2f}, {0.78f, -3.78f, 2.25f}, {0.75f, -3.45f, 2.2f}, {0.8f, -3.82f, 2.25f},
        {0.75f, -3.45f, 2.2f}, {0.55f, -2.6f, 1.85f}, {-0.05f, -0.25f, 0.25f}, {0f, 0.08f, -0.05f},
        {0f, 0f, 0f}
    };
    private static final float[] RELOAD_ROT_T = {0.0f, 0.38f, 0.62f, 0.8f, 1.05f, 1.32f, 1.48f, 1.66f, 2.2f, 2.7f, 2.96f, 3.24f, 3.54f, 4.15f, 4.52f, 4.8f, 5.0f};
    private static final float[][] RELOAD_ROT = {
        {0f, 0f, 0f}, {18f, 14f, -22f}, {16f, 14f, -23f}, {19f, 14f, -21f},
        {14f, 10f, -16f}, {-56f, -15f, 11f}, {-53.5f, -15f, 11.5f}, {-57f, -15f, 11f},
        {-58f, -16f, 12f}, {-54.5f, -16f, 12f}, {-58f, -16f, 12f}, {-54f, -16f, 12f},
        {-58f, -16f, 12f}, {-40f, -10f, 8f}, {1.5f, 1f, -1.5f}, {-0.8f, 0f, 0f},
        {0f, 0f, 0f}
    };

    // 22 mốc tay trái nạp đạn theo hệ Bedrock:
    // pan_flash=[-1.42, 9.96, 2.65], muzzle=[0, 9.95, -15.55], ramrod sau lật -180° ở Z=-17.01..-32.78
    private static final float[] RELOAD_LEFT_T = {
        0.0f, 0.28f, 0.45f, 0.65f, 0.88f, 1.08f, 1.32f, 1.48f, 1.66f, 1.75f,
        2.08f, 2.2f, 2.36f, 2.7f, 2.96f, 3.24f, 3.54f, 3.7f, 3.82f, 4.15f, 4.48f, 5.0f
    };
    private static final float[][] RELOAD_LEFT_B = {
        { 0.0f,  8.05f,  -5.5f},  // 0.00: giữ ốp lót gỗ gốc
        {-0.75f, 8.85f,  -1.2f},  // 0.28: di chuyển sang phía ổ khóa
        {-1.65f, 9.55f,   2.25f}, // 0.45: gạt mở nắp chảo
        {-1.45f, 9.85f,   2.6f},  // 0.65: rắc thuốc mồi sát pan_flash
        {-1.6f,  9.45f,   2.15f}, // 0.88: đóng nắp chảo
        {-0.8f,  8.8f,   -3.5f},  // 1.08: vòng tay lên phía nòng
        {-0.35f, 10.6f, -15.4f},  // 1.32: đưa tay tới miệng nòng (muzzle)
        {-0.25f, 10.9f, -15.65f}, // 1.48: đỉnh động tác đổ thuốc
        {-0.15f, 10.0f, -15.3f},  // 1.66: hạ tay khỏi miệng nòng
        {-0.05f,  8.2f, -13.8f},  // 1.75: nắm đầu thanh thông nòng (tip Z=-14.49)
        {-0.05f,  8.2f, -18.2f},  // 2.08: rút thanh thông nòng
        {-0.05f,  9.95f, -19.2f}, // 2.20: nhấc ngang miệng nòng
        {-0.05f,  9.95f, -20.5f}, // 2.36: lật -180° đưa vào nòng
        {-0.05f,  9.95f, -18.2f}, // 2.70: tống đạn lần 1 (tail Z=-19.27)
        {-0.05f,  9.95f, -23.5f}, // 2.96: nhấc lên (tail Z=-29.78)
        {-0.05f,  9.95f, -17.8f}, // 3.24: tống đạn lần 2 (tail Z=-18.77)
        {-0.05f,  9.95f, -20.8f}, // 3.54: rút thanh thông nòng ra
        {-0.05f,  9.95f, -18.8f}, // 3.70: lật trả lại góc rãnh
        {-0.05f,  8.2f, -17.8f},  // 3.82: canh thẳng với rãnh dưới nòng
        {-0.05f,  7.9f, -12.0f},  // 4.15: đẩy khóa thanh thông nòng
        { 0.0f,  8.05f,  -5.5f},  // 4.48: trở về ốp lót trước
        { 0.0f,  8.05f,  -5.5f}   // 5.00: giữ tư thế gốc
    };

    private static final float[] INSPECT_POS_T = {0.0f, 0.62f, 1.3f, 1.9f, 2.45f, 3.05f, 3.55f, 3.95f, 4.4f};
    private static final float[][] INSPECT_POS = {
        {0f, 0f, 0f}, {0.85f, 0.9f, 2.2f}, {0.78f, 0.95f, 2.15f}, {0.82f, 0.85f, 2.18f},
        {-0.95f, 0.45f, 1.95f}, {-1.05f, 0.35f, 1.9f}, {-0.15f, 1.15f, 2.05f}, {-0.05f, 0.55f, 0.9f},
        {0f, 0f, 0f}
    };
    private static final float[] INSPECT_ROT_T = {0.0f, 0.62f, 1.05f, 1.42f, 1.9f, 2.5f, 3.05f, 3.55f, 3.95f, 4.4f};
    private static final float[][] INSPECT_ROT = {
        {0f, 0f, 0f}, {-8f, 32f, -18f}, {-9.5f, 35f, -19.5f}, {-7.5f, 30f, -17f},
        {-9f, 28f, -16f}, {-10f, -38f, 24f}, {-13.5f, -34f, 22f}, {-3f, 6f, 2f},
        {-1.2f, 2f, 0.5f}, {0f, 0f, 0f}
    };

    private static final float[] SHOOT_POS_T = {0.0f, 0.14f, 0.21f, 0.26f, 0.36f, 0.55f, 0.76f, 1.15f};
    private static final float[][] SHOOT_POS = {
        {0f, 0f, 0f}, {0f, -0.04f, 0.22f}, {0f, -0.02f, 0.3f}, {-0.25f, 0.6f, 3.15f},
        {-0.18f, 0.42f, 2.25f}, {-0.02f, -0.1f, 0.15f}, {0f, 0.04f, -0.08f}, {0f, 0f, 0f}
    };
    private static final float[] SHOOT_ROT_T = {0.0f, 0.14f, 0.21f, 0.27f, 0.38f, 0.58f, 0.8f, 1.15f};
    private static final float[][] SHOOT_ROT = {
        {0f, 0f, 0f}, {-0.8f, 0.6f, 0.3f}, {-0.5f, 0.5f, 0.2f}, {-14.5f, 2.5f, 2.8f},
        {-10.8f, 1.8f, 1.9f}, {1.4f, -0.3f, -0.3f}, {-0.6f, 0.1f, 0f}, {0f, 0f, 0f}
    };

    private static final float[] AIM_SHOOT_POS_T = {0.0f, 0.13f, 0.19f, 0.24f, 0.34f, 0.52f, 0.72f, 1.0f};
    private static final float[][] AIM_SHOOT_POS = {
        {0f, 1.35f, 2.4f}, {0f, 1.35f, 2.5f}, {0f, 1.35f, 2.55f}, {-0.12f, 1.72f, 4.35f},
        {-0.08f, 1.58f, 3.65f}, {0f, 1.3f, 2.28f}, {0f, 1.37f, 2.43f}, {0f, 1.35f, 2.4f}
    };
    private static final float[] AIM_SHOOT_ROT_T = {0.0f, 0.13f, 0.19f, 0.25f, 0.36f, 0.54f, 0.74f, 1.0f};
    private static final float[][] AIM_SHOOT_ROT = {
        {0.58f, 0f, 0f}, {0.2f, 0.3f, 0.15f}, {0.4f, 0.25f, 0.1f}, {-7.42f, 1.2f, 1.2f},
        {-4.64f, 0.8f, 0.8f}, {1.31f, -0.15f, -0.15f}, {0.41f, 0f, 0f}, {0.58f, 0f, 0f}
    };

    private static final float[] MISFIRE_POS_T = {0.0f, 0.13f, 0.24f, 0.42f, 0.62f, 0.9f};
    private static final float[][] MISFIRE_POS = {
        {0f, 0f, 0f}, {0f, -0.22f, 0.25f}, {0f, -0.08f, 0.12f}, {-0.35f, -0.45f, 0.65f},
        {-0.3f, -0.4f, 0.55f}, {0f, 0f, 0f}
    };
    private static final float[] MISFIRE_ROT_T = {0.0f, 0.13f, 0.24f, 0.42f, 0.62f, 0.9f};
    private static final float[][] MISFIRE_ROT = {
        {0f, 0f, 0f}, {1.8f, -0.4f, -0.8f}, {0.6f, 0.5f, -1.5f}, {-2.5f, 11f, -15f},
        {-2.2f, 10.5f, -14f}, {0f, 0f, 0f}
    };

    private MusketArmAnimator() {
    }

    public static void trigger(String animName, float durationSec) {
        if ("reset".equals(animName) || animName == null || animName.isEmpty()) {
            activeAnim = "";
            return;
        }
        activeAnim = animName;
        animDurationSec = Math.max(0.05f, durationSec);
        startNanos = System.nanoTime();
    }

    public static void clear() {
        activeAnim = "";
    }

    public static float getInspectCenterFactor() {
        if (!"inspect".equals(activeAnim)) {
            return 0.0f;
        }
        float elapsedSec = (System.nanoTime() - startNanos) / 1_000_000_000.0f;
        float dur = animDurationSec;
        if (elapsedSec <= 0.0f || elapsedSec >= dur) {
            return 0.0f;
        }
        float easeInEnd = Math.min(0.55f, dur * 0.2f);
        float easeOutStart = Math.max(easeInEnd, dur - Math.min(0.70f, dur * 0.25f));
        if (elapsedSec < easeInEnd) {
            float u = elapsedSec / easeInEnd;
            return u * u * (3.0f - 2.0f * u);
        }
        if (elapsedSec > easeOutStart) {
            float u = (dur - elapsedSec) / (dur - easeOutStart);
            return u * u * (3.0f - 2.0f * u);
        }
        return 1.0f;
    }

    public static ArmPose sample(float smoothAimProgress, float reloadHandStrength) {
        ArmPose pose = new ArmPose();

        if (smoothAimProgress > 0.001f) {
            pose.rootPosY = MathHelper.lerp(smoothAimProgress, 0.0f, 1.35f);
            pose.rootPosZ = MathHelper.lerp(smoothAimProgress, 0.0f, 2.4f);
            pose.rootRotX = MathHelper.lerp(smoothAimProgress, 0.0f, 0.58f);
        }

        String anim = activeAnim;
        if (anim.isEmpty()) {
            return pose;
        }

        float elapsedSec = (System.nanoTime() - startNanos) / 1_000_000_000.0f;
        if (elapsedSec >= animDurationSec) {
            activeAnim = "";
            return pose;
        }

        switch (anim) {
            case "reload" -> {
                float t = (elapsedSec / animDurationSec) * 5.0f;
                float[] p = sampleVec3(RELOAD_POS_T, RELOAD_POS, t);
                float[] r = sampleVec3(RELOAD_ROT_T, RELOAD_ROT, t);
                float[] l = sampleVec3(RELOAD_LEFT_T, RELOAD_LEFT_B, t);
                pose.rootPosX = p[0]; pose.rootPosY = p[1]; pose.rootPosZ = p[2];
                pose.rootRotX = r[0]; pose.rootRotY = r[1]; pose.rootRotZ = r[2];
                pose.leftBedrockX = MathHelper.lerp(reloadHandStrength, LEFT_HOLD_B[0], l[0]);
                pose.leftBedrockY = MathHelper.lerp(reloadHandStrength, LEFT_HOLD_B[1], l[1]);
                pose.leftBedrockZ = MathHelper.lerp(reloadHandStrength, LEFT_HOLD_B[2], l[2]);
            }
            case "inspect" -> {
                float t = (elapsedSec / animDurationSec) * 4.4f;
                float[] p = sampleVec3(INSPECT_POS_T, INSPECT_POS, t);
                float[] r = sampleVec3(INSPECT_ROT_T, INSPECT_ROT, t);
                pose.rootPosX = p[0]; pose.rootPosY = p[1]; pose.rootPosZ = p[2];
                pose.rootRotX = r[0]; pose.rootRotY = r[1]; pose.rootRotZ = r[2];
            }
            case "shoot" -> {
                float t = (elapsedSec / animDurationSec) * 1.15f;
                float[] p = sampleVec3(SHOOT_POS_T, SHOOT_POS, t);
                float[] r = sampleVec3(SHOOT_ROT_T, SHOOT_ROT, t);
                pose.rootPosX = p[0]; pose.rootPosY = p[1]; pose.rootPosZ = p[2];
                pose.rootRotX = r[0]; pose.rootRotY = r[1]; pose.rootRotZ = r[2];
            }
            case "aim_shoot" -> {
                float t = (elapsedSec / animDurationSec) * 1.0f;
                float[] p = sampleVec3(AIM_SHOOT_POS_T, AIM_SHOOT_POS, t);
                float[] r = sampleVec3(AIM_SHOOT_ROT_T, AIM_SHOOT_ROT, t);
                pose.rootPosX = p[0]; pose.rootPosY = p[1]; pose.rootPosZ = p[2];
                pose.rootRotX = r[0]; pose.rootRotY = r[1]; pose.rootRotZ = r[2];
            }
            case "misfire" -> {
                float t = (elapsedSec / animDurationSec) * 0.9f;
                float[] p = sampleVec3(MISFIRE_POS_T, MISFIRE_POS, t);
                float[] r = sampleVec3(MISFIRE_ROT_T, MISFIRE_ROT, t);
                pose.rootPosX = p[0]; pose.rootPosY = p[1]; pose.rootPosZ = p[2];
                pose.rootRotX = r[0]; pose.rootRotY = r[1]; pose.rootRotZ = r[2];
            }
            default -> activeAnim = "";
        }
        return pose;
    }

    private static float[] sampleVec3(float[] times, float[][] values, float t) {
        if (t <= times[0]) {
            return values[0];
        }
        int last = times.length - 1;
        if (t >= times[last]) {
            return values[last];
        }
        for (int i = 0; i < last; i++) {
            if (t >= times[i] && t <= times[i + 1]) {
                float span = times[i + 1] - times[i];
                float raw = (span <= 1.0e-5f) ? 0.0f : (t - times[i]) / span;
                float alpha = raw * raw * (3.0f - 2.0f * raw);
                return new float[]{
                    MathHelper.lerp(alpha, values[i][0], values[i + 1][0]),
                    MathHelper.lerp(alpha, values[i][1], values[i + 1][1]),
                    MathHelper.lerp(alpha, values[i][2], values[i + 1][2])
                };
            }
        }
        return values[last];
    }
}
