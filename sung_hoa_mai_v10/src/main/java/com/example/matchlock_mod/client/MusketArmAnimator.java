package com.example.matchlock_mod.client;

import net.minecraft.util.math.MathHelper;

public final class MusketArmAnimator {
    public static final class ArmPose {
        // Transform root (theo đơn vị pixel & độ của animation.sung_hoa_mai.*)
        public float rootPosX, rootPosY, rootPosZ;
        public float rootRotX, rootRotY, rootRotZ;

        // Dịch chuyển / xoay bổ trợ cho tay trái (không gian held-item)
        public float leftAddX, leftAddY, leftAddZ;
        public float leftAddRotX, leftAddRotY;

        // Dịch chuyển / xoay bổ trợ cho tay phải (không gian held-item)
        public float rightAddX, rightAddY, rightAddZ;
        public float rightAddRotX, rightAddRotY;
    }

    private static volatile String activeAnim = "";
    private static volatile long startNanos = 0L;
    private static volatile float animDurationSec = 1.0f;

    // --- Keyframe root khớp chính xác sung_hoa_mai.animation.json ---
    private static final float[] RELOAD_T = {
        0.0f, 0.38f, 0.65f, 0.88f, 1.08f, 1.32f, 1.48f, 1.66f, 2.15f,
        2.70f, 2.96f, 3.24f, 3.54f, 4.15f, 4.48f, 4.78f, 5.00f
    };
    private static final float[][] RELOAD_POS = {
        {0f, 0f, 0f}, {-0.5f, -1.75f, 1.5f}, {-0.55f, -1.85f, 1.6f}, {-0.5f, -1.7f, 1.55f},
        {-0.2f, -2.4f, 1.8f}, {0.85f, -3.55f, 2.2f}, {0.85f, -3.72f, 2.15f}, {0.82f, -3.5f, 2.2f},
        {0.75f, -3.45f, 2.2f}, {0.78f, -3.78f, 2.25f}, {0.75f, -3.45f, 2.2f}, {0.8f, -3.82f, 2.25f},
        {0.75f, -3.45f, 2.2f}, {0.55f, -2.6f, 1.85f}, {-0.05f, -0.25f, 0.25f}, {0f, 0.08f, -0.05f},
        {0f, 0f, 0f}
    };
    private static final float[][] RELOAD_ROT = {
        {0f, 0f, 0f}, {18f, 14f, -22f}, {16f, 14f, -23f}, {19f, 14f, -21f},
        {14f, 10f, -16f}, {-56f, -15f, 11f}, {-53.5f, -15f, 11.5f}, {-57f, -15f, 11f},
        {-58f, -16f, 12f}, {-54.5f, -16f, 12f}, {-58f, -16f, 12f}, {-54f, -16f, 12f},
        {-58f, -16f, 12f}, {-40f, -10f, 8f}, {1.5f, 1f, -1.5f}, {-0.8f, 0f, 0f},
        {0f, 0f, 0f}
    };

    // Chuyển động tay trái bổ trợ trong lúc nạp đạn (mồi thuốc -> đổ thuốc -> rút/tống thông nòng)
    private static final float[] RELOAD_LEFT_T = {
        0.0f, 0.28f, 0.45f, 0.72f, 0.98f, 1.25f, 1.50f, 1.75f,
        2.08f, 2.35f, 2.70f, 2.96f, 3.24f, 3.54f, 3.82f, 4.15f, 4.48f, 5.00f
    };
    private static final float[][] RELOAD_LEFT_POS = {
        {0.00f,  0.00f,  0.00f},
        {0.06f, -0.02f,  0.14f},  // đưa tay thấp về phía ổ khóa / chảo thuốc
        {0.10f, -0.02f,  0.22f},  // mở nắp & rắc thuốc mồi (không che ổ khóa)
        {0.09f, -0.02f,  0.20f},  // đóng nắp chảo
        {0.03f,  0.00f,  0.10f},
        {0.04f,  0.12f, -0.20f},  // đưa tay lên đầu nòng đổ thuốc
        {0.04f,  0.14f, -0.28f},
        {0.02f,  0.02f, -0.12f},  // cầm vào đầu thông nòng
        {0.02f,  0.00f, -0.36f},  // rút thông nòng ra khỏi rãnh
        {0.03f,  0.12f, -0.30f},  // xoay đầu thông nòng lên miệng nòng
        {0.03f,  0.10f, -0.16f},  // tống đạn lần 1
        {0.03f,  0.13f, -0.28f},  // nhấc lên
        {0.03f,  0.10f, -0.14f},  // tống đạn lần 2
        {0.03f,  0.12f, -0.30f},  // rút thông nòng ra
        {0.02f,  0.00f, -0.32f},  // hạ về rãnh dưới nòng
        {0.00f,  0.00f,  0.00f},  // đẩy vào khóa & nắm lại ốp lót
        {0.00f,  0.00f,  0.00f},
        {0.00f,  0.00f,  0.00f}
    };

