# Nav Connect (`vn.connectopen.nav`)

Thanh điều hướng buồng lái trong suốt `0%` & **Car Launcher động XL7** dành cho **đầu màn hình Android trên xe hơi**, thuộc hệ sinh thái **Connect Open** (`Phan Minh Trí`).

## Tính năng nổi bật (`v30` — Build 30)
- **Hợp nhất đa phần cứng & đa bộ máy định vị đọc đường chính (`MultiSourceRoadFusion`):**
  - Đọc trực tiếp số vệ tinh đang khóa & cường độ tín hiệu **`GnssStatus.Callback` (`usedInFix`, `avgCn0DbHz`)** kết hợp **cảm biến quán tính phần cứng (`TYPE_ROTATION_VECTOR` / gia tốc + từ trường + con quay `TYPE_GYROSCOPE`)** để giữ chính xác hướng chạy kể cả qua gầm cầu hay lúc chạy chậm.
  - Khử nhảy tọa độ vô lý (`> 198 km/h`), chặn nhiễu mạng/Wi-Fi khi GNSS đã khóa `>= 4` vệ tinh, và tự lọc trôi định vị Wi-Fi trong nhà/gara khi xe đứng yên (`< 0.9 m/s`, không kết nối âm thanh Bluetooth xe qua `AudioManager.getDevices()` không cần thêm quyền Bluetooth).
  - Kiểm tra **góc hướng đoạn đường (`edge.begin_heading` / `edge.end_heading` ±50°)** của **Valhalla `/trace_attributes`** kết hợp dự phòng **OSRM `/nearest?bearings=...`** và **Nominatim `extratags=1`** để loại triệt để đường cắt vuông góc tại giao lộ.
  - Bổ sung **bộ nhớ địa lý tuyến đường chính offline (`RoadSpatialCache`, lưới ~140 m lưu 160 ô gần nhất)** để đi qua hầm/vùng mất sóng 4G vẫn nhận đúng Quốc lộ/Đại lộ ngay lập tức không tốn thời gian chờ mạng.

## Tính năng nổi bật (`v29` — Build 29)
- **Chỉ đọc đường chính lớn bám sát quỹ đạo GPS (`MajorRoadPolicy` + Valhalla `/trace_attributes`):** Sử dụng chuỗi tọa độ GPS liên tục (`2–5` điểm) bám khớp theo tuyến đường thẳng (tương tự luồng Google Maps), **chỉ đọc các tuyến chính lớn** (`Quốc lộ`, `Cao tốc`, `Đại lộ`, `Đường tỉnh`, `Tỉnh lộ`, `Vành đai`, đường trục `primary/secondary/trunk`) và loại bỏ hoàn toàn hẻm, ngõ, đường gom, đường số nhỏ và nút giao ngắn khi đang đi thẳng.
- **Xác nhận rẽ đủ `100 m` trước khi đọc đường mới (`RoadConfirmationTracker`):** Khi rẽ từ đường lớn sang tuyến đường lớn khác, hệ thống chỉ đọc tên đường mới sau khi xe đi ổn định trên tuyến mới đủ **`>= 100 m`** (`>= 2` điểm GPS liên tiếp), tránh đọc nhầm đường cắt ngang tại ngã tư.
- **Thống nhất 100% tiếng Việt & Âm lượng đọc đường `50%` (`KEY_PARAM_VOLUME = 0.5f`):** Chuẩn hóa toàn bộ tên tiếng Anh (`National Highway → Quốc lộ`, `Expressway → Cao tốc`, `Boulevard → Đại lộ`, `Street/Road → Đường`, `Bridge → Cầu`) và từ viết tắt (`QL1A → Quốc lộ 1 A`, `ĐT.763 → Đường tỉnh 763`, `Đ. 3/2 → Đường 3 tháng 2`), luôn đọc tiếng Việt ở mức **50% âm lượng** so với nhạc/radio đang phát.

