# Thiết kế dự án LimoPlay — Ứng dụng màn hình ô tô cá nhân cho VinFast Limo Green

- **Ngày tạo:** 15/12/2026
- **Phạm vi:** Dự án cá nhân (Personal-use Android App — không thương mại hóa, không phát hành Google Play)
- **Thư mục dự án & Build:** `D:\limoplay` · quản lý bằng **Git** · build APK & chạy test tự động qua **GitHub Actions**
- **Cặp thiết bị mục tiêu:**
  - **Điện thoại:** Xiaomi chạy **HyperOS 4 (Android 17 / API 37)** nội địa Trung Quốc (máy chính, không Root, không có Google Android Auto `priv-app`, có cài App Ngân hàng Việt Nam & VNeID).
  - **Ô tô:** **VinFast Limo Green** — màn hình zin trung tâm 10.1 inch cảm ứng đa điểm, hỗ trợ Android Auto có dây qua USB.

---

## 1. Mục đích & Bối cảnh (Intent & Why)

Người dùng muốn tự xây dựng một ứng dụng có bộ tính năng tương đương **TPlay Auto / TPlay Lite** để sử dụng hàng ngày trên chính chiếc **VinFast Limo Green** của mình bằng chiếc điện thoại **Xiaomi HyperOS 4 nội địa Trung Quốc**.

Vì ROM nội địa Trung Quốc bị lược bỏ khung hệ thống Google Android Auto (`priv-app`), ứng dụng Google Android Auto chính thống không hoạt động ổn định nếu không Root hoặc chuyển ROM Global. Tự xây dựng ứng dụng đóng vai **máy chủ giao thức Android Auto (AAP) trực tiếp qua USB AOA** giúp:
1. Kết nối thẳng vào màn zin 10.1" của VinFast Limo Green mà **không cần Google Android Auto và không cần Root**.
2. Chủ động hoàn toàn 100% mã nguồn trên máy chính (yên tâm bảo mật với App Ngân hàng/VNeID, không tốn phí thuê bao, không phụ thuộc server bên thứ ba).
3. Chuyển đổi linh hoạt giữa **Chế độ Sạch (Zero-ADB)** khi cần dùng Ngân hàng/VNeID và **Chế độ Đầy đủ (Multi-App 1–4 màn hình)** khi cần mở Vietmap Live, Google Maps, YouTube, Zalo song song.

---

## 2. Mục tiêu, Ngoài phạm vi & Ranh giới thất bại

### Mục tiêu (Goals)
1. **Kết nối trực tiếp màn zin 10.1":** Cắm cáp USB từ Xiaomi HyperOS 4 vào cổng dữ liệu VinFast Limo Green là hiển thị giao diện và nhận cảm ứng đa điểm mượt mà.
2. **Kiến trúc Song chế độ ("cần thì bật, không thì tắt"):**
   - **Chế độ Sạch (`SAFE_MODE`):** Hoạt động khi tắt hoàn toàn Developer Options & Shizuku — gồm **Bảng lái VIP Limo Green**, **YouTube Native sạch quảng cáo** (hỗ trợ phát nền), **MapLibre Native kèm cảnh báo tốc độ / biển báo / camera phạt nguội**, và điều khiển nhạc đang phát.
   - **Chế độ Đầy đủ (`FULL_MODE`):** Khi bật Shizuku, cho phép chạy mọi ứng dụng Android cài trên điện thoại (Vietmap Live, GSpeed, Google Maps, YouTube/ReVanced, Zalo, Spotify…) và **chia 1–4 màn hình cùng lúc** với cảm ứng đa điểm chính xác vào từng ô.
3. **Bảng lái VIP cá nhân hóa cho VinFast Limo Green:** Hiển thị xe Limo Green, biển số Việt Nam tùy biến (biển trắng/vàng + cờ VN), đồng hồ tốc độ thực, thời tiết, tự chuyển giao diện Sáng/Tối.
4. **Thân thiện với Ngân hàng/VNeID & HyperOS 4 (Android 17):** Có lối thoát 1 chạm sang Chế độ Ngân hàng (Quick Settings Tile + Widget), có lớp phủ đen OLED giữ màn hình ảo luôn hoạt động trên Android 17, và màn hình tự kiểm tra điều kiện trước khi ra xe.
5. **Quy trình build không nặng máy cá nhân:** Lưu mã nguồn bằng Git tại `D:\limoplay` và tự động biên dịch/đóng gói APK + chạy test qua **GitHub Actions**.

### Ngoài phạm vi (Non-Goals)
- **Không** xây dựng backend server, hệ thống đăng nhập tài khoản, thanh toán (VietQR/PayPal), bản quyền hay cập nhật OTA thương mại.
- **Không** tối ưu để phát hành lên Google Play Store.
- **Không** hỗ trợ iOS / Apple CarPlay.
- **Không** hỗ trợ điều khiển núm xoay cơ học cho xe không cảm ứng (Mazda/BMW…) vì màn zin Limo Green đã là cảm ứng đa điểm.
- **Không** tích hợp VTV Go hay trình duyệt WebView trong `SAFE_MODE` (giữ `SAFE_MODE` tinh gọn, ổn định tối đa).
- **Không** làm kho 40 mẫu xe 3D đại trà — chỉ tập trung hoàn thiện xuất sắc cho **VinFast Limo Green** (và cho phép người dùng nạp ảnh PNG tùy ý từ máy).

