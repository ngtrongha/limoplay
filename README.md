# LimoPlay

Ứng dụng màn hình ô tô cá nhân (100% Kotlin + Jetpack Compose) dành riêng cho cặp **Xiaomi HyperOS 4 (Android 17, ROM nội địa Trung Quốc, không Root)** và **VinFast Limo Green (màn zin 10.1" cảm ứng, Android Auto có dây)**.

---

## Kiến trúc Song chế độ ("cần thì bật, không thì tắt")
- **`SAFE_MODE` (Chế độ Sạch — 0% ADB / 0% AccessibilityService):** Tắt hoàn toàn Developer Options & Shizuku để dùng App Ngân hàng & VNeID bình thường theo Thông tư 77/2025/TT-NHNN. Gồm Bảng lái VIP Limo Green, YouTube Native sạch quảng cáo, và bản đồ MapLibre cảnh báo tốc độ/biển báo/camera.
- **`FULL_MODE` (Chế độ Đầy đủ — Shizuku):** Khi cần mở Vietmap Live, GSpeed, Google Maps, Zalo và chia 1–4 màn hình cùng lúc thì bật Shizuku; tự hạ mềm về `SAFE_MODE` nếu Shizuku ngắt giữa đường.

---

## Build APK tự động qua GitHub Actions

Kho mã nguồn được cấu hình sẵn để build & chạy test tự động trên GitHub Actions (không cần cài Android SDK trên máy tính cá nhân):

1. Đẩy nhánh `main` lên kho GitHub cá nhân:
   ```powershell
   git -C 'D:\limoplay' remote add origin https://github.com/<tai-khoan>/limoplay.git
   git -C 'D:\limoplay' push -u origin main
   ```
2. Vào tab **Actions → CI → Build and test**, tải artifact **`limoplay-debug-apk`** (`app-debug.apk`) về cài trực tiếp lên điện thoại Xiaomi.
3. Để tạo bản **Release** có chữ ký riêng, thêm 4 GitHub Repository Secrets (`LIMOPLAY_KEYSTORE_BASE64`, `LIMOPLAY_KEYSTORE_PASSWORD`, `LIMOPLAY_KEY_ALIAS`, `LIMOPLAY_KEY_PASSWORD`) rồi đẩy tag khớp phiên bản (ví dụ `v0.1.0`). Nếu chưa nạp Secrets, workflow vẫn tự xuất bản APK debug-signed.

---

## Tài liệu dự án
- **Thiết kế kiến trúc đầy đủ:** [docs/superpowers/specs/2026-12-15-limoplay-design.md](docs/superpowers/specs/2026-12-15-limoplay-design.md)
- **Kế hoạch triển khai Pha 0:** [docs/superpowers/plans/2026-12-15-phase0-bootstrap-ci-spike.md](docs/superpowers/plans/2026-12-15-phase0-bootstrap-ci-spike.md)
- **Checklist kiểm chứng thực địa Pha 0:** [docs/phase0-spike-checklist.md](docs/phase0-spike-checklist.md)

---

## Bản quyền & Nguồn gốc (GPL-3.0)
LimoPlay kế thừa tầng giao thức Android Auto (`:aap`), bộ giả lập đầu màn (`:headunit`), công cụ trích xuất chứng chỉ (`extract_key.py`) và khung ứng dụng ban đầu từ dự án mã nguồn mở [`prototux/AARE`](https://github.com/prototux/AARE) theo giấy phép **GNU General Public License v3.0** (xem [LICENSE](LICENSE)).