## Tính năng nổi bật (`v28` — Build 28)
- **Gọn gàng Cài đặt:** Bỏ khung **Xem trước trực tiếp (`LivePreviewCard`)** để danh sách cài đặt rộng thoáng trên màn hình xe hơi.
- **Sửa lỗi chia đôi `70/30` tự quay về `50/50`:** Chuyển sang cử chỉ **giữ (`110ms`) → kéo mượt (`480ms`) → dừng (`140ms`)** theo đúng ngưỡng `DividerSnapAlgorithm` (`73%`/`77%`/`81%` trên 3 lần thử), dùng kích thước màn hình thực, bổ sung fallback dò khe hở giữa 2 cửa sổ ứng dụng (cho đầu xe TS10/FYT/Teyes không khai báo `TYPE_SPLIT_SCREEN_DIVIDER`), và tự kiểm tra lại sau khi thả tay.
- **Đọc tên đường bằng giọng nói thay vì hiện cạnh đồng hồ:** Dòng trên đồng hồ chỉ giữ Ngày lễ/Tết gọn gàng; tên đường được đọc tự nhiên qua TTS (`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`, không chồng lời chào) **ngay khi sang đường mới**, hoặc **60 phút mới nhắc lại 1 lần** nếu vẫn đi trên cùng con đường (có công tắc bật/tắt trong **Cài đặt → Đồng hồ & Đường đi**).
- **Màn hình chính cân đối & thao tác kéo-đổi chỗ mượt mà:** Phóng to **đồng hồ tròn giữa +40%** (`194dp → 272dp`, tự co nhẹ trên màn cực nhỏ), phóng to **icon ứng dụng Trang chủ +20%** (`46dp → 55dp` / `54dp → 65dp`, decode `128×128`), và sửa triệt để lỗi kéo thả/hoán đổi vị trí giữa các icon (`key(packageName)`, bỏ closure `hoveredCell` cũ, rung nhẹ khi nhấc & đổi màu vàng khi hoán đổi).

## Tính năng nổi bật (`v27` — Build 27)
- **Chia đôi màn hình ưu tiên Bản đồ `70/30` (tùy chọn `70/30` · `60/40` · `50/50`):** Tự động nhận diện & mở ứng dụng Bản đồ (Google Maps, Vietmap, Waze, Navitel…) ở nửa chính trước, sau đó dùng cử chỉ Trợ năng tìm **đúng thanh chia `TYPE_SPLIT_SCREEN_DIVIDER`** để vuốt mượt sang `70%` cho Bản đồ và `30%` cho ứng dụng đi kèm (có thể đổi tỷ lệ trong **Cài đặt → Phím & Ứng dụng** và đồng bộ vào `.json` sao lưu).

## Tính năng nổi bật (`v26` — Build 26)
- **Lời chào khởi hành phát theo mỗi lần khởi động ứng dụng:** Bỏ phụ thuộc vào tín hiệu reboot/Cold Boot của đầu Android — cứ mỗi khi **Nav Connect khởi động xong** và qua đúng khoảng thời gian bạn chọn (`15s / 30s / 45s / 60s`), ứng dụng phát lời chào 1 lần (không lặp kép), hoạt động ổn định trên cả đầu xe Sleep / Fast Boot lẫn Cold Boot.
- **Đồng hồ tròn trung tâm to hơn (`194dp`):** Tăng nhẹ kích thước thêm ~`12%` để mặt số và chữ **`XL7`** phát sáng nổi bật và cân đối hơn nữa giữa màn hình xe.
- **Vá lỗi Popup Wi-Fi báo thiếu quyền Vị trí:** Đồng bộ kiểm tra **`Vị trí chính xác` (`ACCESS_FINE_LOCATION`)** giữa Popup Wi-Fi và Cài đặt; bổ sung nút 1 chạm ngay trong popup mở thẳng **Quyền Vị trí chính xác** hoặc **Bật GPS đầu xe** khi danh sách Wi-Fi bị Android ẩn.
- **Nhắc thông minh quên mở Wi-Fi (không chồng lấn giọng nói):** Ghi nhớ Wi-Fi đã nối trước đó, tự thử nối lại trên Android 8–9; nếu chưa có mạng sẽ hiện thẻ gọn góc trên phải (chạm mở Popup Wi-Fi) và **chỉ đọc giọng nhắc khi không có lời chào, TTS hay âm thanh nào khác đang phát**.

