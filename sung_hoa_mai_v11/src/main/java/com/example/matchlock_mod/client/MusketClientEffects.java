package com.example.matchlock_mod.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

public final class MusketClientEffects {
    private MusketClientEffects() {
    }

    public static void playSound(String soundId) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        ClientWorld world = client.world;
        if (player == null || world == null || soundId == null) {
            return;
        }

        SoundEvent event;
        float volume;
        float pitch;

        switch (soundId) {
            case "sung_hoa_mai:fire_boom" -> {
                event = SoundEvents.ENTITY_GENERIC_EXPLODE;
                volume = 0.8f;
                pitch = 1.45f;
            }
            case "sung_hoa_mai:pan_ignite" -> {
                event = SoundEvents.ITEM_FIRECHARGE_USE;
                volume = 0.45f;
                pitch = 1.6f;
            }
            case "sung_hoa_mai:pan_open" -> {
                event = SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN;
                volume = 0.35f;
                pitch = 1.9f;
            }
            case "sung_hoa_mai:pan_close" -> {
                event = SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE;
                volume = 0.35f;
                pitch = 1.9f;
            }
            case "sung_hoa_mai:reload_prime", "sung_hoa_mai:reload_pour" -> {
                event = SoundEvents.BLOCK_SAND_PLACE;
                volume = 0.45f;
                pitch = 1.3f;
            }
            case "sung_hoa_mai:ramrod_draw" -> {
                event = SoundEvents.ITEM_CROSSBOW_LOADING_START;
                volume = 0.55f;
                pitch = 1.15f;
            }
            case "sung_hoa_mai:ramrod_tamp" -> {
                event = SoundEvents.BLOCK_PISTON_EXTEND;
                volume = 0.45f;
                pitch = 1.4f;
            }
            case "sung_hoa_mai:ramrod_lock" -> {
                event = SoundEvents.ITEM_CROSSBOW_LOADING_END;
                volume = 0.7f;
                pitch = 1.2f;
            }
            case "sung_hoa_mai:misfire_tick" -> {
                event = SoundEvents.BLOCK_FIRE_EXTINGUISH;
                volume = 0.5f;
                pitch = 1.35f;
            }
            default -> {
                return;
            }
        }

        world.playSound(
            player.getX(), player.getY(), player.getZ(),
            event, SoundCategory.PLAYERS, volume, pitch, false
        );
    }

    public static void spawnParticle(String effectId, String locator) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        ClientWorld world = client.world;
        if (player == null || world == null || effectId == null) {
            return;
        }

        Vec3d look = player.getRotationVector().normalize();
        Vec3d right = look.crossProduct(new Vec3d(0.0, 1.0, 0.0));
        if (right.lengthSquared() < 1.0e-6) {
            right = Vec3d.fromPolar(0.0f, player.getYaw() + 90.0f);
        } else {
            right = right.normalize();
        }
        Vec3d up = right.crossProduct(look).normalize();

        Vec3d pos = player.getEyePos();
        if ("pan_flash".equals(locator) || "match_tip".equals(locator)) {
            pos = pos.add(look.multiply(0.55)).add(right.multiply(0.28)).add(up.multiply(-0.14));
        } else {
            pos = pos.add(look.multiply(1.15)).add(right.multiply(0.18)).add(up.multiply(-0.10));
        }

        switch (effectId) {
            case "sung_hoa_mai:muzzle_flash" -> {
                for (int i = 0; i < 4; i++) {
                    world.addParticle(ParticleTypes.FLAME, pos.x, pos.y, pos.z,
                        look.x * 0.08 + (world.random.nextDouble() - 0.5) * 0.04,
                        look.y * 0.08 + (world.random.nextDouble() - 0.5) * 0.04,
                        look.z * 0.08 + (world.random.nextDouble() - 0.5) * 0.04);
                }
            }
            case "sung_hoa_mai:muzzle_smoke" -> {
                for (int i = 0; i < 5; i++) {
                    world.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.x, pos.y, pos.z,
                        look.x * 0.03 + (world.random.nextDouble() - 0.5) * 0.03,
                        0.025 + world.random.nextDouble() * 0.02,
                        look.z * 0.03 + (world.random.nextDouble() - 0.5) * 0.03);
                }
            }
            case "sung_hoa_mai:pan_flash" -> {
                world.addParticle(ParticleTypes.SMALL_FLAME, pos.x, pos.y, pos.z, 0.0, 0.02, 0.0);
                world.addParticle(ParticleTypes.LAVA, pos.x, pos.y, pos.z, 0.0, 0.03, 0.0);
            }
            case "sung_hoa_mai:pan_smoke" -> {
                world.addParticle(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 0.0, 0.025, 0.0);
            }
            case "sung_hoa_mai:powder_puff" -> {
                world.addParticle(ParticleTypes.WHITE_ASH, pos.x, pos.y, pos.z, 0.0, 0.015, 0.0);
                world.addParticle(ParticleTypes.POOF, pos.x, pos.y, pos.z, 0.0, 0.01, 0.0);
            }
            case "sung_hoa_mai:match_ember" -> {
                world.addParticle(ParticleTypes.SMALL_FLAME, pos.x, pos.y, pos.z, 0.0, 0.01, 0.0);
            }
            case "sung_hoa_mai:wet_sizzle" -> {
                world.addParticle(ParticleTypes.CLOUD, pos.x, pos.y, pos.z, 0.0, 0.03, 0.0);
                world.addParticle(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 0.0, 0.02, 0.0);
            }
            default -> { }
        }
    }
}