    private static final float[] INSPECT_T = {
        0.0f, 0.62f, 1.05f, 1.42f, 1.90f, 2.50f, 3.05f, 3.55f, 3.95f, 4.40f
    };
    private static final float[][] INSPECT_POS = {
        {0f, 0f, 0f}, {0.85f, 0.9f, 2.2f}, {0.80f, 0.92f, 2.18f}, {0.80f, 0.90f, 2.17f},
        {0.82f, 0.85f, 2.18f}, {-0.95f, 0.45f, 1.95f}, {-1.05f, 0.35f, 1.9f}, {-0.15f, 1.15f, 2.05f},
        {-0.05f, 0.55f, 0.9f}, {0f, 0f, 0f}
    };
    private static final float[][] INSPECT_ROT = {
        {0f, 0f, 0f}, {-8f, 32f, -18f}, {-9.5f, 35f, -19.5f}, {-7.5f, 30f, -17f},
        {-9f, 28f, -16f}, {-10f, -38f, 24f}, {-13.5f, -34f, 22f}, {-3f, 6f, 2f},
        {-1.2f, 2f, 0.5f}, {0f, 0f, 0f}
    };
    // Hạ gọn cả 2 tay xuống mép dưới khi inspect để không che nòng, khóa hay chảo thuốc
    private static final float[] INSPECT_ARM_T = {
        0.0f, 0.50f, 1.05f, 1.75f, 2.45f, 3.15f, 3.70f, 4.40f
    };
    private static final float[][] INSPECT_LEFT_POS = {
        { 0.00f,  0.00f,  0.00f},
        {-0.08f, -0.26f, -0.06f},
        {-0.10f, -0.32f, -0.08f},
        {-0.10f, -0.32f, -0.08f},
        {-0.10f, -0.32f, -0.08f},
        {-0.10f, -0.32f, -0.08f},
        {-0.08f, -0.26f, -0.06f},
        { 0.00f,  0.00f,  0.00f}
    };
    private static final float[][] INSPECT_RIGHT_POS = {
        {0.00f,  0.00f,  0.00f},
        {0.08f, -0.26f, -0.16f},
        {0.10f, -0.32f, -0.20f},
        {0.10f, -0.32f, -0.20f},
        {0.10f, -0.32f, -0.20f},
        {0.10f, -0.32f, -0.20f},
        {0.08f, -0.26f, -0.16f},
        {0.00f,  0.00f,  0.00f}
    };

    private static final float[] SHOOT_T = {0.0f, 0.14f, 0.21f, 0.26f, 0.36f, 0.55f, 0.76f, 1.15f};
    private static final float[][] SHOOT_POS = {
        {0f, 0f, 0f}, {0f, -0.04f, 0.22f}, {0f, -0.02f, 0.3f}, {-0.25f, 0.6f, 3.15f},
        {-0.18f, 0.42f, 2.25f}, {-0.02f, -0.1f, 0.15f}, {0f, 0.04f, -0.08f}, {0f, 0f, 0f}
    };
    private static final float[][] SHOOT_ROT = {
        {0f, 0f, 0f}, {-0.8f, 0.6f, 0.3f}, {-0.5f, 0.5f, 0.2f}, {-14.5f, 2.5f, 2.8f},
        {-10.8f, 1.8f, 1.9f}, {1.4f, -0.3f, -0.3f}, {-0.6f, 0.1f, 0f}, {0f, 0f, 0f}
    };

    private static final float[] AIM_SHOOT_T = {0.0f, 0.13f, 0.19f, 0.24f, 0.34f, 0.52f, 0.72f, 1.00f};
    private static final float[][] AIM_SHOOT_POS = {
        {0f, 1.35f, 2.4f}, {0f, 1.35f, 2.5f}, {0f, 1.35f, 2.55f}, {-0.12f, 1.72f, 4.35f},
        {-0.08f, 1.58f, 3.65f}, {0f, 1.3f, 2.28f}, {0f, 1.37f, 2.43f}, {0f, 1.35f, 2.4f}
    };
    private static final float[][] AIM_SHOOT_ROT = {
        {0.58f, 0f, 0f}, {0.2f, 0.3f, 0.15f}, {0.4f, 0.25f, 0.1f}, {-7.42f, 1.2f, 1.2f},
        {-4.64f, 0.8f, 0.8f}, {1.31f, -0.15f, -0.15f}, {0.41f, 0f, 0f}, {0.58f, 0f, 0f}
    };