## Tính năng nổi bật (`v25` — Build 25)
- **Chỉ giữ 1 nút `Wi-Fi` nổi bật & Popup gọn cao góc trên phải:**
  - Bỏ nút Bluetooth cho gọn gàng, giữ **1 nút Wi-Fi xanh ngọc lớn** dễ bấm.
  - Thay bảng `Settings.Panel` dài dưới đáy bằng **Popup `Wi-Fi` gọn (`300dp`, neo cao ở góc trên bên phải)** hoàn toàn không bị thanh điều hướng che.
  - Hiển thị **SSID đang kết nối**, nút **Bật/Tắt Wi-Fi** (gạt trực tiếp trên Android 8–9; mở Cài đặt gọn trên Android 10+ theo giới hạn hệ điều hành) và **danh sách Wi-Fi xung quanh** để chạm kết nối ngay (có ô nhập mật khẩu trực tiếp trong popup + nút mở Cài đặt Wi-Fi đầy đủ).

## Tính năng nổi bật (`v24` — Build 24)
- **Lời chào khởi hành ấm áp (`welcome_drive.mp3`, 100% offline, ~101 KB):**
  - Sau khi khởi động đầu xe **`30 giây`** (tùy chỉnh `15s / 30s / 45s / 60s`), tự phát **tiếng chime mở đầu + nhạc nền piano nhẹ + giọng nam Việt ấm áp**: *"Chào mừng lên xe! Mời mọi người thắt dây an toàn. Chúc hành trình thật vui và bình an."*
  - Tự động **hạ nhỏ nhạc/radio (`AudioFocus` ducking)** khi phát rồi trả lại mượt mà; chỉ phát **1 lần mỗi phiên nổ máy**, kèm công tắc bật/tắt và nút **`Nghe thử`** ngay trong **Cài đặt → Đồng hồ & Đường đi**.

## Tính năng nổi bật (`v23` — Build 23)
- **Gỡ hẳn `WebView` Mini-Map:** Trả lại Trang chủ siêu nhẹ (`0 MB` WebView), ưu tiên ổn định và tốc độ trên đầu xe Android.
- **Lối tắt Wi-Fi & Bluetooth nổi bật ngay trên thanh điều hướng:** 2 icon tròn lớn hơn, màu **Xanh ngọc (Wi-Fi)** & **Xanh dương (Bluetooth)** viền đen phụ đề dễ bấm; chạm Wi-Fi mở bảng chọn mạng nổi ngay trên Google Maps (Android 10+), chạm Bluetooth mở nhanh ghép nối; tự đổi trạng thái thực theo thời gian thực và ẩn gọn trên lề dọc.
- **Dồn Cặp đôi & App yêu thích sát góc phải khi ở Trang chủ (PA A):** Khi đồng hồ góc phải tạm ẩn trên Trang chủ (vì đã có đồng hồ tròn ở giữa), bỏ hoàn toàn khoảng trống thừa để cụm Cặp đôi `50/50`, App yêu thích và Wi-Fi/BT dồn cân đối sát mép phải; mở Maps/app khác đồng hồ tự hiện lại.
- **Kéo thả trực tiếp icon trên Trang chủ `8×4`:** Nhấn giữ và kéo bất kỳ ứng dụng nào để di chuyển hoặc hoán đổi vị trí ngay (không cần mở chế độ `Sửa` trước); nhấn giữ thả tại chỗ vẫn mở menu nhanh.
- **Thao tác nhanh tối giản (Bỏ nút ba chấm `⋮`):** Chạm thẳng vào **Đồng hồ tròn giữa** để mở Cài đặt; nhấn giữ vùng trống màn hình chính để mở thanh chỉnh sửa (`Hình nền`, `+ App`, `+ Widget`, `Nhà / CQ`).

## Tính năng nổi bật (`v22` — Build 22)
- **Mini-Map Google Maps (`WebView`) tùy chọn ngay trên Trang chủ:**
  - Mặc định tắt (`0 MB` RAM khi không dùng); bật/tắt trong **Cài đặt → Thanh & Vị trí → Car Launcher** hoặc nút **`Bản đồ`** trong chế độ **`Sửa`**.
  - Hiển thị khung `google.com/maps` góc trên phải kèm nút **Tải lại**, **Phóng to/Thu nhỏ**, **Mở app Google Maps gốc** (dẫn đường giọng nói native) và **Ẩn**; tự hủy sạch `WebView` khi tắt hoặc rời Trang chủ.
  - Gia cố an ninh `WebView`: khóa HTTPS allowlist cho Google Maps, chặn `mixedContent`, tắt truy cập tệp cục bộ và chỉ cấp quyền vị trí khi đã có quyền GPS.
