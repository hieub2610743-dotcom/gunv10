package com.example.matchlock_mod.config;

import com.example.matchlock_mod.MatchlockMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.MathHelper;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class MatchlockModConfig {
    public static final int CURRENT_CONFIG_VERSION = 2;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH =
        FabricLoader.getInstance().getConfigDir().resolve("matchlock_mod.json");

    private static MatchlockModConfig instance = new MatchlockModConfig();

    // Phiên bản cấu trúc file JSON (v11 IK = 2; tự nâng cấp bộ thông số tay cũ từ v9/v10)
    public int configVersion = CURRENT_CONFIG_VERSION;

    // --- Chiến đấu & Đạn ---
    public float bulletSpeed = 8.0f;          // x2 so với 4.0f ở v8
    public float bulletDamage = 20.0f;
    public int bulletMaxAgeTicks = 60;
    public float aimSpread = 0.15f;
    public float hipSpread = 0.50f;
    public float aimRecoilPitch = 1.2f;
    public float hipRecoilPitch = 2.0f;

    // --- Tay phụ, Nạp đạn & Thời tiết ---
    public boolean requireEmptyOffhand = true;
    public boolean disableOffhandTotem = true;
    public boolean disableOffhandUse = true;
    public int baseReloadTicks = 100;         // 5.00s khớp animation.sung_hoa_mai.reload
    public int minReloadTicks = 85;
    public int shotCooldownTicks = 10;
    public int misfireCooldownTicks = 18;
    public float rainMisfireChance = 0.45f;

    // --- Ngắm (ADS) & Đưa súng ra giữa khi Inspect ---
    public float aimFovMultiplier = 0.6667f;  // ~2/3 (zoom x1.5)
    public float adsOffsetX = -0.46625f;
    public float adsOffsetY = 0.17164f;
    public float adsOffsetZ = 0.33441f;
    public float inspectOffsetX = -0.46625f;  // đưa trục súng X=0 về đúng giữa màn hình
    public float inspectOffsetY = 0.22f;      // nâng súng vừa tầm mắt khi inspect
    public float inspectOffsetZ = -0.18f;     // lùi nhẹ để thấy trọn khẩu súng sau khi phóng to

    // --- Tỷ lệ súng & tinh chỉnh hệ IK 2 tay (v11) ---
    public float gunScale = 1.32f;            // phóng to súng +32% (hiệu dụng 0.99 so với 0.75 cũ)
    public float armWidthScale = 0.50f;       // làm thon bề ngang tay (tự bù gunScale để tay không phình)
    public float armLengthScale = 1.18f;      // hệ số kéo dài ống tay từ nắm súng về phía vai
    public float armFollowStrength = 1.0f;    // biên độ chuyển động tay trái khi nạp đạn (0=giữ tay nắm gốc)

    // Độ lệch tinh chỉnh tương đối quanh điểm nắm gốc (mặc định 0.0 = đúng tọa độ IK đã kiểm thử)
    public float leftArmX = 0.0f;
    public float leftArmY = 0.0f;
    public float leftArmZ = 0.0f;
    public float leftArmRotY = 0.0f;
    public float leftArmRotX = 0.0f;

    public float rightArmX = 0.0f;
    public float rightArmY = 0.0f;
    public float rightArmZ = 0.0f;
    public float rightArmRotY = 0.0f;
    public float rightArmRotX = 0.0f;

    public static MatchlockModConfig get() {
        return instance;
    }

    public static Path getConfigPath() {
        return CONFIG_PATH;
    }

    public MatchlockModConfig copy() {
        return GSON.fromJson(GSON.toJson(this), MatchlockModConfig.class);
    }

    private void resetArmFieldsToV11Defaults() {
        this.configVersion = CURRENT_CONFIG_VERSION;
        this.armWidthScale = 0.50f;
        this.armLengthScale = 1.18f;
        this.armFollowStrength = 1.0f;
        this.leftArmX = 0.0f;
        this.leftArmY = 0.0f;
        this.leftArmZ = 0.0f;
        this.leftArmRotX = 0.0f;
        this.leftArmRotY = 0.0f;
        this.rightArmX = 0.0f;
        this.rightArmY = 0.0f;
        this.rightArmZ = 0.0f;
        this.rightArmRotX = 0.0f;
        this.rightArmRotY = 0.0f;
    }

    public void sanitize() {
        this.bulletSpeed = MathHelper.clamp(this.bulletSpeed, 0.5f, 20.0f);
        this.bulletDamage = MathHelper.clamp(this.bulletDamage, 0.0f, 500.0f);
        this.bulletMaxAgeTicks = MathHelper.clamp(this.bulletMaxAgeTicks, 10, 400);
        this.aimSpread = MathHelper.clamp(this.aimSpread, 0.0f, 10.0f);
        this.hipSpread = MathHelper.clamp(this.hipSpread, 0.0f, 10.0f);
        this.aimRecoilPitch = MathHelper.clamp(this.aimRecoilPitch, 0.0f, 20.0f);
        this.hipRecoilPitch = MathHelper.clamp(this.hipRecoilPitch, 0.0f, 20.0f);

        this.baseReloadTicks = MathHelper.clamp(this.baseReloadTicks, 10, 400);
        this.minReloadTicks = MathHelper.clamp(this.minReloadTicks, 10, this.baseReloadTicks);
        this.shotCooldownTicks = MathHelper.clamp(this.shotCooldownTicks, 0, 200);
        this.misfireCooldownTicks = MathHelper.clamp(this.misfireCooldownTicks, 0, 200);
        this.rainMisfireChance = MathHelper.clamp(this.rainMisfireChance, 0.0f, 1.0f);

        this.aimFovMultiplier = MathHelper.clamp(this.aimFovMultiplier, 0.15f, 1.0f);
        this.adsOffsetX = MathHelper.clamp(this.adsOffsetX, -2.0f, 2.0f);
        this.adsOffsetY = MathHelper.clamp(this.adsOffsetY, -2.0f, 2.0f);
        this.adsOffsetZ = MathHelper.clamp(this.adsOffsetZ, -2.0f, 2.0f);
        this.inspectOffsetX = MathHelper.clamp(this.inspectOffsetX, -2.0f, 2.0f);
        this.inspectOffsetY = MathHelper.clamp(this.inspectOffsetY, -2.0f, 2.0f);
        this.inspectOffsetZ = MathHelper.clamp(this.inspectOffsetZ, -2.0f, 2.0f);

        this.gunScale = MathHelper.clamp(this.gunScale, 0.5f, 2.0f);
        this.armWidthScale = MathHelper.clamp(this.armWidthScale, 0.25f, 1.5f);
        this.armLengthScale = MathHelper.clamp(this.armLengthScale, 0.50f, 1.8f);
        this.armFollowStrength = MathHelper.clamp(this.armFollowStrength, 0.0f, 2.0f);
        this.leftArmX = MathHelper.clamp(this.leftArmX, -1.0f, 1.0f);
        this.leftArmY = MathHelper.clamp(this.leftArmY, -1.0f, 1.0f);
        this.leftArmZ = MathHelper.clamp(this.leftArmZ, -1.0f, 1.0f);
        this.leftArmRotX = MathHelper.clamp(this.leftArmRotX, -180.0f, 180.0f);
        this.leftArmRotY = MathHelper.clamp(this.leftArmRotY, -180.0f, 180.0f);

        this.rightArmX = MathHelper.clamp(this.rightArmX, -1.0f, 1.0f);
        this.rightArmY = MathHelper.clamp(this.rightArmY, -1.0f, 1.0f);
        this.rightArmZ = MathHelper.clamp(this.rightArmZ, -1.0f, 1.0f);
        this.rightArmRotX = MathHelper.clamp(this.rightArmRotX, -180.0f, 180.0f);
        this.rightArmRotY = MathHelper.clamp(this.rightArmRotY, -180.0f, 180.0f);
    }

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH, StandardCharsets.UTF_8)) {
                MatchlockModConfig loaded = GSON.fromJson(reader, MatchlockModConfig.class);
                if (loaded != null) {
                    boolean migrated = false;
                    if (loaded.configVersion < CURRENT_CONFIG_VERSION) {
                        // Nâng cấp từ config v9/v10: đặt lại thông số tay sang nghĩa offset IK tương đối,
                        // vẫn giữ nguyên đạn, sát thương, mưa, thời gian nạp, ADS/Inspect và gunScale.
                        loaded.resetArmFieldsToV11Defaults();
                        migrated = true;
                    }
                    loaded.sanitize();
                    instance = loaded;
                    if (migrated) {
                        save();
                    }
                    return;
                }
            } catch (Exception ignored) {
                // Giữ mặc định và ghi lại file sạch nếu JSON lỗi
            }
        }
        instance = new MatchlockModConfig();
        save();
    }

    public static void save() {
        instance.configVersion = CURRENT_CONFIG_VERSION;
        instance.sanitize();
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException ignored) {
        }
    }

    public static void setAndSave(MatchlockModConfig updated) {
        updated.configVersion = CURRENT_CONFIG_VERSION;
        updated.sanitize();
        instance = updated;
        save();
    }

    public static void setFromSync(MatchlockModConfig updated) {
        if (updated.configVersion < CURRENT_CONFIG_VERSION) {
            updated.resetArmFieldsToV11Defaults();
        }
        updated.sanitize();
        instance = updated;
    }

    public PacketByteBuf writeToPacket(PacketByteBuf buf) {
        buf.writeString(GSON.toJson(this), 16384);
        return buf;
    }

    public static MatchlockModConfig fromPacket(PacketByteBuf buf) {
        try {
            String json = buf.readString(16384);
            MatchlockModConfig cfg = GSON.fromJson(json, MatchlockModConfig.class);
            if (cfg != null) {
                if (cfg.configVersion < CURRENT_CONFIG_VERSION) {
                    cfg.resetArmFieldsToV11Defaults();
                }
                cfg.sanitize();
                return cfg;
            }
        } catch (Exception ignored) {
        }
        return new MatchlockModConfig();
    }

    public static void sendToPlayer(ServerPlayerEntity player) {
        PacketByteBuf buf = instance.writeToPacket(PacketByteBufs.create());
        ServerPlayNetworking.send(player, MatchlockMod.CONFIG_SYNC_PACKET_ID, buf);
    }

    public static void broadcastToAll(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            sendToPlayer(player);
        }
    }
}
