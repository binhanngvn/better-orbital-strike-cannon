# Xem thử VFX trong Better Orbital Strike Cannon 1.3.0

Gõ `/betterorbitalstrike vfx` rồi bấm phím cách và Tab để chọn tên. Dùng `/betterorbitalstrike vfx list` để in danh sách. Các lệnh có chữ `vfx` chỉ hiện hình ảnh. Chúng không tạo TNT, không phá block và không áp dụng hiệu ứng phép. Người chơi gần đó cũng thấy hình ảnh.

| Lệnh | Nội dung |
| --- | --- |
| `/betterorbitalstrike vfx all` | Xem Stab, Nuke, LawNuke và toàn bộ Nuke Clear, khoảng 44,5 giây ở 20 TPS |
| `/betterorbitalstrike vfx stop` | Dừng phần bạn đang xem và hủy các phần chưa chạy |
| `/betterorbitalstrike vfx stab_shot` | Vòng ngắm và quầng sáng Stab |
| `/betterorbitalstrike vfx nuke_shot` | Vòng Nuke màu xanh |
| `/betterorbitalstrike vfx lawnuke_shot` | Vòng LawNuke màu cam |
| `/betterorbitalstrike vfx nuke_clear` | Chuỗi Nuke Clear từ lúc tích năng lượng tới khi khối cầu biến mất |

Mỗi lượt tự kết thúc. Chọn mục khác sẽ dừng lượt cũ của bạn. Mặc định tâm nằm ở khối dưới chân. Để xem từ xa, thêm tọa độ khối ở cuối lệnh, ví dụ `/betterorbitalstrike vfx stab_shot ~8 ~-1 ~`. Với hiệu ứng lớn, nên thử ở khu vực trống đã tải địa hình.

## Từng phần của Nuke Clear

Thêm tên sau `/betterorbitalstrike vfx`. Ví dụ `/betterorbitalstrike vfx arrows`.

| Tên | Phần hiển thị |
| --- | --- |
| `charge` | Tâm xoay khi bắt đầu |
| `portal` | Vòng LawNuke trên trời, cao hơn tâm 72 block |
| `gate` | Lớp mở cổng, xem riêng ngay tại tọa độ đã chọn |
| `seal` | Vòng dưới đất và bốn mũi tên |
| `outer` | Riêng vòng ngoài |
| `arrows` | Bốn mũi tên lớn theo đường chéo |
| `stab_wave` | Các điểm Stab lan từ ngoài vào tâm theo hình X |
| `collapse` | Vòng trên và vòng dưới cùng thu lại, không có cầu phép |
| `shards` | Xem 10 giây cuối. Cầu vẫn xoay và giữ nguyên kích thước. Các nét tan lần lượt từ trên xuống trong 3 giây, rồi sao lơ lửng thêm 7 giây |
| `stars` | Chỉ xem 144 ngôi sao bay trong không gian 3D |
| `sphere` | Cầu bung trong 2 giây, giữ 13 giây rồi tan và để lại sao trong 10 giây. Tổng 25 giây, không gây sát thương |

## Từng lớp nhỏ

| Hiệu ứng | Tên gọi |
| --- | --- |
| Stab | `stab_mark` (dấu ngắm), `stab_halo` (quầng nghiêng) |
| Nuke | `ion_rim`, `ion_wave`, `ion_dial`, `ion_core` |
| LawNuke | `solar_rim`, `solar_wave`, `solar_dial`, `solar_core` |

`rim` là viền, `wave` là sóng sáng, `dial` là họa tiết và `core` là tâm. Lệnh gốc như `/betterorbitalstrike nuke_shot` vẫn kích hoạt vụ nổ thật trong game.