- **Bộ 4 hình nền động chung (`Vạn dặm bình an` — không tên xe, không tên riêng):**
  - Bổ sung 4 ảnh WebP `1280×720` (`universal_art_{dawn,noon,sunset,night}.webp`, tổng `~69 KB`) phù hợp mọi dòng xe, giữ nguyên hiệu ứng Mặt trời, diều bay và thời tiết động.
  - Chuyển nhanh giữa **`XL7` / `Chung` / `Hệ thống`** trong **Cài đặt** hoặc hộp thoại **`Hình nền`** trên Trang chủ (lưu đồng bộ vào file sao lưu `.json`).

## Tính năng nổi bật (`v21` — Build 21)
- **Hình nền động 4 khung giờ `XE XL7 · MINH TRÍ` (tỷ lệ `16:9` dùng 100% không crop):**
  - Tự động chuyển mượt giữa **Bình minh (`05:00–08:29`) · Ban trưa (`08:30–16:29`) · Hoàng hôn (`16:30–18:59`) · Đêm sao trăng lưỡi liềm (`19:00–04:59`)** với typography nghệ thuật thả nổi không hộp trắng; 4 ảnh WebP chỉ tốn `~69 KB` trong APK.
  - Dễ dàng đổi sang **Ảnh Thư viện/USB (`100%` không crop)** hoặc **Hình nền gốc của đầu Android** ngay trong nút **`Hình nền`** (chế độ `Sửa`).
- **Hiệu ứng bầu trời `Canvas` siêu nhẹ (tự dừng 0% CPU khi rời Trang chủ):**
  - **Ông Mặt trời di chuyển theo đường vòng cung giờ thực**, **cánh diều đỏ 2 mặt bay lượn + đuôi ruy-băng** nối xuống tay hai em bé, và **hiệu ứng thời tiết động** (`☀️ Nắng`, `⛅ Nhiều mây`, `🌧 Mưa`, `⛈ Giông`).
- **Đồng hồ kim tròn 12 số chính giữa & Tự ẩn đồng hồ thanh đáy:**
  - Đặt **`AnalogCarDialClock`** (`144dp`, đủ 12 con số `1..12`, kim giờ/phút/giây, ngày `T3 29/12`, tự đổi mặt **Sáng/Đêm**) ngay trung tâm màn hình.
  - Khi ở **Trang chủ**, **đồng hồ `30sp` ở thanh điều hướng tự động ẩn** để tránh trùng lặp; mở Google Maps/YouTube/FM là **tự hiện lại ngay**.
- **Thời tiết tải trễ sau cùng & địa danh 2 cấp tự nhiên (không nền, không bo tròn):**
  - Mở Launcher `0 ms` **không chờ mạng**; đợi hệ thống ổn định (`10 giây`) **và** có mạng thật mới gọi ngầm Open-Meteo (cache `30 phút`), hiển thị 2 dòng tự nhiên kèm địa danh **2 cấp / Tỉnh–Thành** (`Phường Sài Gòn, TP. Hồ Chí Minh` hoặc `Đồng Nai`).
- **2 nút lối tắt dễ thương `🏠 Về nhà` & `🏢 Cơ quan`:**
  - Bấm 1 chạm mở ngay **Google Maps dẫn đường** chia đôi màn hình kèm **FM Connect** (nhấn giữ hoặc vào `Sửa → Nhà / CQ` để lưu địa chỉ).
- **Lưới tự do `8×4` kéo thả trực tiếp & 7 tiện ích Launcher cơ bản:**
  - Không còn giới hạn 5 app cột trái; kéo thả trực tiếp để dời hoặc **hoán đổi vị trí** (bỏ mũi tên `▲/▼`).
  - Có **Menu nhấn giữ icon** (*Ghim/Bỏ ghim · Thông tin ứng dụng · Gỡ cài đặt*), **Tự làm mới khi cài/gỡ app**, **Vuốt lên vùng trống mở Ngăn kéo**, **Chế độ Zin `⋮`**, **Ẩn/Hiện tên app**, và nút **`Tìm`** thu gọn trong Ngăn kéo.

