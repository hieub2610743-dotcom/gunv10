package com.example.matchlock_mod;

import com.example.matchlock_mod.config.MatchlockModConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.FlyingItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.GeckoLib;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class MatchlockMod implements ModInitializer {
    public static final String MOD_ID = "matchlock_mod";
    public static final String LOADED_NBT_KEY = "Loaded";
    public static final String RELOADING_NBT_KEY = "Reloading";

    // C2S packets
    public static final Identifier AIM_PACKET_ID = new Identifier(MOD_ID, "aim_state");
    public static final Identifier RELOAD_PACKET_ID = new Identifier(MOD_ID, "reload");
    public static final Identifier SHOOT_PACKET_ID = new Identifier(MOD_ID, "shoot");
    public static final Identifier INSPECT_PACKET_ID = new Identifier(MOD_ID, "inspect");

    // C2S extra packets
    public static final Identifier CONFIG_UPDATE_PACKET_ID = new Identifier(MOD_ID, "config_update");

    // S2C packets
    public static final Identifier RECOIL_PACKET_ID = new Identifier(MOD_ID, "recoil");
    public static final Identifier CLEAR_AIM_PACKET_ID = new Identifier(MOD_ID, "clear_aim");
    public static final Identifier SYNC_ANIM_PACKET_ID = new Identifier(MOD_ID, "sync_anim");
    public static final Identifier CONFIG_SYNC_PACKET_ID = new Identifier(MOD_ID, "config_sync");

    public static final Item COPPER_AMMO_ITEM = Registry.register(
        Registries.ITEM,
        new Identifier(MOD_ID, "copper_ammo"),
        new Item(new Item.Settings())
    );

    public static final Item MATCHLOCK_MUSKET = Registry.register(
        Registries.ITEM,
        new Identifier(MOD_ID, "matchlock_musket"),
        new MatchlockMusketItem(new Item.Settings()
            .maxCount(1)
            .maxDamage(250)
        )
    );

    public static final EntityType<CopperAmmoEntity> COPPER_AMMO = Registry.register(
        Registries.ENTITY_TYPE,
        new Identifier(MOD_ID, "copper_ammo"),
        FabricEntityTypeBuilder.<CopperAmmoEntity>create(SpawnGroup.MISC, CopperAmmoEntity::new)
            .dimensions(EntityDimensions.fixed(0.25f, 0.25f))
            .trackRangeChunks(8)
            .trackedUpdateRate(1)
            .build()
    );

    public static boolean isHoldingMusket(PlayerEntity player) {
        return player.getMainHandStack().isOf(MATCHLOCK_MUSKET)
            || player.getOffHandStack().isOf(MATCHLOCK_MUSKET);
    }

    // Súng ở tay chính; mặc định bắt buộc tay phụ trống hoàn toàn (chỉnh được trong config)
    public static boolean isHandsReadyForMusket(PlayerEntity player) {
        if (!player.getMainHandStack().isOf(MATCHLOCK_MUSKET)) {
            return false;
        }
        return !MatchlockModConfig.get().requireEmptyOffhand || player.getOffHandStack().isEmpty();
    }

    @Override
    public void onInitialize() {
        GeckoLib.initialize();
        MatchlockModConfig.load();

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            entries.add(MATCHLOCK_MUSKET);
            entries.add(COPPER_AMMO_ITEM);
        });

        // Chặn đánh tay, đập block, đặt block và tương tác khi đang cầm súng (cả server & client)
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) ->
            isHoldingMusket(player) ? ActionResult.FAIL : ActionResult.PASS
        );
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) ->
            isHoldingMusket(player) ? ActionResult.FAIL : ActionResult.PASS
        );
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) ->
            isHoldingMusket(player) ? ActionResult.FAIL : ActionResult.PASS
        );
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) ->
            isHoldingMusket(player) ? ActionResult.FAIL : ActionResult.PASS
        );
        UseItemCallback.EVENT.register((player, world, hand) ->
            isHoldingMusket(player)
                ? TypedActionResult.fail(player.getStackInHand(hand))
                : TypedActionResult.pass(ItemStack.EMPTY)
        );

        ServerPlayNetworking.registerGlobalReceiver(AIM_PACKET_ID, (server, player, handler, buf, sender) -> {
            boolean aiming = buf.readBoolean();
            server.execute(() -> MatchlockMusketItem.setPlayerAiming(player, aiming));
        });

        ServerPlayNetworking.registerGlobalReceiver(RELOAD_PACKET_ID, (server, player, handler, buf, sender) -> {
            server.execute(() -> MatchlockMusketItem.startReload(player));
        });

        ServerPlayNetworking.registerGlobalReceiver(SHOOT_PACKET_ID, (server, player, handler, buf, sender) -> {
            server.execute(() -> MatchlockMusketItem.tryShoot(player));
        });

        ServerPlayNetworking.registerGlobalReceiver(INSPECT_PACKET_ID, (server, player, handler, buf, sender) -> {
            server.execute(() -> MatchlockMusketItem.triggerInspect(player));
        });

        ServerTickEvents.END_SERVER_TICK.register(MatchlockMusketItem::tickReloads);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
            MatchlockModConfig.sendToPlayer(handler.player)
        );

        ServerPlayNetworking.registerGlobalReceiver(CONFIG_UPDATE_PACKET_ID, (server, player, handler, buf, sender) -> {
            MatchlockModConfig incoming = MatchlockModConfig.fromPacket(buf);
            server.execute(() -> {
                if (server.isSingleplayer() || player.hasPermissionLevel(2)) {
                    MatchlockModConfig.setAndSave(incoming);
                    MatchlockModConfig.broadcastToAll(server);
                } else {
                    MatchlockModConfig.sendToPlayer(player);
                    player.sendMessage(
                        Text.literal("Cần quyền OP (level 2) để đổi thông số máy chủ!").formatted(Formatting.RED),
                        true
                    );
                }
            });
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
            MatchlockMusketItem.cleanupPlayer(handler.player)
        );
    }

    public static class CopperAmmoEntity extends PersistentProjectileEntity implements FlyingItemEntity {
        private float bulletDamage = MatchlockModConfig.get().bulletDamage;
        private int pierceLevel = 0;
        private final Set<Integer> piercedEntities = new HashSet<>();
        private Vec3d fixedVelocity = Vec3d.ZERO;

        public CopperAmmoEntity(EntityType<? extends CopperAmmoEntity> type, World world) {
            super(type, world);
            this.pickupType = PickupPermission.DISALLOWED;
            this.setNoGravity(true);
        }

        public CopperAmmoEntity(World world, LivingEntity owner, float damage, int pierceLevel) {
            super(COPPER_AMMO, owner, world);
            this.pickupType = PickupPermission.DISALLOWED;
            this.bulletDamage = damage;
            this.pierceLevel = Math.max(0, pierceLevel);
            this.setPierceLevel((byte) Math.min(Byte.MAX_VALUE, this.pierceLevel));
            this.setNoGravity(true);
        }

        @Override
        public ItemStack getStack() {
            return new ItemStack(COPPER_AMMO_ITEM);
        }

        @Override
        protected ItemStack asItemStack() {
            return new ItemStack(COPPER_AMMO_ITEM);
        }

        @Override
        public byte getPierceLevel() {
            return (byte) Math.min(Byte.MAX_VALUE, this.pierceLevel);
        }

        @Override
        protected boolean canHit(Entity entity) {
            return super.canHit(entity) && !this.piercedEntities.contains(entity.getId());
        }

        @Override
        public void setVelocity(Vec3d velocity) {
            super.setVelocity(velocity);
            this.fixedVelocity = velocity;
        }

        @Override
        public void tick() {
            Vec3d prevVel = this.fixedVelocity.lengthSquared() > 0 ? this.fixedVelocity : this.getVelocity();
            super.tick();
            if (!this.isRemoved() && !this.inGround && prevVel.lengthSquared() > 0) {
                this.setVelocity(prevVel);
            }
            if (this.age >= MatchlockModConfig.get().bulletMaxAgeTicks) {
                this.discard();
            }
        }

        @Override
        protected void onEntityHit(EntityHitResult entityHitResult) {
            Entity target = entityHitResult.getEntity();
            if (this.piercedEntities.contains(target.getId())) {
                return;
            }
            this.piercedEntities.add(target.getId());
            if (!this.getWorld().isClient) {
                Entity owner = this.getOwner();
                DamageSource source = this.getDamageSources().arrow(this, owner != null ? owner : this);
                if (target.damage(source, this.bulletDamage)) {
                    this.playSound(SoundEvents.BLOCK_COPPER_HIT, 0.8f, 1.4f);
                }
                if (this.piercedEntities.size() > this.pierceLevel) {
                    this.discard();
                }
            }
        }

        @Override
        protected void onBlockHit(BlockHitResult blockHitResult) {
            if (!this.getWorld().isClient) {
                this.playSound(SoundEvents.BLOCK_COPPER_HIT, 0.6f, 1.1f);
                this.discard();
            }
        }

        @Override
        public void writeCustomDataToNbt(NbtCompound nbt) {
            super.writeCustomDataToNbt(nbt);
            nbt.putFloat("BulletDamage", this.bulletDamage);
            nbt.putInt("PierceLevel", this.pierceLevel);
            nbt.putDouble("VelX", this.fixedVelocity.x);
            nbt.putDouble("VelY", this.fixedVelocity.y);
            nbt.putDouble("VelZ", this.fixedVelocity.z);
        }

        @Override
        public void readCustomDataFromNbt(NbtCompound nbt) {
            super.readCustomDataFromNbt(nbt);
            if (nbt.contains("BulletDamage")) {
                this.bulletDamage = nbt.getFloat("BulletDamage");
            }
            if (nbt.contains("PierceLevel")) {
                this.pierceLevel = Math.max(0, nbt.getInt("PierceLevel"));
                this.setPierceLevel((byte) Math.min(Byte.MAX_VALUE, this.pierceLevel));
            }
            if (nbt.contains("VelX") && nbt.contains("VelY") && nbt.contains("VelZ")) {
                this.fixedVelocity = new Vec3d(
                    nbt.getDouble("VelX"),
                    nbt.getDouble("VelY"),
                    nbt.getDouble("VelZ")
                );
            }
        }
    }

    public static class MatchlockMusketItem extends Item implements GeoItem {
        public static final String CONTROLLER_NAME = "musket_controller";

        private static final RawAnimation ANIM_RELOAD =
            RawAnimation.begin().thenPlay("animation.sung_hoa_mai.reload");
        private static final RawAnimation ANIM_SHOOT =
            RawAnimation.begin().thenPlay("animation.sung_hoa_mai.shoot");
        private static final RawAnimation ANIM_MISFIRE =
            RawAnimation.begin().thenPlay("animation.sung_hoa_mai.misfire");
        private static final RawAnimation ANIM_AIM =
            RawAnimation.begin().thenPlayAndHold("animation.sung_hoa_mai.aim");
        private static final RawAnimation ANIM_AIM_SHOOT =
            RawAnimation.begin().thenPlayAndHold("animation.sung_hoa_mai.aim_shoot");
        private static final RawAnimation ANIM_INSPECT =
            RawAnimation.begin().thenPlay("animation.sung_hoa_mai.inspect");
        private static final RawAnimation ANIM_RESET =
            RawAnimation.begin().thenPlay("animation.sung_hoa_mai.reset");

        // Toàn bộ thông số (tốc độ đạn 8.0f, sát thương, thời gian nạp, hồi chiêu...) đọc từ MatchlockModConfig

        private static final Set<UUID> AIMING_PLAYERS = new HashSet<>();
        private static final Map<UUID, Long> ACTIVE_AIM_ANIM_ID = new HashMap<>();
        private static final Map<UUID, ReloadState> ACTIVE_RELOADS = new HashMap<>();

        // Callback chỉ client gán trong MatchlockModClient để an toàn cho dedicated server
        public static Consumer<Consumer<Object>> clientRendererFactory = c -> {};
        public static Consumer<String> clientSoundHandler = s -> {};
        public static BiConsumer<String, String> clientParticleHandler = (e, l) -> {};

        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
        private final Supplier<Object> renderProvider = GeoItem.makeRenderer(this);

        private static final class ReloadState {
            final int slot;
            final int totalTicks;
            final long animId;
            final ItemStack stackRef;
            int elapsedTicks;

            ReloadState(int slot, int totalTicks, long animId, ItemStack stackRef) {
                this.slot = slot;
                this.totalTicks = totalTicks;
                this.animId = animId;
                this.stackRef = stackRef;
                this.elapsedTicks = 0;
            }
        }

        public MatchlockMusketItem(Settings settings) {
            super(settings);
            SingletonGeoAnimatable.registerSyncedAnimatable(this);
        }

        @Override
        public void createRenderer(Consumer<Object> consumer) {
            clientRendererFactory.accept(consumer);
        }

        @Override
        public Supplier<Object> getRenderProvider() {
            return this.renderProvider;
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            AnimationController<MatchlockMusketItem> controller =
                new AnimationController<>(this, CONTROLLER_NAME, 2, state -> PlayState.STOP)
                    .triggerableAnim("reload", ANIM_RELOAD)
                    .triggerableAnim("shoot", ANIM_SHOOT)
                    .triggerableAnim("misfire", ANIM_MISFIRE)
                    .triggerableAnim("aim", ANIM_AIM)
                    .triggerableAnim("aim_shoot", ANIM_AIM_SHOOT)
                    .triggerableAnim("inspect", ANIM_INSPECT)
                    .triggerableAnim("reset", ANIM_RESET)
                    .setSoundKeyframeHandler(event ->
                        clientSoundHandler.accept(event.getKeyframeData().getSound())
                    )
                    .setParticleKeyframeHandler(event ->
                        clientParticleHandler.accept(
                            event.getKeyframeData().getEffect(),
                            event.getKeyframeData().getLocator()
                        )
                    );
            controllers.add(controller);
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return this.cache;
        }

        @Override
        public boolean allowNbtUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
            return false;
        }

        public static boolean isLoaded(ItemStack stack) {
            return stack.hasNbt() && stack.getNbt().getBoolean(LOADED_NBT_KEY);
        }

        public static void setLoaded(ItemStack stack, boolean loaded) {
            stack.getOrCreateNbt().putBoolean(LOADED_NBT_KEY, loaded);
        }

        public static boolean isReloading(ItemStack stack) {
            return stack.hasNbt() && stack.getNbt().getBoolean(RELOADING_NBT_KEY);
        }

        public static void setReloading(ItemStack stack, boolean reloading) {
            if (reloading) {
                stack.getOrCreateNbt().putBoolean(RELOADING_NBT_KEY, true);
            } else if (stack.hasNbt()) {
                stack.getNbt().remove(RELOADING_NBT_KEY);
            }
        }

        public static boolean isPlayerAiming(PlayerEntity player) {
            return AIMING_PLAYERS.contains(player.getUuid());
        }

        public static void cleanupPlayer(ServerPlayerEntity player) {
            UUID uuid = player.getUuid();
            AIMING_PLAYERS.remove(uuid);
            ACTIVE_AIM_ANIM_ID.remove(uuid);
            ReloadState state = ACTIVE_RELOADS.remove(uuid);
            if (state != null) {
                setReloading(state.stackRef, false);
            }
        }

        private static void syncAnim(ServerPlayerEntity player, String animName, float durationSec) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeString(animName, 32);
            buf.writeFloat(durationSec);
            ServerPlayNetworking.send(player, SYNC_ANIM_PACKET_ID, buf);
        }

        private static void stopAimInternal(ServerPlayerEntity player, boolean notifyClient, boolean resetAnim) {
            UUID uuid = player.getUuid();
            boolean wasAiming = AIMING_PLAYERS.remove(uuid);
            Long prevAnimId = ACTIVE_AIM_ANIM_ID.remove(uuid);
            if (resetAnim && prevAnimId != null && player.getWorld() instanceof ServerWorld) {
                ((MatchlockMusketItem) MATCHLOCK_MUSKET).triggerAnim(
                    player, prevAnimId, CONTROLLER_NAME, "reset"
                );
                if (wasAiming) {
                    syncAnim(player, "reset", 0.1f);
                }
            }
            if (notifyClient && wasAiming) {
                ServerPlayNetworking.send(player, CLEAR_AIM_PACKET_ID, PacketByteBufs.create());
            }
        }

        private static void sendHandWarning(ServerPlayerEntity player) {
            if (player.getOffHandStack().isOf(MATCHLOCK_MUSKET) && !player.getMainHandStack().isOf(MATCHLOCK_MUSKET)) {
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

        public static void setPlayerAiming(ServerPlayerEntity player, boolean aiming) {
            if (!(player.getWorld() instanceof ServerWorld serverWorld)) {
                return;
            }
            ItemStack main = player.getMainHandStack();
            if (aiming) {
                if (!isHandsReadyForMusket(player)) {
                    stopAimInternal(player, true, true);
                    return;
                }
                if (ACTIVE_RELOADS.containsKey(player.getUuid())) {
                    stopAimInternal(player, true, false);
                    return;
                }
                long animId = GeoItem.getOrAssignId(main, serverWorld);
                AIMING_PLAYERS.add(player.getUuid());
                ACTIVE_AIM_ANIM_ID.put(player.getUuid(), animId);
                MatchlockMusketItem musket = (MatchlockMusketItem) main.getItem();
                musket.triggerAnim(player, animId, CONTROLLER_NAME, "aim");
                syncAnim(player, "reset", 0.1f);
            } else {
                stopAimInternal(player, false, true);
            }
        }

        public static void startReload(ServerPlayerEntity player) {
            if (!(player.getWorld() instanceof ServerWorld serverWorld)) {
                return;
            }
            if (!isHandsReadyForMusket(player)) {
                sendHandWarning(player);
                return;
            }
            ItemStack stack = player.getMainHandStack();
            if (isLoaded(stack)) {
                player.sendMessage(
                    Text.literal("Súng đã nạp đạn sẵn!").formatted(Formatting.YELLOW),
                    true
                );
                return;
            }
            if (ACTIVE_RELOADS.containsKey(player.getUuid())) {
                return;
            }
            if (!player.getAbilities().creativeMode && !hasAmmo(player)) {
                player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.PLAYERS, 0.6f, 1.4f);
                player.sendMessage(
                    Text.literal("Hết đạn Copper Ammo!").formatted(Formatting.RED),
                    true
                );
                return;
            }

            // Hủy ngắm trước khi phát animation nạp đạn
            stopAimInternal(player, true, false);

            long animId = GeoItem.getOrAssignId(stack, serverWorld);
            int totalTicks = getReloadTicks(stack);
            int slot = player.getInventory().selectedSlot;

            setReloading(stack, true);
            ACTIVE_RELOADS.put(player.getUuid(), new ReloadState(slot, totalTicks, animId, stack));
            ((MatchlockMusketItem) stack.getItem()).triggerAnim(player, animId, CONTROLLER_NAME, "reload");
            syncAnim(player, "reload", totalTicks / 20.0f);
            player.sendMessage(Text.literal("Đang nạp đạn... 0%").formatted(Formatting.GRAY), true);
        }

        public static void tickReloads(MinecraftServer server) {
            if (ACTIVE_RELOADS.isEmpty()) {
                return;
            }
            List<UUID> uuids = new ArrayList<>(ACTIVE_RELOADS.keySet());
            for (UUID uuid : uuids) {
                ReloadState state = ACTIVE_RELOADS.get(uuid);
                if (state == null) {
                    continue;
                }
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(uuid);
                if (player == null || !player.isAlive()) {
                    setReloading(state.stackRef, false);
                    ACTIVE_RELOADS.remove(uuid);
                    continue;
                }

                ItemStack current = player.getMainHandStack();
                boolean stillValid = isHandsReadyForMusket(player)
                    && player.getInventory().selectedSlot == state.slot
                    && current == state.stackRef
                    && !isLoaded(current);

                if (!stillValid) {
                    setReloading(state.stackRef, false);
                    if (player.getWorld() instanceof ServerWorld) {
                        ((MatchlockMusketItem) MATCHLOCK_MUSKET).triggerAnim(
                            player, state.animId, CONTROLLER_NAME, "reset"
                        );
                        syncAnim(player, "reset", 0.1f);
                    }
                    player.sendMessage(Text.literal("Đã hủy nạp đạn").formatted(Formatting.GRAY), true);
                    ACTIVE_RELOADS.remove(uuid);
                    continue;
                }

                state.elapsedTicks++;
                if (state.elapsedTicks >= state.totalTicks) {
                    // Tham khảo cơ chế nỏ: chỉ tiêu tốn đạn Copper Ammo khi nạp XONG
                    boolean consumed = player.getAbilities().creativeMode || consumeOneAmmo(player);
                    setReloading(current, false);
                    ACTIVE_RELOADS.remove(uuid);

                    if (consumed) {
                        setLoaded(current, true);
                        player.sendMessage(
                            Text.literal("Đã nạp đạn! (Chuột phải ngắm · Chuột trái bắn)").formatted(Formatting.GOLD),
                            true
                        );
                    } else {
                        player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.PLAYERS, 0.6f, 1.4f);
                        player.sendMessage(
                            Text.literal("Hết đạn Copper Ammo!").formatted(Formatting.RED),
                            true
                        );
                    }
                } else if (state.elapsedTicks % 5 == 0) {
                    int pct = Math.min(99, (state.elapsedTicks * 100) / state.totalTicks);
                    player.sendMessage(
                        Text.literal("Đang nạp đạn... " + pct + "%").formatted(Formatting.GRAY),
                        true
                    );
                }
            }
        }

        public static void tryShoot(ServerPlayerEntity player) {
            if (!(player.getWorld() instanceof ServerWorld serverWorld)) {
                return;
            }
            if (!isHandsReadyForMusket(player)) {
                sendHandWarning(player);
                return;
            }
            ItemStack stack = player.getMainHandStack();
            MatchlockMusketItem musket = (MatchlockMusketItem) stack.getItem();

            if (ACTIVE_RELOADS.containsKey(player.getUuid())) {
                return;
            }
            if (player.getItemCooldownManager().isCoolingDown(musket)) {
                return;
            }
            if (!isLoaded(stack)) {
                player.getWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.PLAYERS, 0.6f, 1.4f);
                if (!player.getAbilities().creativeMode && !hasAmmo(player)) {
                    player.sendMessage(Text.literal("Hết đạn Copper Ammo!").formatted(Formatting.RED), true);
                } else {
                    player.sendMessage(Text.literal("Chưa nạp đạn! Nhấn R để nạp").formatted(Formatting.YELLOW), true);
                }
                return;
            }

            boolean underwater = player.isSubmergedInWater();
            boolean inRain = !underwater && player.getWorld().hasRain(player.getBlockPos().up());
            MatchlockModConfig cfg = MatchlockModConfig.get();
            if (underwater || (inRain && player.getWorld().getRandom().nextFloat() < cfg.rainMisfireChance)) {
                stopAimInternal(player, true, false);
                musket.triggerAnim(player, GeoItem.getOrAssignId(stack, serverWorld), CONTROLLER_NAME, "misfire");
                syncAnim(player, "misfire", 0.9f);
                player.getItemCooldownManager().set(musket, cfg.misfireCooldownTicks);
                player.sendMessage(Text.literal("Thuốc súng bị ướt — xịt đạn!").formatted(Formatting.AQUA), true);
                return;
            }

            musket.fireMusket(player.getWorld(), serverWorld, player, Hand.MAIN_HAND, stack);
        }

        public static void triggerInspect(ServerPlayerEntity player) {
            if (!(player.getWorld() instanceof ServerWorld serverWorld)) {
                return;
            }
            if (!isHandsReadyForMusket(player)) {
                sendHandWarning(player);
                return;
            }
            if (ACTIVE_RELOADS.containsKey(player.getUuid()) || isPlayerAiming(player)) {
                return;
            }
            ItemStack stack = player.getMainHandStack();
            ((MatchlockMusketItem) stack.getItem()).triggerAnim(
                player, GeoItem.getOrAssignId(stack, serverWorld), CONTROLLER_NAME, "inspect"
            );
            syncAnim(player, "inspect", 4.4f);
        }

        private static int getReloadTicks(ItemStack stack) {
            MatchlockModConfig cfg = MatchlockModConfig.get();
            int quickCharge = EnchantmentHelper.getLevel(Enchantments.QUICK_CHARGE, stack);
            return Math.max(cfg.minReloadTicks, cfg.baseReloadTicks - (quickCharge * 5));
        }

        private static float getShotDamage(ItemStack stack) {
            float baseDamage = MatchlockModConfig.get().bulletDamage;
            int power = EnchantmentHelper.getLevel(Enchantments.POWER, stack);
            if (power <= 0) {
                return baseDamage;
            }
            return baseDamage * (1.0f + 0.25f * (power + 1));
        }

        @Override
        public int getEnchantability() {
            return 14;
        }

        @Override
        public boolean canRepair(ItemStack stack, ItemStack ingredient) {
            return ingredient.isOf(Items.IRON_INGOT);
        }

        @Override
        public UseAction getUseAction(ItemStack stack) {
            return UseAction.NONE;
        }

        @Override
        public int getMaxUseTime(ItemStack stack) {
            return 0;
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            // Chuột phải đã dùng để ngắm qua gói mạng & chặn đặt block
            return TypedActionResult.fail(user.getStackInHand(hand));
        }

        @Override
        public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
            if (world.isClient || !(entity instanceof ServerPlayerEntity player)) {
                return;
            }
            // Dọn cờ Reloading mồ côi nếu không còn tiến trình nạp hợp lệ
            if (isReloading(stack)) {
                ReloadState state = ACTIVE_RELOADS.get(player.getUuid());
                if (state == null || state.stackRef != stack || !selected || !isHandsReadyForMusket(player)) {
                    setReloading(stack, false);
                }
            }
            if (selected && MatchlockModConfig.get().disableOffhandUse
                && player.isUsingItem() && player.getActiveHand() == Hand.OFF_HAND) {
                player.stopUsingItem();
            }
            if (isPlayerAiming(player) && !isHandsReadyForMusket(player)) {
                stopAimInternal(player, true, true);
            }
        }

        private void fireMusket(World world, ServerWorld serverWorld, ServerPlayerEntity user, Hand hand, ItemStack stack) {
            Vec3d look = user.getRotationVector();
            boolean aiming = isPlayerAiming(user);
            long animId = GeoItem.getOrAssignId(stack, serverWorld);
            String animName = aiming ? "aim_shoot" : "shoot";
            if (aiming) {
                ACTIVE_AIM_ANIM_ID.put(user.getUuid(), animId);
            }
            MatchlockModConfig cfg = MatchlockModConfig.get();
            triggerAnim(user, animId, CONTROLLER_NAME, animName);
            syncAnim(user, animName, aiming ? 1.0f : 1.15f);

            float damage = getShotDamage(stack);
            int pierceLevel = EnchantmentHelper.getLevel(Enchantments.PIERCING, stack);
            CopperAmmoEntity ammo = new CopperAmmoEntity(world, user, damage, pierceLevel);
            ammo.setPosition(
                user.getX() + look.x * 0.6,
                user.getEyeY() - 0.1 + look.y * 0.6,
                user.getZ() + look.z * 0.6
            );
            float spread = aiming ? cfg.aimSpread : cfg.hipSpread;
            ammo.setVelocity(user, user.getPitch(), user.getYaw(), 0.0f, cfg.bulletSpeed, spread);
            world.spawnEntity(ammo);

            PacketByteBuf recoilBuf = PacketByteBufs.create();
            recoilBuf.writeFloat(aiming ? cfg.aimRecoilPitch : cfg.hipRecoilPitch);
            ServerPlayNetworking.send(user, RECOIL_PACKET_ID, recoilBuf);

            stack.damage(1, user, p -> p.sendToolBreakStatus(hand));
            setLoaded(stack, false);
            user.getItemCooldownManager().set(this, cfg.shotCooldownTicks);
        }

        private static boolean hasAmmo(PlayerEntity player) {
            return !findAmmo(player).isEmpty();
        }

        private static boolean consumeOneAmmo(PlayerEntity player) {
            ItemStack ammo = findAmmo(player);
            if (ammo.isEmpty()) {
                return false;
            }
            ammo.decrement(1);
            return true;
        }

        private static ItemStack findAmmo(PlayerEntity player) {
            // Quét kho đồ (không dùng tay phụ vì tay phụ phải để trống khi dùng súng)
            for (int i = 0; i < player.getInventory().main.size(); i++) {
                ItemStack s = player.getInventory().main.get(i);
                if (s.isOf(COPPER_AMMO_ITEM)) {
                    return s;
                }
            }
            return ItemStack.EMPTY;
        }

        @Override
        public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
            if (isReloading(stack)) {
                tooltip.add(Text.literal("Trạng thái: Đang nạp đạn...").formatted(Formatting.YELLOW));
            } else if (isLoaded(stack)) {
                tooltip.add(Text.literal("Trạng thái: Đã nạp đạn").formatted(Formatting.GOLD));
            } else {
                tooltip.add(Text.literal("Trạng thái: Chưa nạp đạn (Nhấn R để nạp)").formatted(Formatting.GRAY));
            }
            tooltip.add(Text.literal("Đạn: Copper Ammo | Tay phụ phải để trống").formatted(Formatting.DARK_GRAY));
        }
    }
}
