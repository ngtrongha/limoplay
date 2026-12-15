# Checklist kiểm chứng thực địa Pha 0 — Xiaomi HyperOS 4 + VinFast Limo Green

Tài liệu này dùng để kiểm chứng 5 điểm sống còn của nền tảng **LimoPlay** trên cặp thiết bị thực tế trước khi triển khai Pha 1 (`SAFE_MODE` UI/MapLibre/YouTube) và Pha 2 (`FULL_MODE` Multi-App).

---

## 1. Đẩy mã nguồn lên GitHub & tải `limoplay-debug.apk`
1. Tạo repo GitHub cá nhân (nên để **Private**), gắn remote và đẩy nhánh `main`:
   ```powershell
   git -C 'D:\limoplay' remote add origin https://github.com/<tai-khoan>/limoplay.git
   git -C 'D:\limoplay' push -u origin main
   ```
2. Vào tab **Actions → CI → Build and test**, chờ job xanh hoàn tất và tải artifact **`limoplay-debug-apk`** (`app-debug.apk`).

---

## 2. Chuẩn bị chứng chỉ mTLS Android Auto
Đầu màn zin VinFast yêu cầu bắt tay mutual TLS với chứng chỉ Android Auto chuẩn. Chọn 1 trong 2 cách:
- **Cách 1 (trên PC):** Chạy script `extract_key.py` có sẵn ở thư mục gốc `D:\limoplay` từ một file APK `com.google.android.projection.gearhead` tải về máy tính để lấy cặp cert/key, rồi chép vào điện thoại và nạp trong mục **Advanced → Phone certificates**.
- **Cách 2 (trong app):** Dùng mục tải/nạp chứng chỉ trong **Advanced → Phone certificates**.

---

## 3. Cấu hình trên điện thoại Xiaomi HyperOS 4 (Android 17)
1. Cài `app-debug.apk` vừa tải về (cho phép cài từ nguồn trình duyệt/quản lý tệp).
2. Vào **Cài đặt → Ứng dụng → LimoPlay**:
   - Bật **Tự khởi chạy (Autostart)**.
   - Mục **Tiết kiệm pin:** chọn **Không hạn chế (No restrictions)**.
3. **Khi test `SAFE_MODE` (không ADB):** Tắt hoàn toàn **Tùy chọn nhà phát triển (Developer Options)**.
4. **Khi test `FULL_MODE` / `WRITE_SECURE_SETTINGS`:**
   - Bật Developer Options → bật `USB Debugging` và `USB Debugging (Security Settings)` (cần đăng nhập Mi Account + lắp SIM).
   - Cài đặt & ghép đôi **Shizuku** qua Wireless Debugging.

---

## 4. Bảng ghi nhận kết quả thực địa trên VinFast Limo Green (10.1" cảm ứng)

Cắm cáp USB dữ liệu chất lượng tốt từ Xiaomi HyperOS 4 vào cổng USB dữ liệu của VinFast Limo Green và ghi lại kết quả:

| Hạng mục kiểm chứng | Kết quả mong đợi | Ghi chú thực tế trên xe |
|---|---|---|
| **1. Kết nối USB AOA + mTLS** | Màn hình Limo Green nhận diện thiết bị và lên giao diện LimoPlay (không báo lỗi chứng chỉ) | `[ ] Đạt  [ ] Lỗi:` |
| **2. Cảm ứng 10.1" đa điểm** | Chạm nút trên màn hình xe phản hồi đúng vị trí, không lệch tọa độ | `[ ] Đạt  [ ] Lỗi:` |
| **3. Thông số `VideoConfiguration`** | Ghi lại độ phân giải, FPS, DPI thực tế đọc từ **StatusCard** / **Car data** / **Advanced → Connection log** | `Width x Height @ FPS, DPI:` |
| **4. Tuyến âm thanh** | So sánh độ ổn định/trễ giữa **Bluetooth xe** và **AAP USB Audio** | `Bluetooth: ... / USB: ...` |
| **5. HyperOS 4 + Ngân hàng/VNeID** | Kiểm tra `VirtualDisplay` khi tắt/phủ đen màn hình; tắt Developer Options → mở App Ngân hàng & VNeID hoạt động bình thường | `[ ] Đạt  [ ] Lỗi:` |