## Tính năng nổi bật (`v20` — Build 20)
- **Car Launcher tích hợp thay thế Nova Launcher (`CarLauncherActivity`):**
  - **Giữ nguyên hình nền hiện có của xe (`FLAG_SHOW_WALLPAPER` / `Theme.NavConnect.Wallpaper`):** Launcher nền trong suốt để ảnh nền đang cài sẵn trên đầu xe (*XE XL7*, chủ đề gốc…) hiển thị nguyên vẹn, sắc nét.
  - **Hỗ trợ Widget Android thực thụ (`AppWidgetHost`):** Nhấn `⚙ Chỉnh` để thêm bất kỳ Widget nào đang cài trên máy (*Music Offline, FM Live, Thời tiết, Lịch…*), đổi kích thước (`↔`/`↕`) hoặc gỡ bỏ ngay trên màn hình chính.
  - **Ngăn kéo ứng dụng tự lọc thông minh cho xe hơi (`CarAppFilterPolicy`):** Nút `⊞` mở Ngăn kéo tích hợp tự lọc gọn nhóm app lái xe (*Maps, Vietmap Live, AutoKit, FM Connect, YouTube, Nhạc…*), ẩn bớt app điện thoại thừa; có công tắc **Tự lọc xe hơi** và nút `✓`/`✕` ghim hoặc ẩn từng app theo ý muốn.
  - **Thanh điều hướng xuyên suốt & khoảng đệm an toàn:** Bên trong Màn hình chính & Ngăn kéo, bố cục tự chừa khoảng đệm đáy trên thanh điều hướng & đồng hồ để không bị che khuất icon hoặc widget. Bấm **Đặt mặc định** ngay trong **Cài đặt > Giao diện > Car Launcher tích hợp (Thay Nova)**.

## Tính năng nổi bật (`v19` — Build 19)
- **Vá lỗi nhảy vị trí nút khi nảy MacBook Dock (`v19`):**
  - Thay `bringToFront()` (làm `LinearLayout` đẩy nút vừa bấm xuống cuối hàng) bằng **`translationZ`**, cố định tuyệt đối thứ tự mọi phím khi nảy và xòe cặp `50/50`, kèm đồng bộ timer thu gọn (`dockCollapseRunnable`) tránh đè hiệu ứng khi bấm nhanh.
- **Hiệu ứng nảy MacBook Dock & Cặp chia đôi `50/50` xòe 2 bên:**
  - Khi chạm bất kỳ phím điều hướng (`⊞ · ◁ · ○ · ◫ · ▢`) hoặc app ghim, nút nảy vọt lên kiểu **MacBook Dock (`1.44×` + sóng lân cận `1.18×`)** bằng `OvershootInterpolator`; cửa sổ tự nới tạm lên trên trong tích tắc rồi thu về đúng `22dp` để không làm che nút trên Google Maps.
  - Khi bấm vào **cặp app chia đôi `50/50`**, cặp vừa nảy lên vừa **xòe tách 2 icon sang hai bên** kèm huy hiệu `+` tím để nhìn rõ trọn vẹn cả hai ứng dụng trước khi mở chia đôi.
  - Có nút bật/tắt **Hiệu ứng nảy MacBook Dock & xòe cặp `50/50`** trong **Cài đặt > Phím & Ứng dụng** và đồng bộ vào tệp sao lưu `.json`.
- **Thanh đáy siêu mỏng sát mép `22dp` & Xuyên chạm 100% vùng giữa:** *(tiếp tục kế thừa từ `v17`, xem mục bên dưới)*

## Tính năng nổi bật (`v17` — Build 17)
- **Thanh đáy siêu mỏng sát mép `22dp` & Xuyên chạm 100% vùng giữa:**
  - Hạ giới hạn tối thiểu xuống `22dp` (icon `14dp`, khoảng cách `4dp`), bỏ hoàn toàn lớp đệm `y = 2dp` / `paddingBottom = 3dp` và bỏ mức sàn ẩn `58dp` từng chặn nút **`Bắt đầu`** của Google Maps.
  - Ở chế độ `TRANSPARENT` cạnh dưới (`FULL_STRIP`), tự tách thành **2 cụm `WRAP_CONTENT` sát góc trái & phải** để toàn bộ vùng giữa (**`Thêm điểm dừng`, `Chia sẻ`, `Lưu`…**) hoàn toàn không có lớp phủ chặn chạm.