### Ranh giới thất bại (Anti-Goals — thất bại dù app vẫn chạy)
- Bắt buộc người dùng phải **Root máy** hoặc bật **Accessibility Service (Dịch vụ Trợ năng)** — vì vi phạm trực diện tiêu chuẩn kiểm tra của App Ngân hàng/VNeID theo Thông tư 77/2025/TT-NHNN.
- Làm văng/khóa App Ngân hàng hoặc VNeID mà không có cách tắt nhanh Developer Options trong 1–2 giây.
- Màn hình xe bị đen/đóng băng trên **Android 17 / HyperOS 4** sau 30–60 giây khi màn hình điện thoại Xiaomi tự tối đi.
- Chạm cảm ứng trên màn hình 10.1" bị lệch tọa độ hoặc không kéo/cuộn được khi đang chia 2–4 màn hình.
- Mất kết nối USB toàn phần làm sập màn hình xe khi Shizuku vô tình dừng giữa đường (phải tự hạ mềm về `SAFE_MODE`).

---

## 3. Các hướng kiến trúc đã cân nhắc (Approaches)

Trước khi chốt thiết kế, 3 hướng kiến trúc đã được phân tích cùng người dùng:

1. **Hướng 1 — Song chế độ (Hybrid `SAFE_MODE` + `FULL_MODE`) trên chính máy Xiaomi HyperOS 4 *(ĐÃ CHỌN)*:**
   - *Cách làm:* Dùng chung lõi giao thức Android Auto (AAP over USB AOA) kế thừa từ `prototux/AARE`. Khi tắt Developer Options/Shizuku chạy `SAFE_MODE` (Presentation nội bộ, 0% ADB); khi cần mở Vietmap Live/app gốc và chia 1–4 màn hình thì bật Shizuku chạy `FULL_MODE` (1–4 `VirtualDisplay` + OpenGL ES Compositor + tiêm cảm ứng qua `IInputManager`).
   - *Đánh đổi:* Code phức tạp hơn Hướng 2, cần bật 1 lần `USB Debugging (Security Settings)` trên HyperOS 4 CN (Mi Account + SIM) và khởi động lại Shizuku sau khi reboot máy. Đổi lại đáp ứng 100% tính năng như TPlay trên đúng máy hiện có, và toàn bộ mã nguồn có thể cài thẳng sang máy phụ (Hướng 3) về sau mà không phải sửa kiến trúc.
2. **Hướng 2 — Chỉ làm Chế độ Sạch 100% Zero-ADB:**
   - *Đánh đổi:* Không bao giờ đụng Ngân hàng/VNeID, làm nhanh gấp 2–3 lần, nhưng **không mở được app Android gốc bên thứ ba** (như Vietmap Live, Zalo). Bị loại vì chưa đủ nhu cầu "giống TPlay".
3. **Hướng 3 — Cài bản Full trên 1 điện thoại Android phụ cắm cố định trên xe:**
   - *Đánh đổi:* Trải nghiệm như Android Box, máy chính sạch 100%, nhưng tốn thêm chi phí mua máy phụ. Có thể nâng cấp lên hướng này bất cứ lúc nào bằng chính file APK của Hướng 1.

---

## 4. Ràng buộc kỹ thuật & môi trường (Constraints)

### Ràng buộc từ VinFast Limo Green
- Màn hình zin 10.1" cảm ứng đa điểm, kết nối Android Auto có dây (USB AOA).
- Độ phân giải, mật độ điểm ảnh (DPI) và tốc độ khung hình (FPS) thực tế do đầu màn xe công bố qua gói `ServiceDiscoveryResponse` / `VideoConfiguration` của AAP. **Không hard-code độ phân giải**; giao diện Dock, Bảng lái và Compositor phải tự co giãn theo kích thước `width × height` đàm phán được (ưu tiên profile `1280×720@30fps` nếu đầu màn hỗ trợ nhiều profile để giữ máy mát và hình sắc nét; cho phép chỉnh lên `1920×1080@30fps` trong cài đặt).
- Kênh âm thanh: hỗ trợ 2 chế độ chọn được trong cài đặt — **(1) Tuyến qua Bluetooth xe (mặc định khuyên dùng)** để giảm tải USB và tận dụng âm thanh chuẩn khi dùng nhạc/Vietmap, hoặc **(2) Tuyến qua kênh Media Audio của AAP** (PCM/AAC) khi muốn nghe trọn vẹn qua cáp USB *(Quyết định kỹ thuật đề xuất: ở `SAFE_MODE` phát trực tiếp từ ExoPlayer/TTS ra AAP Audio Sink; ở `FULL_MODE` kế thừa cơ chế `AudioPlaybackCapture` có sẵn của `AARE`, cấp `PROJECT_MEDIA` qua Shizuku nếu chọn tuyến USB, nhưng mặc định vẫn khuyên dùng Bluetooth xe để tránh các app có DRM chặn ghi âm)*.

