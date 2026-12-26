package com.example.matchlock_mod.client;

import com.example.matchlock_mod.MatchlockMod;
import com.example.matchlock_mod.config.MatchlockModConfig;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class MatchlockConfigScreen extends Screen {
    private final Screen parent;
    private MatchlockModConfig draft;
    private int currentTab = 0; // 0: Đạn & Bắn, 1: Tay phụ & Nạp, 2: Ngắm & Inspect, 3: Vị trí 2 Tay
    private final List<LabelItem> labels = new ArrayList<>();
    private final List<Runnable> pendingParsers = new ArrayList<>();

    private record LabelItem(String text, int x, int y) {}

    public MatchlockConfigScreen(Screen parent) {
        super(Text.literal("Cấu hình Súng Hỏa Mai (Matchlock Mod)"));
        this.parent = parent;
        this.draft = MatchlockModConfig.get().copy();
    }

    @Override
    protected void init() {
        this.labels.clear();
        this.pendingParsers.clear();

        int cx = this.width / 2;

        // 4 tab gọn (tổng rộng 388 px, vừa cả màn hình 854x480 GUI scale 2)
        String[] tabNames = {"Đạn & Bắn", "Tay phụ & Nạp", "Ngắm & Inspect", "Vị trí 2 Tay"};
        int tabW = 94;
        int tabGap = 4;
        int startTabX = cx - (tabW * 4 + tabGap * 3) / 2;
        for (int i = 0; i < 4; i++) {
            final int tabIdx = i;
            String title = (currentTab == i) ? ("[" + tabNames[i] + "]") : tabNames[i];
            this.addDrawableChild(ButtonWidget.builder(Text.literal(title), b -> switchTab(tabIdx))
                .dimensions(startTabX + i * (tabW + tabGap), 24, tabW, 18).build());
        }

        int y = 49;
        int stepY = 19;

        if (currentTab == 0) {
            addFloatRow("Tốc độ đạn bay (v8: 4.0 | v9: 8.0)", y, 0.5f,
                () -> draft.bulletSpeed, v -> draft.bulletSpeed = v); y += stepY;
            addFloatRow("Sát thương gốc mỗi viên", y, 1.0f,
                () -> draft.bulletDamage, v -> draft.bulletDamage = v); y += stepY;
            addIntRow("Thời gian tồn tại đạn (tick)", y, 5,
                () -> draft.bulletMaxAgeTicks, v -> draft.bulletMaxAgeTicks = v); y += stepY;
            addFloatRow("Độ lệch khi ngắm (ADS)", y, 0.05f,
                () -> draft.aimSpread, v -> draft.aimSpread = v); y += stepY;
            addFloatRow("Độ lệch bắn hông", y, 0.05f,
                () -> draft.hipSpread, v -> draft.hipSpread = v); y += stepY;
            addFloatRow("Độ giật dọc khi ngắm", y, 0.1f,
                () -> draft.aimRecoilPitch, v -> draft.aimRecoilPitch = v); y += stepY;
            addFloatRow("Độ giật dọc bắn hông", y, 0.1f,
                () -> draft.hipRecoilPitch, v -> draft.hipRecoilPitch = v);
        } else if (currentTab == 1) {
            addBoolRow("Bắt buộc tay phụ trống mới dùng súng", y,
                () -> draft.requireEmptyOffhand, v -> draft.requireEmptyOffhand = v); y += stepY;
            addBoolRow("Chặn Totem tay phụ khi cầm súng", y,
                () -> draft.disableOffhandTotem, v -> draft.disableOffhandTotem = v); y += stepY;
            addBoolRow("Chặn khiên/ăn tay phụ khi cầm súng", y,
                () -> draft.disableOffhandUse, v -> draft.disableOffhandUse = v); y += stepY;
            addIntRow("Thời gian nạp gốc (tick, 20=1s)", y, 5,
                () -> draft.baseReloadTicks, v -> draft.baseReloadTicks = v); y += stepY;
            addIntRow("Thời gian nạp tối thiểu (tick)", y, 5,
                () -> draft.minReloadTicks, v -> draft.minReloadTicks = v); y += stepY;
            addIntRow("Hồi chiêu bắn (tick)", y, 1,
                () -> draft.shotCooldownTicks, v -> draft.shotCooldownTicks = v); y += stepY;
            addFloatRow("Tỷ lệ xịt khi mưa (0-1)", y, 0.05f,
                () -> draft.rainMisfireChance, v -> draft.rainMisfireChance = v);
        } else if (currentTab == 2) {
            addFloatRow("Hệ số FOV ngắm (0.6667 = x1.5)", y, 0.02f,
                () -> draft.aimFovMultiplier, v -> draft.aimFovMultiplier = v); y += stepY;
            addFloatRow("ADS Offset X", y, 0.01f,
                () -> draft.adsOffsetX, v -> draft.adsOffsetX = v); y += stepY;
            addFloatRow("ADS Offset Y", y, 0.01f,
                () -> draft.adsOffsetY, v -> draft.adsOffsetY = v); y += stepY;
            addFloatRow("ADS Offset Z", y, 0.01f,
                () -> draft.adsOffsetZ, v -> draft.adsOffsetZ = v); y += stepY;
            addFloatRow("Inspect giữa màn hình (X)", y, 0.02f,
                () -> draft.inspectOffsetX, v -> draft.inspectOffsetX = v); y += stepY;
            addFloatRow("Inspect giữa màn hình (Y)", y, 0.02f,
                () -> draft.inspectOffsetY, v -> draft.inspectOffsetY = v); y += stepY;
            addFloatRow("Inspect giữa màn hình (Z)", y, 0.02f,
                () -> draft.inspectOffsetZ, v -> draft.inspectOffsetZ = v);
        } else {
            // Bố cục 2 cột gọn 8 hàng (y=48..190, vừa khung 427x240 GUI scale 2)
            int armY = 48;
            int armStepY = 18;
            addFloatRowCompact(cx - 190, cx - 88, "Cỡ súng", armY, 0.04f,
                () -> draft.gunScale, v -> draft.gunScale = v);
            addFloatRowCompact(cx + 8, cx + 106, "Dày tay", armY, 0.02f,
                () -> draft.armWidthScale, v -> draft.armWidthScale = v);
            armY += armStepY;

            addFloatRowCompact(cx - 190, cx - 88, "Dài tay", armY, 0.02f,
                () -> draft.armLengthScale, v -> draft.armLengthScale = v);
            addFloatRowCompact(cx + 8, cx + 106, "Bám anim", armY, 0.1f,
                () -> draft.armFollowStrength, v -> draft.armFollowStrength = v);
            armY += armStepY;

            addFloatRowCompact(cx - 190, cx - 88, "Trái X", armY, 0.02f,
                () -> draft.leftArmX, v -> draft.leftArmX = v);
            addFloatRowCompact(cx + 8, cx + 106, "Phải X", armY, 0.02f,
                () -> draft.rightArmX, v -> draft.rightArmX = v);
            armY += armStepY;

            addFloatRowCompact(cx - 190, cx - 88, "Trái Y", armY, 0.02f,
                () -> draft.leftArmY, v -> draft.leftArmY = v);
            addFloatRowCompact(cx + 8, cx + 106, "Phải Y", armY, 0.02f,
                () -> draft.rightArmY, v -> draft.rightArmY = v);
            armY += armStepY;

            addFloatRowCompact(cx - 190, cx - 88, "Trái Z", armY, 0.02f,
                () -> draft.leftArmZ, v -> draft.leftArmZ = v);
            addFloatRowCompact(cx + 8, cx + 106, "Phải Z", armY, 0.02f,
                () -> draft.rightArmZ, v -> draft.rightArmZ = v);
            armY += armStepY;

            addFloatRowCompact(cx - 190, cx - 88, "Trái RotX", armY, 2.0f,
                () -> draft.leftArmRotX, v -> draft.leftArmRotX = v);
            addFloatRowCompact(cx + 8, cx + 106, "Phải RotX", armY, 2.0f,
                () -> draft.rightArmRotX, v -> draft.rightArmRotX = v);
            armY += armStepY;

            addFloatRowCompact(cx - 190, cx - 88, "Trái RotY", armY, 2.0f,
                () -> draft.leftArmRotY, v -> draft.leftArmRotY = v);
            addFloatRowCompact(cx + 8, cx + 106, "Phải RotY", armY, 2.0f,
                () -> draft.rightArmRotY, v -> draft.rightArmRotY = v);
            armY += armStepY;

            addIntRow("Hồi chiêu xịt (tick)", armY, 1,
                () -> draft.misfireCooldownTicks, v -> draft.misfireCooldownTicks = v);
        }

        int btnY = this.height - 25;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Lưu & Áp dụng"), b -> applyAndSave())
            .dimensions(cx - 190, btnY, 102, 18).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Đọc lại JSON"), b -> {
            MatchlockModConfig.load();
            this.draft = MatchlockModConfig.get().copy();
            this.clearChildren();
            this.init();
        }).dimensions(cx - 82, btnY, 88, 18).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Mặc định"), b -> {
            this.draft = new MatchlockModConfig();
            this.clearChildren();
            this.init();
        }).dimensions(cx + 12, btnY, 80, 18).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Đóng"), b -> {
            if (this.client != null) {
                this.client.setScreen(this.parent);
            }
        }).dimensions(cx + 98, btnY, 92, 18).build());
    }

    private void switchTab(int tab) {
        commitPendingInputs();
        this.currentTab = tab;
        this.clearChildren();
        this.init();
    }

    private void commitPendingInputs() {
        for (Runnable r : pendingParsers) {
            r.run();
        }
        draft.sanitize();
    }

    private void applyAndSave() {
        commitPendingInputs();
        MatchlockModConfig.setAndSave(draft.copy());
        if (this.client != null && this.client.getNetworkHandler() != null) {
            PacketByteBuf buf = draft.writeToPacket(PacketByteBufs.create());
            ClientPlayNetworking.send(MatchlockMod.CONFIG_UPDATE_PACKET_ID, buf);
        }
        if (this.client != null && this.client.player != null) {
            this.client.player.sendMessage(
                Text.literal("Đã lưu cấu hình vào config/matchlock_mod.json!").formatted(Formatting.GREEN),
                true
            );
        }
        this.clearChildren();
        this.init();
    }

    private void addBoolRow(String label, int y, Supplier<Boolean> getter, Consumer<Boolean> setter) {
        int leftX = this.width / 2 - 190;
        int rightX = this.width / 2 + 54;
        this.labels.add(new LabelItem(label, leftX, y + 4));
        boolean cur = getter.get();
        this.addDrawableChild(ButtonWidget.builder(
            Text.literal(cur ? "BẬT" : "TẮT").formatted(cur ? Formatting.GREEN : Formatting.RED),
            btn -> {
                boolean next = !getter.get();
                setter.accept(next);
                btn.setMessage(Text.literal(next ? "BẬT" : "TẮT").formatted(next ? Formatting.GREEN : Formatting.RED));
            }
        ).dimensions(rightX, y, 136, 16).build());
    }

    private void addFloatRow(String label, int y, float step, Supplier<Float> getter, Consumer<Float> setter) {
        int leftX = this.width / 2 - 190;
        int rightX = this.width / 2 + 54;
        this.labels.add(new LabelItem(label, leftX, y + 4));
        addFloatControl(rightX, y, 92, step, getter, setter);
    }

    private void addFloatRowCompact(int labelX, int ctrlX, String label, int y, float step,
                                    Supplier<Float> getter, Consumer<Float> setter) {
        this.labels.add(new LabelItem(label, labelX, y + 4));
        addFloatControl(ctrlX, y, 50, step, getter, setter);
    }

    private void addFloatControl(int rightX, int y, int fieldW, float step,
                                 Supplier<Float> getter, Consumer<Float> setter) {
        TextFieldWidget field = new TextFieldWidget(this.textRenderer, rightX + 20, y, fieldW, 16, Text.empty());
        field.setMaxLength(16);
        field.setText(formatFloat(getter.get()));
        this.addDrawableChild(field);

        this.pendingParsers.add(() -> {
            try {
                setter.accept(Float.parseFloat(field.getText().trim().replace(',', '.')));
            } catch (NumberFormatException ignored) {
            }
        });

        this.addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            try {
                float val = Float.parseFloat(field.getText().trim().replace(',', '.')) - step;
                setter.accept(val);
                draft.sanitize();
                field.setText(formatFloat(getter.get()));
            } catch (NumberFormatException ignored) {
            }
        }).dimensions(rightX, y, 18, 16).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            try {
                float val = Float.parseFloat(field.getText().trim().replace(',', '.')) + step;
                setter.accept(val);
                draft.sanitize();
                field.setText(formatFloat(getter.get()));
            } catch (NumberFormatException ignored) {
            }
        }).dimensions(rightX + 22 + fieldW, y, 18, 16).build());
    }

    private void addIntRow(String label, int y, int step, Supplier<Integer> getter, Consumer<Integer> setter) {
        int leftX = this.width / 2 - 190;
        int rightX = this.width / 2 + 54;
        this.labels.add(new LabelItem(label, leftX, y + 4));
        addIntControl(rightX, y, 92, step, getter, setter);
    }

    private void addIntRowCompact(int labelX, int ctrlX, String label, int y, int step,
                                  Supplier<Integer> getter, Consumer<Integer> setter) {
        this.labels.add(new LabelItem(label, labelX, y + 4));
        addIntControl(ctrlX, y, 50, step, getter, setter);
    }

    private void addIntControl(int rightX, int y, int fieldW, int step,
                               Supplier<Integer> getter, Consumer<Integer> setter) {
        TextFieldWidget field = new TextFieldWidget(this.textRenderer, rightX + 20, y, fieldW, 16, Text.empty());
        field.setMaxLength(10);
        field.setText(String.valueOf(getter.get()));
        this.addDrawableChild(field);

        this.pendingParsers.add(() -> {
            try {
                setter.accept(Integer.parseInt(field.getText().trim()));
            } catch (NumberFormatException ignored) {
            }
        });

        this.addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            try {
                int val = Integer.parseInt(field.getText().trim()) - step;
                setter.accept(val);
                draft.sanitize();
                field.setText(String.valueOf(getter.get()));
            } catch (NumberFormatException ignored) {
            }
        }).dimensions(rightX, y, 18, 16).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            try {
                int val = Integer.parseInt(field.getText().trim()) + step;
                setter.accept(val);
                draft.sanitize();
                field.setText(String.valueOf(getter.get()));
            } catch (NumberFormatException ignored) {
            }
        }).dimensions(rightX + 22 + fieldW, y, 18, 16).build());
    }

    private static String formatFloat(float v) {
        return String.format(Locale.US, "%.5f", v).replaceAll("0+$", "").replaceAll("\\.$", ".0");
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 8, 0xFFFFFF);
        for (LabelItem item : labels) {
            context.drawTextWithShadow(this.textRenderer, Text.literal(item.text()), item.x(), item.y(), 0xE0E0E0);
        }
        context.drawCenteredTextWithShadow(
            this.textRenderer,
            Text.literal("File: config/matchlock_mod.json | Phím mặc định: O").formatted(Formatting.GRAY),
            this.width / 2, this.height - 37, 0xAAAAAA
        );
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