- **Cặp app chia đôi xếp chồng `50/50` không khung:**
  - Bỏ hoàn toàn viền viên thuốc tím, padding thừa và vạch chia dọc — hiển thị **2 icon bo nhẹ xếp chồng `50/50`** gọn sát mép đáy (`20dp` ở thanh `22dp`).
- **Đồng hồ cố định độc lập (`ClockPosition`):**
  - Tách đồng hồ + tên đường/ngày lễ thành **cửa sổ `WRAP_CONTENT` riêng**, khóa cứng cỡ chữ **`30sp` Black 900** (không bị thu nhỏ khi kéo thanh đáy xuống `22dp`).
  - Hỗ trợ **6 vị trí độc lập** trong **Cài đặt > Đồng hồ & Đường đi**: `Trên trái`, `Trên giữa`, `Trên phải`, `Dưới trái`, `Dưới phải`, và **`Tự do`** (kéo thả đặt bất kỳ đâu trên đầu xe, tự lưu tọa độ trong DataStore & bản sao lưu `.json`).
- **Đồng hồ cao ngang mép ứng dụng, không cắt viền & Định vị đa phần cứng (`GPS + Fused + Wi-Fi/Cell + Passive`):**
  - Tự tính khoảng đệm trong `SubtitleTextView` + `clipChildren = false` + nới khoảng thoáng cửa sổ trong suốt `0%`, nâng cỡ chữ đồng hồ ngang bằng đường kính icon ứng dụng bên cạnh (`27–34sp`, `900 Black`) không cắt viền hay dấu tiếng Việt.
  - Hợp nhất tất cả nguồn định vị (`FUSED_PROVIDER` Android 12+, `GPS_PROVIDER`, `NETWORK_PROVIDER` Wi-Fi/Cell và `PASSIVE_PROVIDER` mượn tín hiệu từ Maps/Vietmap), chặn nhảy tọa độ kém chính xác và lọc bỏ mã lô đất (`DN6`, `A12`…) từ Geocoder.
- **Bộ kiểm tra cập nhật GitHub 2 tầng không giới hạn:**
  - Tự kiểm tra lại khi mở ứng dụng, bật hộp thoại thông báo ngay khi có bản mới, có đường dự phòng qua `releases/latest` nếu GitHub API bị giới hạn `403`, và phân biệt rõ lỗi kết nối mạng với trạng thái đã mới nhất.
- **Bộ 4 tính năng an toàn & tiện ích lái xe thông minh mới:**
  - **Tự ẩn thanh theo ứng dụng (Camera 360 / Camera lùi):** Thanh tự ẩn tức thì khi mở app đã chọn và tự hiện lại ngay khi thoát, không che vạch căn lề.
  - **Tự mở Cặp chia đôi 1 khi nổ máy xe:** Tự bật sẵn **Cặp 1** (vd Bản đồ + YouTube/FM) sau thời gian chờ ổn định `3–20 giây` mỗi lần khởi động đầu xe.
  - **Nhắc nghỉ giải lao khi lái xe liên tục:** Tự đếm thời gian xe chạy thực tế qua GPS (`> 10 km/h`, tự xóa nếu dừng nghỉ từ 10 phút); chạm mốc `2 giờ` (tùy chỉnh `1–3 giờ`) phát giọng nói: *"Bạn đã lái xe liên tục 2 giờ. Nên dừng nghỉ giải lao."*
  - **Sao lưu & Khôi phục dữ liệu (`.json`):** Xuất và nhập lại toàn bộ cấu hình, bộ icon, app ghim, 3–4 cặp chia đôi và danh sách tự ẩn chỉ với 1 chạm.
- **Đa cặp Chia đôi màn hình 1 chạm (mặc định 3 cặp, tối đa 4 cặp) & Tối ưu lề Trái/Phải:**
  - Chọn sẵn nhiều cặp như **Bản đồ + YouTube**, **Bản đồ + FM**, **YouTube + Nhạc** (tối đa 4 cặp); chạm 1 lần trên thanh **Cạnh dưới (Ưu tiên)** để mở ngay cặp tương ứng.
  - Khi neo ở **Lề Trái / Phải** (màn hình xe ngắn theo chiều dọc), thanh tự tinh gọn phím, rút gọn ngày còn `dd/MM` và gom cặp chia đôi thành nút **Cặp 1** + nút **`+N`** mở bảng nổi chọn nhanh 3–4 cặp mà không tràn khung.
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