    private static final float[] MISFIRE_T = {0.0f, 0.13f, 0.24f, 0.42f, 0.62f, 0.90f};
    private static final float[][] MISFIRE_POS = {
        {0f, 0f, 0f}, {0f, -0.22f, 0.25f}, {0f, -0.08f, 0.12f},
        {-0.35f, -0.45f, 0.65f}, {-0.3f, -0.4f, 0.55f}, {0f, 0f, 0f}
    };
    private static final float[][] MISFIRE_ROT = {
        {0f, 0f, 0f}, {1.8f, -0.4f, -0.8f}, {0.6f, 0.5f, -1.5f},
        {-2.5f, 11f, -15f}, {-2.2f, 10.5f, -14f}, {0f, 0f, 0f}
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

    // Hệ số 0..1 đưa cả súng lẫn 2 tay mượt ra giữa màn hình khi đang inspect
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

    public static ArmPose sample(float smoothAimProgress) {
        ArmPose pose = new ArmPose();

        // Mặc định bám theo độ ngắm nếu không có animation khác chạy đè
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
                float[] p = sampleVec3(RELOAD_T, RELOAD_POS, t);
                float[] r = sampleVec3(RELOAD_T, RELOAD_ROT, t);
                float[] l = sampleVec3(RELOAD_LEFT_T, RELOAD_LEFT_POS, t);
                pose.rootPosX = p[0]; pose.rootPosY = p[1]; pose.rootPosZ = p[2];
                pose.rootRotX = r[0]; pose.rootRotY = r[1]; pose.rootRotZ = r[2];
                pose.leftAddX = l[0]; pose.leftAddY = l[1]; pose.leftAddZ = l[2];
                if (t > 0.32f && t < 1.02f) {
                    float w = bellWeight(t, 0.32f, 0.45f, 0.88f, 1.02f);
                    pose.leftAddRotY = 12.0f * w;
                    pose.leftAddRotX = 8.0f * w;
                } else if (t >= 1.75f && t <= 4.10f) {
                    float w = bellWeight(t, 1.75f, 2.05f, 3.80f, 4.10f);
                    pose.leftAddRotY = 10.0f * w;
                    pose.leftAddRotX = 16.0f * w;
                }
            }
            case "inspect" -> {
                float t = (elapsedSec / animDurationSec) * 4.4f;
                float[] p = sampleVec3(INSPECT_T, INSPECT_POS, t);
                float[] r = sampleVec3(INSPECT_T, INSPECT_ROT, t);
                float[] l = sampleVec3(INSPECT_ARM_T, INSPECT_LEFT_POS, t);
                float[] ri = sampleVec3(INSPECT_ARM_T, INSPECT_RIGHT_POS, t);
                pose.rootPosX = p[0]; pose.rootPosY = p[1]; pose.rootPosZ = p[2];
                pose.rootRotX = r[0]; pose.rootRotY = r[1]; pose.rootRotZ = r[2];
                pose.leftAddX = l[0];   pose.leftAddY = l[1];   pose.leftAddZ = l[2];
                pose.rightAddX = ri[0]; pose.rightAddY = ri[1]; pose.rightAddZ = ri[2];
                // Chúc nhẹ cổ tay xuống dưới mép súng để phô diễn trọn thân súng và chảo thuốc
                float w = bellWeight(t, 0.0f, 0.55f, 3.70f, 4.40f);
                pose.leftAddRotX = -16.0f * w;
                pose.rightAddRotX = -18.0f * w;
            }
            case "shoot" -> {
                float t = (elapsedSec / animDurationSec) * 1.15f;
                float[] p = sampleVec3(SHOOT_T, SHOOT_POS, t);
                float[] r = sampleVec3(SHOOT_T, SHOOT_ROT, t);
                pose.rootPosX = p[0]; pose.rootPosY = p[1]; pose.rootPosZ = p[2];
                pose.rootRotX = r[0]; pose.rootRotY = r[1]; pose.rootRotZ = r[2];
                if (t < 0.35f) {
                    pose.rightAddRotX = -8.0f * (1.0f - t / 0.35f);
                }
            }
            case "aim_shoot" -> {
                float t = (elapsedSec / animDurationSec) * 1.0f;
                float[] p = sampleVec3(AIM_SHOOT_T, AIM_SHOOT_POS, t);
                float[] r = sampleVec3(AIM_SHOOT_T, AIM_SHOOT_ROT, t);
                pose.rootPosX = p[0]; pose.rootPosY = p[1]; pose.rootPosZ = p[2];
                pose.rootRotX = r[0]; pose.rootRotY = r[1]; pose.rootRotZ = r[2];
            }
            case "misfire" -> {
                float t = (elapsedSec / animDurationSec) * 0.9f;
                float[] p = sampleVec3(MISFIRE_T, MISFIRE_POS, t);
                float[] r = sampleVec3(MISFIRE_T, MISFIRE_ROT, t);
                pose.rootPosX = p[0]; pose.rootPosY = p[1]; pose.rootPosZ = p[2];
                pose.rootRotX = r[0]; pose.rootRotY = r[1]; pose.rootRotZ = r[2];
            }
            default -> activeAnim = "";
        }
        return pose;
    }

    private static float bellWeight(float t, float inStart, float inEnd, float outStart, float outEnd) {
        if (t <= inStart || t >= outEnd) {
            return 0.0f;
        }
        if (t < inEnd) {
            float u = (t - inStart) / (inEnd - inStart);
            return u * u * (3.0f - 2.0f * u);
        }
        if (t > outStart) {
            float u = (outEnd - t) / (outEnd - outStart);
            return u * u * (3.0f - 2.0f * u);
        }
        return 1.0f;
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