### Ràng buộc từ Xiaomi HyperOS 4 (Android 17 / API 37) & Thông tư 77/2025/TT-NHNN
- **Không có Google Android Auto `priv-app`:** Toàn bộ tầng USB AOA + mTLS kênh 0 + Protobuf AAP phải chạy độc lập trong app (không gọi API phụ thuộc `com.google.android.projection.gearhead`).
- **Chứng chỉ mTLS Android Auto:** Đầu màn zin yêu cầu bắt tay mutual TLS với chứng chỉ Android Auto chuẩn. App kế thừa cơ chế nạp/tải chứng chỉ có sẵn của `AARE` và script trích xuất trên PC (`extract_key.py` đi kèm `AARE`) để chuẩn bị chứng chỉ một lần từ máy tính, **không** cần viết thêm công cụ trích xuất APK riêng trên điện thoại *(Quyết định kỹ thuật đề xuất)*.
- **Đặc thù Android 17 (API 37) & HyperOS 4:**
  - Khai báo đầy đủ `foregroundServiceType` chặt chẽ của Android 17 (`connectedDevice|mediaPlayback|location`, và chỉ gắn `mediaProjection` khi người dùng chủ động chọn tuyến `AudioPlaybackCapture` ở `FULL_MODE`).
  - Android 17 tạm dừng/tắt `VirtualDisplay` rất gắt khi màn hình vật lý tắt hoặc vào Keyguard → bắt buộc duy trì **Lớp phủ đen OLED (`FLAG_KEEP_SCREEN_ON`)** + cơ chế giữ `VirtualDisplay` sống khi lái xe, đồng thời kiểm chứng hành vi thực tế của Shizuku (`dev.rikka.shizuku:api:13.1.5`) + `hiddenapibypass` (`6.2`) + `IInputManager.injectInputEvent` trên Android 17 ngay trong Pha 0.
  - Để Shizuku (`shell` UID) gọi `IInputManager.injectInputEvent` thành công trên HyperOS 4 CN, người dùng cần bật 1 lần mục `USB Debugging (Security Settings)` (yêu cầu đăng nhập Mi Account và lắp SIM).
  - HyperOS đóng băng nền gắt → cần bật `Autostart` + đặt pin `No restrictions` cho LimoPlay.
- **Chặn App Ngân hàng & VNeID (Thông tư 77/2025/TT-NHNN hiệu lực 01/03/2026):**
  - Tuyệt đối **không khai báo và không dùng Accessibility Service** trong toàn bộ dự án (khi nhập mã nguồn từ `prototux/AARE` phải **xóa hẳn** khai báo `<service android:name=".mirror.MirrorTouchService">` có `BIND_ACCESSIBILITY_SERVICE` trong `AndroidManifest.xml`, đồng thời đổi `android:authorities` của `CarControlProvider` sang `${applicationId}.car` và tắt `UPDATE_CHECK` upstream).
  - Mọi tính năng `FULL_MODE` đều tùy chọn bật/tắt; tắt Developer Options thì app lập tức vận hành sạch ở `SAFE_MODE`.

