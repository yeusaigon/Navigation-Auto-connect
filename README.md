# Nav Connect (`vn.connectopen.nav`)

Thanh điều hướng buồng lái trong suốt `0%` dành cho **đầu màn hình Android trên xe hơi**, thuộc hệ sinh thái **Connect Open** (`Phan Minh Trí`).

## Tính năng nổi bật (`v11` — Build 11)
- **4 Bộ biểu tượng nút bấm cá tính (`NavIconPack`):**
  - Cho phép đổi trực tiếp trong **Phím & Ứng dụng** (Sidebar Cài đặt Apple) với xem trước trực tiếp: **Automotive Pro** (viền công thái học), **Apple Đặc khối** (khối đặc bo tròn), **Cyber HUD** (kỹ thuật vát cạnh phát sáng), và **Phím Vô-lăng** (khung phím cơ nổi).
- **Giao diện Cài đặt phong cách Apple System Settings (Sáng / Tối):**
  - Bố cục **Sidebar 4 mục + danh sách Inset Grouped** siêu tinh gọn, **khung xem trước trực tiếp neo cố định trên đỉnh**, công tắc iOS xanh lá, thanh gạt Segmented Control và đường kẻ `0.5dp`.
- **Thanh điều hướng trong suốt 0% & đồng bộ viền đen kiểu phụ đề phim:**
  - Cụm **Tất cả ứng dụng (`⊞`)** (ưu tiên mở đúng ngăn kéo Launcher mặc định như **Nova Launcher**) + **4 phím màu sắc nét (`◁ ○ ◫ ▢`)** viền đen chống chói trên cả Google Maps sáng lẫn khoang lái ban đêm.
  - Bố cục neo thẳng từ mép đáy đi lên, đều nhau tuyệt đối giữa chế độ **1 tầng** và **2 tầng**.
- **Đồng hồ điện tử 2 tầng thông minh (`22sp` · `48dp`):**
  - **Đồng hồ điện tử in đậm** với dấu `:` nháy êm không giật số (`tnum`).
  - **Thứ & Ngày ngang hàng, cùng cỡ chữ với giờ**, tự phân màu dễ liếc: **Vàng hổ phách** (Thứ 2–6), **Xanh lá** (Thứ 7), **Đỏ** (Chủ Nhật).
  - **Tầng trên tự co giãn khít bề ngang cụm giờ** (không xê dịch icon):
    - **Tên đường / Địa phương đang đi qua** (GPS + Geocoder / OpenStreetMap fallback, chỉ cập nhật khi di chuyển `>= 250m`).
    - **Ngày lễ & Tết Việt Nam + Thế giới offline** với biểu tượng vector riêng (**Hoa Mai & Hoa Đào** dịp Tết Nguyên Đán, **Cờ đỏ sao vàng** 30/4 & 2/9 & 10/3 Âm, **Trăng rằm** Trung Thu, **Cây thông & Tuyết** Noel, **Hoa hồng** 8/3 & 20/10, **Sao pháo hoa** 1/1).
    - Tự luân phiên thông minh khi trùng ngày lễ, hoặc chọn cố định *Chỉ Đường / Chỉ Lễ / 1 Tầng*.
- **Tiện ích tài xế trên xe hơi:**
  - **Cặp Chia đôi màn hình 1 chạm (`[App1|App2]`):** mở cố định 2 ứng dụng song song (vd: Google Maps + FM).
  - **3–4 Lối tắt ứng dụng bo tròn:** ghim app yêu thích cố định hoặc tự hiện app mở gần đây.
  - **Đọc giờ bằng giọng nói mỗi nửa giờ (`:30`):** hạ nhỏ nhạc nền (`AudioFocus`), bỏ qua `:00` để không trùng đài FM.
  - **Chống che & giữ sống ưu tiên:** tự thu thành vạch mảnh (`Auto-Peek`), tự ẩn khi mở bàn phím, `NavKeepAliveService` (`START_STICKY`) chống tắt khi bấm *"Xóa tất cả"*.

## Cấu trúc mã nguồn
- `android-app/`: Dự án Kotlin + Jetpack Compose (`minSdk = 26`, `targetSdk = 35`).
- `vn.connectopen.nav.data`: Chính sách thuần Kotlin (`ClockCyclePolicy`, `HolidayCalendarPolicy`, `RoadLocationFormatter`, `RecentAppsPolicy`, `SpeechTimePolicy`, `GitHubUpdateChecker`).
- `vn.connectopen.nav.service`: `CarNavAccessibilityService`, `NavKeepAliveService`, `NavGlyphView`, `FestiveEmblemView`, `SubtitleTextView`.
- `vn.connectopen.nav.ui`: Giao diện cài đặt buồng lái *Midnight Cockpit* + xem trước trực tiếp.

## Kiểm thử & Đóng gói
```bash
cd android-app
./gradlew testReleaseUnitTest lintRelease assembleRelease
```
*(Ký release dùng `_keystore/keystore.properties` cục bộ, không lưu trong repo.)*
