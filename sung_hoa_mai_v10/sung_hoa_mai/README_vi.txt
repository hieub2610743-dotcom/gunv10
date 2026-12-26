SÚNG HOẢ MAI — BỘ MODEL & ANIMATION BLOCKBENCH
==============================================
Tên hiển thị : Súng hoả mai
Identifier   : sung_hoa_mai (geometry.sung_hoa_mai)
Phiên bản gốc: nâng cấp & vá lỗi từ matchlock_musket_v2 (bộ animation v4)

1. NỘI DUNG GÓI NÀY (CHỈ MODEL + ANIMATION, CHƯA GỒM MECHANICS)
---------------------------------------------------------------
- sung_hoa_mai.bbmodel                : File dự án Blockbench (167 cube, 9 bone, 10 locator, 6 animation, nhúng sẵn texture 64x64)
- sung_hoa_mai.geo.json               : Bedrock Geometry (geometry.sung_hoa_mai, đủ 10 locator)
- sung_hoa_mai.animation.json         : 6 animation chuẩn Bedrock 1.8.0 (khớp particle & sound ID)
- sung_hoa_mai.png                    : Texture súng 64x64 PNG RGBA duy nhất
- particles/                          : 7 file .particle.json (đã đổi ID sang sung_hoa_mai:*)
- textures/particle/                  : 5 texture PNG cho hạt hiệu ứng (khói, lửa, tàn lửa, bột thuốc, hơi nước)
- sounds/                             : 10 file .wav phục vụ nghe thử trong Blockbench
- sung_hoa_mai_animations_preview.png : Ảnh tổng quan 6 animation (từ bản kiểm thử trước khi đổi tên)
- sung_hoa_mai_fixes_closeup.png      : Ảnh cận cảnh kiểm tra 2 lỗi v3/v4 (khói chảo & ramrod thẳng tâm)

(Chưa đưa vào gói này: animation_controllers, sound_definitions.json, manifest.json,
 attachables, item_texture.json, icon item 32x32, script mechanics và chuyển .wav -> .ogg.
 Các phần đó sẽ làm ở bước viết mechanics & đóng gói Resource/Behavior Pack.)

2. CÁC BẢN VÁ & CHUẨN HOÁ ĐÃ ÁP DỤNG
------------------------------------
[1] Vá khối đế gỗ báng súng (stock_group_walnut_dark_30):
    - Đưa origin/pivot từ ±12 về X = 0 ([0, 5.1741, 20.3865]).
    - Chỉnh xoay 1 trục duy nhất (-100.791° trên Blockbench / +100.791° trên Bedrock),
      song song tuyệt đối với tấm sắt đế báng stock_group_iron_dark_29, không hở khe, không lòi sau.
[2] Giữ nguyên locator pan_flash đã sửa:
    - [1.42, 9.96, 2.65] (Blockbench) / [-1.42, 9.96, 2.65] (Bedrock) để khói chảo không bị che.
[3] Chuẩn hoá đường dẫn texture nội bộ trong .bbmodel:
    - relative_path = "sung_hoa_mai.png" (bỏ đường dẫn cũ ../Downloads/...).
[4] Đổi tên đồng bộ sang Súng hoả mai / sung_hoa_mai:
    - Model, animation, particle, texture particle, sound preview đều dùng slug sung_hoa_mai.
    - Tên hiển thị trong Blockbench đặt đúng "Súng hoả mai".
    - Tên 9 bone và 10 locator giữ nguyên để tương thích cấu trúc xương chuẩn.

3. DANH SÁCH 6 ANIMATION
------------------------
1. animation.sung_hoa_mai.reload     (5.00s | once)               - Nạp đạn + que thông nòng thẳng tâm
2. animation.sung_hoa_mai.shoot      (1.15s | once)               - Bắn (lửa & khói chảo 5 nhịp + nổ nòng)
3. animation.sung_hoa_mai.misfire    (0.90s | once)               - Xịt thuốc do mưa/nước (tiếng tick + hơi nước)
4. animation.sung_hoa_mai.aim        (0.40s | hold_on_last_frame) - Ngắm (ADS)
5. animation.sung_hoa_mai.aim_shoot  (1.00s | hold_on_last_frame) - Bắn khi đang ngắm
6. animation.sung_hoa_mai.inspect    (4.40s | once)               - Xem súng (mở chảo, xem khoá, ngắm nòng)

4. BẢNG ÁNH XẠ ĐỔI TÊN TỪ matchlock_musket_v2 -> sung_hoa_mai
-------------------------------------------------------------
- geometry.matchlock_musket_gun       -> geometry.sung_hoa_mai
- animation.matchlock_musket.<ten>    -> animation.sung_hoa_mai.<ten>
- matchlock:musket_<hieu_ung>         -> sung_hoa_mai:<hieu_ung>
  (match_ember, muzzle_flash, muzzle_smoke, pan_flash, pan_smoke, powder_puff, wet_sizzle)
- matchlock:musket.<am_thanh>         -> sung_hoa_mai:<am_thanh>
  (fire_boom, misfire_tick, pan_close, pan_ignite, pan_open,
   ramrod_draw, ramrod_lock, ramrod_tamp, reload_pour, reload_prime)

5. CÁCH MỞ TRONG BLOCKBENCH
---------------------------
1. Giải nén toàn bộ file ZIP, giữ nguyên cấu trúc thư mục sung_hoa_mai/.
2. Mở file sung_hoa_mai/sung_hoa_mai.bbmodel bằng Blockbench (4.x / 5.x).
3. Chuyển sang tab Animate để xem đủ 6 animation kèm hiệu ứng hạt & âm thanh preview.