### Nền tảng phát triển & CI/CD
- **Ngôn ngữ & UI (đã chốt với người dùng):** **100% Kotlin + Jetpack Compose** (không dùng Flutter để tránh tầng `MethodChannel`, giảm tải GPU/RAM và tránh rủi ro `PlatformView` lồng trong `VirtualDisplay` off-screen).
- **Nền tảng mã nguồn gốc *(Quyết định kỹ thuật đề xuất)*:** Fork và mở rộng trực tiếp từ [`prototux/AARE`](https://github.com/prototux/AARE) (GPL-3.0). AARE đã cập nhật sẵn: `AGP 9.5.3`, `Gradle 9.9.3`, `Kotlin 2.5.0`, `Compose BOM 2026.09.00`, `compileSdk/targetSdk = 37` (Android 17), `Media3 ExoPlayer 1.11.1`, `Shizuku 13.1.5`, `hiddenapibypass 6.2`, và module giả lập `:headunit` + `paparazzi`.
- **SDK mục tiêu:** `minSdk = 28`, `compileSdk = 37`, `targetSdk = 37`.
- **Quản lý mã nguồn & Build tự động (đã chốt với người dùng):**
  - Kho Git cục bộ đặt tại `D:\limoplay` (nhánh chính `main`), giữ tách biệt module `:aap` để dễ kéo bản vá từ upstream `AARE`.
  - **GitHub Actions CI (`.github/workflows/ci.yml`):** Chạy trên `ubuntu-latest` + Temurin JDK 21 + `gradle/actions/setup-gradle` cho mỗi lần push/PR — chạy unit test (`:aap:test :app:testDebugUnitTest :headunit:test`), biên dịch `:app:assembleDebug` và tải lên artifact `limoplay-debug.apk` (kèm bản desktop head unit `:headunit:installDist`) để tải thẳng về cài trên điện thoại Xiaomi.
  - **GitHub Actions Release (`.github/workflows/release.yml`):** Khi đẩy tag `v*`, tự động build APK release có ký bằng GitHub Repository Secrets (`LIMOPLAY_KEYSTORE_BASE64`, mật khẩu, alias — fallback sang debug APK nếu chưa nạp keystore) và xuất bản thẳng lên GitHub Releases kèm `SHA256SUMS`.

---

## 5. Kiến trúc hệ thống chi tiết

```text
+-------------------------------------------------------------------+
|                     VinFast Limo Green (10.1" Touch)              |
|            USB AOA <-> mTLS (Ch 0) <-> AAP Channels               |
|    [Video H.264]  [Audio PCM/AAC]  [Touch Input]  [Car Sensors]   |
+---------------------------------^---------------------------------+
                                  |
+---------------------------------v---------------------------------+
|                 LimoPlay App (Xiaomi HyperOS 4 / Android 17)      |
|                                                                   |
|  1. Tầng Giao thức (`:aap` kế thừa prototux/AARE)                 |
|     - UsbAccessory Transport (model="Android Auto")               |
|     - mTLS + Protobuf Session + MediaCodec H.264 Encoder          |
|     - Sensor Receiver (Car Speed, NightMode, DrivingStatus)       |
|                                                                   |
|  2. Tầng Điều phối Chế độ (SessionModeController)                 |
|     |-- [SAFE_MODE: Shizuku TẮT / Dev Options TẮT]                |
|     |     - Private VirtualDisplay (0% ADB, 0% Accessibility)     |
|     |     - Jetpack Compose Presentation -> MediaCodec Surface    |
|     |     - Touch đi thẳng Presentation.dispatchTouchEvent()      |
|     |     - Nội dung: Bảng lái VIP + YouTube Native (ExoPlayer)   |
|     |                 + MapLibre (Cảnh báo tốc độ/Biển báo/Cam)   |
|     |                 + MediaSession Controller                   |
|     |                                                             |
|     |-- [FULL_MODE: Shizuku BẬT]                                  |
|           - Shizuku VirtualDisplay Manager (1..4 VirtualDisplays) |
|           - OpenGL ES 3.0 Compositor (SurfaceTexture 1..4 + Dock  |
|             + VIP Overlay -> MediaCodec InputSurface @ 30fps)     |
|           - TouchRouter: ánh xạ tọa độ màn 10.1" -> displayId     |
|             và tiêm đa điểm qua IInputManager.injectInputEvent    |
|           - App Launcher & Layout Restorer (am start --display)   |
|                                                                   |
|  3. Tầng Giao diện Điện thoại & Sinh tồn HyperOS 4 / Ngân hàng    |
|     - Pre-drive Checklist (5 chỉ báo trạng thái)                  |
|     - Banking Mode Quick Settings Tile + Home Widget              |
|     - OLED Black Overlay (chạm đúp mở sáng, chống Android 17 ngủ) |
|     - Quản lý dữ liệu Camera/Tốc độ (OSM / Import GeoJSON, CSV)   |
|     - Tùy chỉnh Biển số / Ảnh Limo Green / Bố cục / Bitrate       |
+-------------------------------------------------------------------+
```

### 5.1. Cơ chế chuyển đổi `SAFE_MODE` ↔ `FULL_MODE`
- Khi cắm cáp USB vào xe, `SessionModeController` kiểm tra `Shizuku.pingBinder()` và quyền `Shizuku.checkSelfPermission()`:
  - Nếu **Shizuku không hoạt động hoặc chưa cấp quyền** → tự khởi động thẳng ở `SAFE_MODE` (không báo lỗi chặn màn hình, lên Bảng lái VIP ngay lập tức).
  - Nếu **Shizuku đang hoạt động** → khởi động ở `FULL_MODE` theo bố cục gần nhất người dùng đã chọn.
- **Tự hạ mềm an toàn (Graceful Fallback):** Nếu đang ở `FULL_MODE` mà binder Shizuku bị ngắt kết nối đột ngột, phiên USB/AAP với màn hình xe **không bị ngắt**; renderer tự chuyển nguồn `MediaCodec` sang `SAFE_MODE` kèm thông báo gọn trên thanh Dock.

### 5.2. Thiết kế `SAFE_MODE` (Sạch 100% với Ngân hàng & VNeID)
- Dùng `DisplayManager.createVirtualDisplay(...)` với cờ `VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY` gắn vào `InputSurface` của `MediaCodec`.
- Gắn `Presentation` dựng toàn bộ giao diện bằng **Jetpack Compose** — cảm ứng từ AAP đi trực tiếp vào `Presentation.dispatchTouchEvent(MotionEvent)`.
- **3 module nội bộ tích hợp sẵn:**
  1. **Bảng lái VIP Limo Green** (xem mục 5.4).
  2. **Trình xem YouTube Native sạch quảng cáo:** Dùng `AndroidX Media3 (ExoPlayer)` kết hợp `NewPipeExtractor` (tách stream trực tiếp không qua quảng cáo), giao diện ngang tối ưu bấm khi lái xe (tìm kiếm bằng bàn phím trên màn xe + gửi từ khóa/link nhanh từ điện thoại; cột Video tiếp theo, chạm đúp tua ±10s, chọn chất lượng 480p/720p/1080p, Lịch sử & Yêu thích lưu cục bộ trong Room/DataStore, **tiếp tục phát âm thanh nền** khi chuyển về Bảng lái hoặc Bản đồ). *(Quyết định kỹ thuật đề xuất: tìm kiếm giọng nói tiếng Việt qua mic xe AAP để sang Pha 3 như tùy chọn nâng cao vì HyperOS CN mặc định dùng XiaoAI tiếng Trung và thường thiếu Google Speech Services).*
  3. **Bản đồ `MapLibre Android SDK` + Lớp cảnh báo tốc độ, biển báo & camera phạt nguội:**
     - **Hiển thị lái xe:** Render 60fps native, tự xoay theo hướng xe (`heading-up`), nghiêng 3D (pitch ~45°), tự chuyển style Sáng/Tối theo giờ hoặc tín hiệu xe, hỗ trợ tile vector trực tuyến (OpenFreeMap/OSM) và cache/bản đồ ngoại tuyến (`PMTiles`/`MBTiles`) cho vùng sóng yếu/hầm. *(Quyết định kỹ thuật đề xuất: trong `SAFE_MODE` tập trung vào live-location + tốc độ + cảnh báo giao thông; khi cần dẫn đường từng ngã rẽ chính xác cao tại VN thì bật `FULL_MODE` dùng Vietmap Live / Google Maps).*
     - **Động cơ cảnh báo tốc độ & camera (`SpeedAlertEngine`):**
       - Lưu cơ sở dữ liệu điểm/đoạn cảnh báo trong **Room/SQLite** (chỉ mục không gian theo lưới tọa độ / bounding box để truy vấn < 5ms).
       - **3 nguồn dữ liệu kết hợp:** (a) gói dữ liệu nền `maxspeed` & `speed_camera` trích xuất từ OpenStreetMap Việt Nam; (b) **Import file cộng đồng** định dạng `GeoJSON` hoặc `CSV` ngay trên app điện thoại; (c) **Nút 1 chạm "Ghim điểm" ngay trên màn hình xe** (chọn nhanh: Camera phạt nguội / Biển 50 / 60 / 80 / 90 / Khu dân cư) để tự xây kho dữ liệu chuẩn trên các cung đường quen thuộc.
       - **Cơ chế cảnh báo thông minh:** So khớp khoảng cách + góc hướng di chuyển (`bearing` ±45° để tránh báo nhầm chiều ngược lại); hiện biển báo tốc độ giới hạn, đếm ngược khoảng cách tới camera (500m → 200m), nháy viền đỏ khi tốc độ thực vượt ngưỡng (+0/+5 km/h tùy chỉnh) và phát âm thanh cảnh báo tiếng Việt đóng gói sẵn (file âm thanh/TTS cục bộ, không cần mạng).
     - **Thẻ điều khiển nhạc:** Đọc từ `MediaSessionManager` (phát/dừng/qua bài cho Spotify, Zing MP3, Apple Music đang mở trên máy). *(Lưu ý: `NotificationListenerService` là quyền chuẩn, không phải Accessibility Service; nếu tắt quyền này thì thẻ nhạc tự ẩn gọn).*

### 5.3. Thiết kế `FULL_MODE` (Chia 1–4 màn hình & Mở mọi app)
- **Tạo & quản lý VirtualDisplay (`VirtualDisplayPool`):**
  - Tạo 1 đến 4 `VirtualDisplay` thông qua Shizuku (`shell` UID) với các cờ `VIRTUAL_DISPLAY_FLAG_PUBLIC | VIRTUAL_DISPLAY_FLAG_OWN_FOCUS | VIRTUAL_DISPLAY_FLAG_SUPPORTS_TOUCH`.
  - Kích thước mỗi `VirtualDisplay` khớp đúng tỷ lệ điểm ảnh của ô tương ứng trong bố cục (ví dụ trên canvas `1280×720` sau khi trừ Dock trái `72px` còn `1208×720`: bố cục `SPLIT_65_35` tạo Ô 1 = `785×720` và Ô 2 = `423×720`), kèm DPI hạ nhẹ (180–220 dpi) để giao diện app điện thoại hiển thị thoáng, không bị chữ quá to trên màn 10.1".
  - Chặn Android 17 / HyperOS 4 tắt màn hình ảo bằng `WakeLock` từng phần, vòng giữ khung hình sống và lớp phủ đen OLED.
- **Ghép khung hình đa ô bằng `ILaunchHost` Multi-Slot + `TextureView` HWUI:**
  - Mở rộng `ILaunchHost.aidl` và `LaunchHostService.kt` để quản lý đồng thời tối đa 4 `VirtualDisplay` (`ConcurrentHashMap<Int, SlotDisplay>`) trong cùng 1 tiến trình Shizuku `UserService`, hỗ trợ cảm ứng đa điểm theo từng `slotId`.
  - Mỗi ô ứng dụng hiển thị qua `MultiAppSlotView` (`TextureView` bo góc chuẩn HWUI) lồng trực tiếp bên trong `ProjectionDisplay` / `LimoPlayCarRoot`, kế thừa trọn vẹn `CarSession`, `VideoWatch`, `BitrateController`, `CarPreviewActivity` và `ShellContext` Android 17 của AARE.
- **Định tuyến cảm ứng đa điểm (`TouchRouter`):**
  - Quy đổi tọa độ chuẩn hóa từ AAP `TouchEvent` sang tọa độ pixel trên canvas `(cx, cy)`.
  - Kiểm tra hit-test theo thứ tự ưu tiên: (1) Popup/App Drawer/Dock Overlay → chuyển vào `Presentation` nội bộ; (2) Ô ứng dụng `slot[i]` chứa `(cx, cy)` → chuẩn hóa lại `lx = (cx - slot.left) * slot.vdWidth / slot.width`, `ly = (cy - slot.top) * slot.vdHeight / slot.height`, đóng gói đầy đủ `ACTION_DOWN / MOVE / UP / POINTER_DOWN / POINTER_UP` gắn `MotionEvent.setDisplayId(slot.displayId)` rồi tiêm bất đồng bộ qua Binder `IInputManager.injectInputEvent(..., INJECT_INPUT_EVENT_MODE_ASYNC)`.
  - Giữ trạng thái `activeTouchSlotId` theo từng `pointerId` để thao tác vuốt/kéo bản đồ không bị đứt nếu tay trượt nhẹ qua mép ô.
- **Khởi chạy & lưu nhớ ứng dụng:**
  - Dùng lệnh/Binder qua Shizuku (`am start --display <id> -n <pkg>/<activity>`) để mở ứng dụng đích vào đúng ô; bỏ qua lỗi một số app khóa DRM (`FLAG_SECURE` như Netflix có thể hiển thị màn đen — ghi nhận rõ là giới hạn hệ điều hành Android).
  - Lưu danh sách app yêu thích và cấu hình app theo từng bố cục trong `DataStore` để lần cắm xe sau tự khôi phục.

### 5.4. Giao diện trên màn hình xe (Car UI) & Kiến trúc UI mở rộng dạng Plugin

#### Định hướng thiết kế (`unslop` Direction)
- **Tính cách:** Điềm tĩnh, chuẩn xác, ấm nhẹ ban ngày — sâu dịu, chống chói ban đêm.
- **Chất liệu (World):** Ánh sáng kính lái xe điện đô thị; toàn bộ khung viền, nút bấm, chữ và thanh Dock giữ trung tính tĩnh lặng (*quiet chrome*), chỉ dùng viền hairline `8%`, **không dùng viền neon, gradient tím/đa sắc hay bóng phát sáng màu**.
- **Điểm nhấn (Moments):** Chỉ 2 vùng mang màu sắc & chất liệu giàu chi tiết: **(1) Hình xe VinFast Limo Green + biển số Việt Nam** ở thẻ trái, và **(2) Bản đồ sống 60fps / Video đang phát**.
- **Dấu ấn riêng (Signature):** Biển số Việt Nam đóng khung sắc nét + 1 chấm trạng thái chế độ duy nhất ở góc phải thanh Dock (`xanh lá = Sạch` / `hổ phách = Full`) + biển giới hạn tốc độ chỉ đổi đỏ khi vượt ngưỡng.
- **Quy chuẩn công thái học ô tô 10.1":** Lưới khoảng cách chuẩn `4dp` (`4, 8, 12, 16, 20, 24`), vùng chạm tối thiểu `44–48dp`, bo góc lồng nhau (`inner = outer - padding`, ví dụ thẻ ngoài `20dp` - padding `12dp` → khung con `8dp`; Dock ngoài `18dp` - padding `8dp` → nút `10dp`), tương phản chữ `≥ 4.5:1` cho cả chế độ Ngày (**Warm Light**) và Đêm (**Graphite Dark**), dùng `tabular-nums` cho tốc độ/giờ/quãng đường, không lặp giờ ở 2 nơi, và 1 đường cong chuyển động duy nhất `cubic-bezier(0.22, 1, 0.36, 1)`.

#### Kiến trúc UI 4 lớp mở rộng (dễ bổ sung Bảng lái / Widget về sau)
Toàn bộ UI màn hình xe tách biệt hoàn toàn khỏi tầng USB/AAP/Shizuku qua 1 luồng trạng thái bất biến `CarUiState`:
1. **`CarThemeTokens`:** Bộ màu trung tính Ngày/Đêm, thang spacing `4dp`, nested radius, typography `tabular-nums`, đường cong motion duy nhất. Thêm bảng màu mới chỉ cần khai báo 1 `CarPalette`.
2. **`DashboardLayoutSpec` & `SlotRect`:** Mọi Bảng lái và bố cục chia màn hình đều khai báo tọa độ vùng hiển thị chuẩn hóa (`0f..1f`) và vị trí thanh Dock (`BOTTOM_DOCK` mặc định theo ảnh mẫu, hoặc `LEFT_DOCK` tùy chọn trong cài đặt). `CarFrameCompositor` (OpenGL ES) và `TouchRouter` đọc trực tiếp từ `List<SlotRect>` nên không bao giờ phải sửa tầng lõi khi thêm bố cục mới.
3. **`DashboardRegistry` & `WidgetRegistry` (Plugin):** Mỗi Bảng lái là 1 file Kotlin implement `CarDashboardPlugin` (`id`, `name`, `slotSpecs`, `@Composable OverlayContent(state, actions)`); mỗi Widget nhỏ (Xe Limo Green, Biển số, Tốc độ & Biển giới hạn, Hành trình Trip, Thời tiết, Mini Media Player…) là 1 `@Composable` độc lập. Trong `FULL_MODE`, lớp Compose Overlay vẽ nền + thẻ trái + thanh Dock và **đục lỗ trong suốt (`BlendMode.Clear`)** đúng vùng `SlotRect` để OpenGL ES lồng `VirtualDisplay` (YouTube/Vietmap) khớp bo góc bên trong.
4. **Kiểm thử hình ảnh tự động (`Paparazzi`):** Dùng sẵn `Paparazzi` của AARE xuất ảnh PNG từng Bảng lái (Ngày & Đêm ở `1280×720`) trên JVM/CI mỗi lần chỉnh sửa UI.

#### Thanh Dock nổi (mặc định nằm ngang dưới đáy ~15% chiều cao, có tùy chọn Dock trái)
- **Trái Dock:** 5 nút lối tắt kích thước chạm `≥ 48dp` (Home/Bảng lái, Chia màn hình 1–4 ô, Bản đồ, Media/YouTube, App Drawer / Cài đặt nhanh + nút Back).
- **Giữa Dock:** Mini Media Player gọn (ảnh bìa album + 3 nút `|<` `>` `>|` chuẩn chạm lớn).
- **Phải Dock:** Giờ hiện tại (hiển thị duy nhất tại đây, không lặp trên thẻ trái) + Wi-Fi/Pin + 1 chấm trạng thái chế độ (`Xanh lá = Sạch`, `Hổ phách = Full`) + nút chuyển nhanh Ngày/Đêm.

#### 3 Bảng lái VIP tinh tuyển (cài sẵn, dễ bổ sung mẫu thứ 4+ qua `DashboardRegistry`)
1. **VIP Showroom Limo Green (3 thẻ kính mờ + Dock đáy — mặc định):**
   - *Thẻ trái (28%):* Dòng đầu hiện thời tiết + nhiệt độ + biển giới hạn tốc độ từ `SpeedAlertEngine` (bỏ lặp giờ, bỏ nhãn quảng cáo thừa); số tốc độ lớn `tabular-nums`; hình xe **VinFast Limo Green** nền trong suốt (có sẵn mặc định + cho phép chọn ảnh riêng); **Biển số dài Việt Nam tùy biến** (trắng/vàng + cờ VN); dòng hành trình `Trip: xx.x km · xh xxm`.
   - *Thẻ giữa (34%):* Ở `SAFE_MODE` chạy trình phát **YouTube Native** sạch (video + nút điều khiển lớn, bỏ 2 thumbnail nhỏ gây rối); ở `FULL_MODE` là **ô app tự chọn** (YouTube, ReVanced, Spotify, Zing MP3…).
   - *Thẻ phải (38% — ưu tiên rộng nhất cho bản đồ):* Ở `SAFE_MODE` chạy **MapLibre + cảnh báo tốc độ/camera** (kèm nút 1 chạm Ghim điểm); ở `FULL_MODE` là **ô Bản đồ tự chọn** (Vietmap Live, GSpeed, Google Maps).
   - *Tự chuyển giao diện:* Sáng (**Warm Light**) 06:00–18:00 và Tối (**Graphite Dark** chống chói kính lái) 18:00–06:00, hoặc tự đồng bộ theo tín hiệu `NightMode` từ xe.
2. **Minimal Luxury:** Nền tối Graphite – vàng champagne, bản đồ lớn 65% + cụm tốc độ/biển cảnh báo & thẻ nhạc 35%.
3. **Map HUD:** Bản đồ tràn viền 100% vùng nội dung + 2 cụm tròn tốc độ/giới hạn tốc độ nổi bán trong suốt (1 chạm ẩn/hiện) + nút ghim camera.

### 5.5. Giao diện điện thoại & Bộ công cụ Sinh tồn HyperOS 4 / Ngân hàng
1. **Trang chủ — Pre-drive Checklist (5 đèn báo trạng thái):**
   - Chứng chỉ AA (Đã nạp / Chưa nạp).
   - Trạng thái Chế độ (`Sạch — An toàn Ngân hàng` hoặc `Đầy đủ — Shizuku sẵn sàng`).
   - Cấu hình pin & Tự khởi chạy HyperOS 4 (`No restrictions` + `Autostart`).
   - Tuyến âm thanh (Bluetooth xe / AAP USB).
   - Trạng thái kết nối xe (Đã cắm / Chờ cáp USB).
2. **Nút 1 chạm "Chế độ Ngân hàng" (Quick Settings Tile + Home Widget):**
   - Hiển thị rõ 2 trạng thái: `An toàn (Dev OFF)` / `Full (Dev ON)`.
   - Khi bấm chuyển về **An toàn (Ngân hàng)**: tự động ngắt kết nối Shizuku/dọn `VirtualDisplay`, sau đó thử gọi `Settings.Global.putInt(cr, DEVELOPMENT_SETTINGS_ENABLED, 0)` (nếu đã cấp quyền `WRITE_SECURE_SETTINGS` 1 lần qua PC); nếu HyperOS 4 chặn hoặc chưa cấp quyền thì lập tức mở thẳng trang Cài đặt Nhà phát triển (`Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS`) để người dùng gạt tắt trong 1 chạm.
   - Khi bấm chuyển sang **Full (Lên xe)**: mở nhanh Cài đặt Nhà phát triển / Wireless Debugging & mở ứng dụng Shizuku để kích hoạt lại.
3. **Lớp phủ màn hình đen OLED (Driving Screen Dimmer):**
   - Tự kích hoạt khi bắt đầu phiên USB (có công tắc tắt nếu không muốn): mở Activity/Overlay đen tuyền `#000000`, bật `FLAG_KEEP_SCREEN_ON`, giảm độ sáng cửa sổ về `0.01f` — đặc biệt quan trọng trên Android 17 để tránh bị ngắt `VirtualDisplay`.
   - Chặn chạm đơn chống bấm nhầm khi để điện thoại trong hộc; chạm đúp 2 lần để tạm mở sáng màn hình; tự khôi phục độ sáng gốc khi rút cáp USB.
4. **Quản lý dữ liệu cảnh báo giao thông & Cài đặt cá nhân hóa:**
   - Import/Export file điểm cảnh báo (`GeoJSON` / `CSV`), xem/sửa/xóa các điểm tự ghim, chỉnh ngưỡng cảnh báo tốc độ (+0/+5 km/h) và khoảng cách báo camera (300m/500m).
   - Nhập biển số Limo Green (chữ số + màu trắng/vàng), chọn ảnh xe & ảnh nền, chọn app mặc định từng ô, cấu hình video (`720p@30fps` mặc định / `1080p@30fps`, bitrate `4–6 Mbps`), chọn chế độ Sáng/Tối (Theo xe / Theo giờ / Thủ công).

### 5.6. Cơ chế thu thập & xuất file log lỗi (Crash & Diagnostic Log Exporter)
- **Bắt lỗi toàn cục (`CrashLogger`):** Cài đặt `Thread.setDefaultUncaughtExceptionHandler` ngay trong `AareApp.onCreate()` để lưu stacktrace vào `filesDir/crashes/crash-<timestamp>.log` (giữ tối đa 10 file gần nhất) trước khi chuyển tiếp cho hệ thống; đồng thời cung cấp `CrashLogger.recordError(tag, msg, throwable)` ghi ring buffer `errors.log` cho mọi lỗi bắt được trong lúc chạy (Shizuku ngắt, `NewPipeExtractor` lỗi, `MapLibre` lỗi tải style, `SecurityException`…).
- **Đóng gói 1 chạm thành file `.zip` (`DiagnosticBundleExporter`):** Gom `summary.txt` (thông số HyperOS 4 / Android 17, `SpikeDiagnostics`, cấu hình không nhạy cảm), thư mục `crashes/`, `connection.log` (`DiagLog`), `devlog.txt` (`DevLog`), và 800 dòng `logcat` mới nhất (đã che thông tin nhạy cảm qua `LogRedactor`).
- **Chia sẻ & lưu trữ:** Hỗ trợ **Chia sẻ trực tiếp** qua `FileProvider` (`${applicationId}.fileprovider` + `Intent.ACTION_SEND`) hoặc **Lưu về máy** qua SAF (`CreateDocument("application/zip")`), kèm banner cảnh báo ngay trên màn hình chính khi phát hiện có file crash từ phiên trước.

---

## 6. Lộ trình triển khai & Kiểm chứng theo 4 giai đoạn

Mỗi giai đoạn đều được build APK tự động qua **GitHub Actions** tại `D:\limoplay` để tải về cài trực tiếp lên máy Xiaomi HyperOS 4 và kiểm chứng trên xe (sau khi test trên PC với AARE Desktop Head Unit):

- **Pha 0 — Bootstrap Repo, GitHub Actions & Hardware Spike (bắt buộc làm đầu tiên):**
  - Fork/nhập nền tảng `prototux/AARE` vào `D:\limoplay`, cấu hình Git + `.github/workflows/ci.yml` và `release.yml`, push lên GitHub để build ra bản APK đầu tiên hoàn toàn tự động.
  - Nạp chứng chỉ AA (dùng `extract_key.py` trên PC hoặc bộ nạp có sẵn của AARE), cài APK lên **Xiaomi HyperOS 4 (Android 17)** và cắm cáp USB vào **VinFast Limo Green**.
  - Mục tiêu xác nhận 5 điểm sống còn trước khi code mở rộng: (1) Đầu màn VinFast chấp nhận bắt tay USB AOA + mTLS, (2) cảm ứng 10.1" khớp chính xác, (3) ghi log thông số `VideoConfiguration` thực tế của đầu màn Limo Green, (4) kiểm tra tuyến âm thanh AAP vs Bluetooth, (5) kiểm chứng hành vi thực tế của `VirtualDisplay` trên Android 17, `WRITE_SECURE_SETTINGS`, Shizuku và App Ngân hàng & VNeID trên máy.
- **Pha 1 — MVP Chế độ Sạch (`SAFE_MODE`, Zero-ADB):**
  - Xây dựng 3 Bảng lái VIP Limo Green, thanh Dock cố định, trình xem YouTube Native sạch quảng cáo (`Media3 ExoPlayer` + `NewPipeExtractor`), bản đồ **MapLibre + `SpeedAlertEngine`** (cảnh báo tốc độ/biển báo/camera từ OSM + import GeoJSON/CSV + nút tự ghim trên xe), OLED Black Overlay và Pre-drive Checklist.
  - Kết quả: Dùng ngay hằng ngày trên xe mà tắt hoàn toàn Developer Options 100%.
- **Pha 2 — Chế độ Đầy đủ (`FULL_MODE`, Multi-App 1–4 ô):**
  - Tích hợp `Shizuku` VirtualDisplay Pool (1–4 ô), `CarFrameCompositor` (OpenGL ES 3.0), `TouchRouter` (`IInputManager.injectInputEvent` đa điểm), 5 bố cục chia màn hình, App Drawer và cơ chế tự hạ mềm về `SAFE_MODE`.
  - Kết quả: Mở Vietmap Live / GSpeed + YouTube / Google Maps / Zalo chia tối đa 4 màn hình mượt trên màn zin Limo Green.
- **Pha 3 — Tối ưu HyperOS 4 & Đánh bóng trải nghiệm:**
  - Quick Settings Tile + Home Widget "Chế độ Ngân hàng", tự khôi phục bố cục/app khi cắm cáp lại, tự chuyển Sáng/Tối theo tín hiệu xe/giờ, tối ưu nhiệt độ máy & tự reconnect khi ngắt/nổ máy lại, tùy chọn tìm kiếm giọng nói qua mic xe AAP.

---

## 7. Những phần để mở cho giai đoạn lập kế hoạch chi tiết (Left to the Builder)

- Cấu trúc module/package cụ thể khi tùy biến từ `prototux/AARE` (giữ nguyên tách biệt `:aap` để dễ kéo bản vá upstream).
- Thiết kế ViewModel / StateFlow nội bộ, lược đồ bảng Room cho lịch sử YouTube và cơ sở dữ liệu điểm cảnh báo `SpeedAlertEngine` (GeoJSON/CSV parser & chỉ mục tọa độ).
- Mã GLSL shader cụ thể cho hiệu ứng bo góc / viền phân tách ô trong `CarFrameCompositor`.
- Chi tiết đóng gói lời gọi `NewPipeExtractor`, bộ âm thanh TTS/WAV cảnh báo tiếng Việt, và nguồn tile vector mặc định cho MapLibre (OpenFreeMap / OSM).
