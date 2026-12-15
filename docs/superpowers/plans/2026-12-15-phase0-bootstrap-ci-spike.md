# LimoPlay Phase 0 Implementation Plan — Bootstrap Repo, GitHub Actions CI & Hardware Spike

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Nhập nền tảng `prototux/AARE` vào kho Git `D:\limoplay`, chuyển định danh sang `LimoPlay` (`com.personal.limoplay`) sạch 100% không có `AccessibilityService`, thiết lập GitHub Actions tự động build/test APK + release, và bổ sung bộ chẩn đoán Hardware Spike để kiểm chứng thực tế trên cặp **Xiaomi HyperOS 4 (Android 17) + VinFast Limo Green (10.1" cảm ứng)**.

**Architecture:** Kế thừa trực tiếp kho `prototux/AARE` (GPL-3.0) qua `git remote upstream` + `git merge --allow-unrelated-histories` để giữ nguyên module `:aap` (thuần Kotlin/Protobuf) dễ kéo bản vá upstream, giữ `namespace = "net.prototux.aare"` để không gãy import hiện có trong AARE, đồng thời đổi `applicationId` thành `com.personal.limoplay` và cô lập mọi mã nguồn mới của LimoPlay dưới package `com.personal.limoplay.*`. Vì máy Windows cục bộ chỉ có JDK 17 (không có Android SDK / `ANDROID_HOME`), mọi bước biên dịch APK Android và chạy unit test Android (`:app:testDebugUnitTest`, `:app:assembleDebug`) được xác minh tự động trên **GitHub Actions (`ubuntu-latest`, JDK 21, Gradle 9.9.3)**, kết hợp kiểm tra tĩnh/YAML/Manifest cục bộ trước khi push.

**Tech Stack:** Kotlin 2.5.0, Jetpack Compose (BOM 2026.09.00), AGP 9.5.3, Gradle 9.9.3, Shizuku API 13.1.5, Media3 1.11.1, Git, GitHub Actions (`actions/checkout`, `actions/setup-java`, `gradle/actions/setup-gradle`, `actions/upload-artifact`), JUnit 4.

**Spec:** [2026-12-15-limoplay-design.md](file:///D:/limoplay/docs/superpowers/specs/2026-12-15-limoplay-design.md)

---

## Scope Breakdown Note

Dự án LimoPlay được tách thành 4 kế hoạch triển khai độc lập (mỗi kế hoạch ra APK chạy/test được):
1. **Pha 0 (file này):** Bootstrap kho `D:\limoplay` từ AARE + GitHub Actions CI/Release + Hardware Spike chẩn đoán trên Xiaomi HyperOS 4 & VinFast Limo Green.
2. **Pha 1 (tạo sau khi Pha 0 xong):** `SAFE_MODE` MVP — Kiến trúc UI 4 lớp dạng Plugin (`unslop`), 3 Bảng lái VIP Limo Green với Dock đáy, YouTube Native sạch quảng cáo, MapLibre + `SpeedAlertEngine`, OLED Black Overlay & Pre-drive Checklist.
3. **Pha 2 (tạo sau khi Pha 1 xong):** `FULL_MODE` Multi-App — Shizuku `VirtualDisplayPool` (1–4 ô), `CarFrameCompositor` (OpenGL ES 3.0 + Compose cutout), `TouchRouter` (`IInputManager`), 5 bố cục chia màn hình & Graceful Fallback.
4. **Pha 3 (tạo sau khi Pha 2 xong):** Tối ưu HyperOS 4 — Quick Settings Tile + Home Widget Chế độ Ngân hàng, tự khôi phục bố cục/app, tự chuyển Sáng/Tối & tùy chọn giọng nói mic xe.

---

## Global Constraints

- Thư mục kho Git cục bộ: `D:\limoplay` (nhánh chính `main`), giữ remote `upstream` trỏ về `https://github.com/prototux/AARE.git`.
- Ngôn ngữ & UI: 100% Kotlin + Jetpack Compose (không Flutter).
- SDK Android: `minSdk = 28`, `compileSdk = 37`, `targetSdk = 37` (HyperOS 4 / Android 17).
- `applicationId = "com.personal.limoplay"`, tên hiển thị `LimoPlay`, giữ nguyên `namespace = "net.prototux.aare"` trong `app/build.gradle.kts` để tránh xung đột import với lớp upstream.
- Tuyệt đối **không khai báo `BIND_ACCESSIBILITY_SERVICE`** trong `AndroidManifest.xml` (tuân thủ Thông tư 77/2025/TT-NHNN cho App Ngân hàng & VNeID).
- Tuyệt đối không yêu cầu Root, không tích hợp module Magisk trong release workflow của LimoPlay.
- Build APK chính thông qua **GitHub Actions** (máy Windows cục bộ không yêu cầu cài Android SDK).
- Tắt `UPDATE_CHECK` trỏ về `prototux/AARE` (`UPDATE_CHECK = false` mặc định) để app không tự báo cài đè bản AARE upstream.

---

## Review Focus

1. **Rò rỉ `BIND_ACCESSIBILITY_SERVICE` từ upstream AARE:** `AndroidManifest.xml` của AARE khai báo `.mirror.MirrorTouchService`; nếu không xóa triệt để và ghim bằng test kiểm tra Manifest, app Ngân hàng/VNeID có thể gắn cờ APK — được ghim bởi `LimoPlayManifestAndConfigTest.manifestDeclaresNoAccessibilityService` trong Task 2.
2. **Xung đột `ContentProvider` authority khi đổi `applicationId`:** `CarControlProvider` trong AARE hard-code `android:authorities="net.prototux.aare.car"`; nếu không đổi sang `${applicationId}.car` và đồng bộ hằng số authority trong Kotlin, việc cài song song AARE và LimoPlay sẽ lỗi `INSTALL_FAILED_CONFLICTING_PROVIDER` — được ghim bởi `LimoPlayManifestAndConfigTest.manifestUsesDynamicProviderAuthorities` trong Task 2.
3. **Kế thừa `UPDATE_CHECK = true` dẫn tới cài nhầm APK AARE:** Nếu giữ mặc định của AARE, app sẽ kiểm tra release của `prototux/AARE` và nhắc cập nhật đè lên LimoPlay — được ghim bởi `LimoPlayManifestAndConfigTest.upstreamUpdateCheckIsDisabledByDefault` trong Task 2.
4. **Mất quyền Android 17 hoặc lệch phiên bản tag release trong CI:** Thiếu `ACCESS_LOCAL_NETWORK` / `FOREGROUND_SERVICE_CONNECTED_DEVICE` trên Android 17 làm gãy kết nối, hoặc tag `v0.1.0` không khớp `versionName`/`versionCode` làm fail `.github/workflows/release.yml` — được ghim bởi bước kiểm tra Manifest & YAML trong Task 2 và Task 3.
5. **Dữ liệu chẩn đoán Hardware Spike thiếu/null trên Android 17 hoặc khi Shizuku tắt:** Nếu `SpikeDiagnostics` giả định Shizuku luôn bật hoặc độ phân giải AAP khác null, màn hình/log chẩn đoán sẽ crash khi chạy ở `SAFE_MODE` — được ghim bởi `SpikeDiagnosticsTest` trong Task 4.

---

## File Structure

| File | Trách nhiệm |
|---|---|
| `D:\limoplay\` (toàn bộ cây từ `prototux/AARE`) | Kế thừa nền tảng giao thức `:aap`, ứng dụng `:app`, giả lập `:headunit` và `extract_key.py` giữ nguyên lịch sử upstream. |
| `D:\limoplay\app\build.gradle.kts` | Chuyển `applicationId` → `com.personal.limoplay`, `minSdk = 28`, `versionCode = 100`, `versionName = "0.1.0"`, tắt `UPDATE_CHECK` mặc định, đổi biến keystore sang `LIMOPLAY_KEYSTORE*`. |
| `D:\limoplay\app\src\main\AndroidManifest.xml` | Xóa hoàn toàn `<service android:name=".mirror.MirrorTouchService">` (`BIND_ACCESSIBILITY_SERVICE`), đổi `CarControlProvider` authority sang `${applicationId}.car`, bổ sung quyền `FOREGROUND_SERVICE_MEDIA_PLAYBACK` sẵn sàng cho Pha 1. |
| `D:\limoplay\app\src\main\res\values\strings.xml` | Đổi `app_name` từ `AARE` sang `LimoPlay`. |
| `D:\limoplay\app\src\main\java\net\prototux\aare\host\CarControlProvider.kt` *(chỉ sửa nếu có hard-code authority)* | Đọc authority động từ `BuildConfig.APPLICATION_ID + ".car"` thay vì chuỗi cứng `"net.prototux.aare.car"`. |
| `D:\limoplay\app\src\test\java\com\personal\limoplay\LimoPlayManifestAndConfigTest.kt` | Unit test ghim các ràng buộc không `AccessibilityService`, authority động, `applicationId` và `UPDATE_CHECK = false`. |
| `D:\limoplay\.github\workflows\ci.yml` | Chạy unit test (`:aap:test`, `:app:testDebugUnitTest`, `:headunit:test`), build `:app:assembleDebug` + `:headunit:installDist`, tải lên artifact `limoplay-debug-apk`, hỗ trợ thêm `workflow_dispatch`. |
| `D:\limoplay\.github\workflows\release.yml` | Build & phát hành `limoplay-<version>.apk` (ký bằng `LIMOPLAY_KEYSTORE_*` secrets hoặc fallback debug) + `limoplay-headunit-<version>.zip` + `SHA256SUMS` khi push tag `v*` (bỏ phần Magisk root). |
| `D:\limoplay\app\src\main\java\com\personal\limoplay\spike\SpikeDiagnostics.kt` | Bộ mô hình & định dạng báo cáo Hardware Spike (5 chỉ số: Android/HyperOS, Shizuku, Developer Options, AAP `VideoConfiguration`, tuyến âm thanh) để sao chép/ghi log ngay khi test trên VinFast Limo Green. |
| `D:\limoplay\app\src\test\java\com\personal\limoplay\spike\SpikeDiagnosticsTest.kt` | Unit test kiểm chứng `SpikeDiagnostics` cho cả trạng thái `SAFE_MODE` (Shizuku tắt, chưa có `VideoConfiguration`) và `FULL_MODE` (đã đàm phán `1280×720@30fps`). |
| `D:\limoplay\docs\phase0-spike-checklist.md` | Hướng dẫn từng bước thực địa: đẩy repo lên GitHub tải `limoplay-debug.apk`, trích xuất chứng chỉ AA bằng `extract_key.py`, cài lên Xiaomi HyperOS 4, cắm cáp vào VinFast Limo Green và điền bảng đo 5 thông số thực tế. |
| `D:\limoplay\README.md` | Thay README gốc AARE bằng tài liệu tổng quan **LimoPlay** (ghi nhận bản quyền GPL-3.0 từ `prototux/AARE`), hướng dẫn build qua GitHub Actions và link tới spec + checklist Pha 0. |

---

### Task 1: Import nền tảng `prototux/AARE` vào `D:\limoplay` qua Git upstream

**Files:**
- Modify/Import: `D:\limoplay\` (merged tree from `https://github.com/prototux/AARE.git`, branch `main`)
- Preserve intact: `D:\limoplay\docs\superpowers\specs\2026-12-15-limoplay-design.md`, `D:\limoplay\docs\superpowers\plans\2026-12-15-phase0-bootstrap-ci-spike.md`

**Interfaces:**
- Consumes: Kho Git `D:\limoplay` (đã có nhánh `main` chứa design spec & plan này).
- Produces: Kho Git `D:\limoplay` đã chứa đầy đủ 4 module upstream (`:aap`, `:app`, `:headunit`, `:xposed`), `gradlew`, `extract_key.py`, và remote `upstream` trỏ tới `https://github.com/prototux/AARE.git`.

- [ ] **Step 1: Kiểm tra trạng thái sạch trước khi merge upstream**

Chạy:
```powershell
git -C 'D:\limoplay' status
```
Expected: `On branch main` và `nothing to commit, working tree clean`.

- [ ] **Step 2: Thêm remote `upstream`, fetch nhánh `main` của `prototux/AARE` và merge giữ nguyên tài liệu thiết kế**

Chạy:
```powershell
git -C 'D:\limoplay' remote add upstream https://github.com/prototux/AARE.git
git -C 'D:\limoplay' fetch upstream main --depth=1
git -C 'D:\limoplay' merge --allow-unrelated-histories upstream/main -m "chore: import prototux/AARE base (GPL-3.0)"
```
Expected: Merge thành công không xung đột (tài liệu `docs/superpowers/...` không trùng tên file nào của AARE).

- [ ] **Step 3: Xác minh cấu trúc cây thư mục sau import**

Chạy:
```powershell
Test-Path 'D:\limoplay\settings.gradle.kts'
Test-Path 'D:\limoplay\aap\build.gradle.kts'
Test-Path 'D:\limoplay\app\build.gradle.kts'
Test-Path 'D:\limoplay\app\src\main\AndroidManifest.xml'
Test-Path 'D:\limoplay\extract_key.py'
Test-Path 'D:\limoplay\docs\superpowers\specs\2026-12-15-limoplay-design.md'
git -C 'D:\limoplay' remote -v
```
Expected: Tất cả 6 `Test-Path` trả về `True` và `remote -v` có `upstream https://github.com/prototux/AARE.git`.

---

### Task 2: Chuyển định danh sang `LimoPlay`, loại bỏ `AccessibilityService` và sửa Provider Authority

**Files:**
- Modify: `D:\limoplay\app\build.gradle.kts`
- Modify: `D:\limoplay\app\src\main\AndroidManifest.xml`
- Modify: `D:\limoplay\app\src\main\res\values\strings.xml`
- Inspect & Modify (nếu hard-code): `D:\limoplay\app\src\main\java\net\prototux\aare\host\CarControlProvider.kt` và các file tham chiếu `MirrorTouchService`
- Test (Create): `D:\limoplay\app\src\test\java\com\personal\limoplay\LimoPlayManifestAndConfigTest.kt`

**Interfaces:**
- Consumes: `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/res/values/strings.xml` từ Task 1.
- Produces: Cấu hình `BuildConfig.APPLICATION_ID == "com.personal.limoplay"`, `BuildConfig.UPDATE_CHECK == false`, `AndroidManifest.xml` không chứa `BIND_ACCESSIBILITY_SERVICE` và dùng `${applicationId}.car` cho `CarControlProvider`, cộng thêm unit test `LimoPlayManifestAndConfigTest` chạy trong `:app:testDebugUnitTest` trên CI.

- [ ] **Step 1: Quét toàn bộ tham chiếu `MirrorTouchService` và `net.prototux.aare.car` trong `app/src/main/`**

Chạy:
```powershell
Select-String -Path 'D:\limoplay\app\src\main\**\*.kt','D:\limoplay\app\src\main\AndroidManifest.xml' -Pattern 'MirrorTouchService|net\.prototux\.aare\.car|BIND_ACCESSIBILITY_SERVICE'
```
Expected: Liệt kê chính xác mọi vị trí tham chiếu `MirrorTouchService` (UI/settings/mirror) và `net.prototux.aare.car` để xử lý sạch không vỡ biên dịch.

- [ ] **Step 2: Viết unit test ghim ràng buộc Manifest & BuildConfig (TDD)**

Tạo file `D:\limoplay\app\src\test\java\com\personal\limoplay\LimoPlayManifestAndConfigTest.kt` với 4 test JUnit 4:
```kotlin
package com.personal.limoplay

import net.prototux.aare.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LimoPlayManifestAndConfigTest {

    private fun readManifest(): String {
        val candidates = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        )
        val manifest = candidates.firstOrNull { it.exists() }
            ?: error("AndroidManifest.xml not found from ${File(".").absolutePath}")
        return manifest.readText(Charsets.UTF_8)
    }

    @Test
    fun applicationIdAndUpdateCheckMatchLimoPlaySpec() {
        assertEquals("com.personal.limoplay", BuildConfig.APPLICATION_ID)
        assertFalse(BuildConfig.UPDATE_CHECK)
    }

    @Test
    fun manifestDeclaresNoAccessibilityService() {
        val xml = readManifest()
        assertFalse("AccessibilityService must not be declared", xml.contains("BIND_ACCESSIBILITY_SERVICE"))
        assertFalse("AccessibilityService intent-filter must not exist", xml.contains("android.accessibilityservice.AccessibilityService"))
        assertFalse("MirrorTouchService must be removed from manifest", xml.contains("MirrorTouchService"))
    }

    @Test
    fun manifestUsesDynamicProviderAuthorities() {
        val xml = readManifest()
        assertFalse("Hardcoded AARE authority conflicts with parallel installs", xml.contains("android:authorities=\"net.prototux.aare.car\""))
        assertTrue(xml.contains("android:authorities=\"\${applicationId}.car\""))
        assertTrue(xml.contains("android:authorities=\"\${applicationId}.shizuku\""))
    }

    @Test
    fun manifestKeepsAndroid17AndMediaPlaybackPermissions() {
        val xml = readManifest()
        assertTrue(xml.contains("android.permission.ACCESS_LOCAL_NETWORK"))
        assertTrue(xml.contains("android.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE"))
        assertTrue(xml.contains("android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK"))
    }
}
```

- [ ] **Step 3: Cập nhật `D:\limoplay\app\build.gradle.kts`**

Chỉnh các giá trị chính xác sau trong `app/build.gradle.kts` (giữ nguyên `namespace = "net.prototux.aare"` và `compileSdk = 37`, `targetSdk = 37`):
- `applicationId = "com.personal.limoplay"`
- `minSdk = 28`
- `versionCode = 100`
- `versionName = "0.1.0"`
- `buildConfigField("boolean", "UPDATE_CHECK", (providers.gradleProperty("limoplay.updateCheck").orNull == "true").toString())` (mặc định `false`).
- Trong `signingConfigs`, đọc biến môi trường `LIMOPLAY_KEYSTORE`, `LIMOPLAY_KEYSTORE_PASSWORD`, `LIMOPLAY_KEY_ALIAS`, `LIMOPLAY_KEY_PASSWORD` (vẫn chấp nhận fallback `AARE_KEYSTORE*` nếu cần).

- [ ] **Step 4: Cập nhật `D:\limoplay\app\src\main\AndroidManifest.xml`, `strings.xml` và `CarControlProvider.kt`**

1. Trong `AndroidManifest.xml`:
   - Thêm `<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />` ngay dưới `FOREGROUND_SERVICE_LOCATION`.
   - **Xóa hoàn toàn** khối `<service android:name=".mirror.MirrorTouchService" ...>...</service>`.
   - Đổi `android:authorities="net.prototux.aare.car"` thành `android:authorities="${applicationId}.car"`.
2. Trong `app/src/main/res/values/strings.xml`: đổi `<string name="app_name">AARE</string>` (hoặc chuỗi tương đương) thành `<string name="app_name">LimoPlay</string>`.
3. Trong `CarControlProvider.kt` (nếu Step 1 phát hiện chuỗi `"net.prototux.aare.car"`): đổi sang `"${BuildConfig.APPLICATION_ID}.car"`.
4. Kiểm tra kết quả Step 1 với `MirrorTouchService`: vì file `MirrorTouchService.kt` vẫn giữ nguyên (chỉ gỡ khỏi Manifest), các lời gọi kiểm tra `MirrorTouchService.isRunning` sẽ tự trả `false` mà không gây lỗi biên dịch; nếu có nút UI hướng dẫn bật Accessibility Service trong cài đặt Mirror, vô hiệu hóa/ẩn đi hoặc giữ nguyên an toàn miễn không bao giờ nhắc bật Trợ năng.

- [ ] **Step 5: Kiểm tra tĩnh cục bộ các ràng buộc Manifest & Gradle**

Chạy:
```powershell
$xml = Get-Content 'D:\limoplay\app\src\main\AndroidManifest.xml' -Raw
if ($xml -match 'BIND_ACCESSIBILITY_SERVICE|MirrorTouchService|net\.prototux\.aare\.car') { throw 'MANIFEST_VIOLATION' }
if ($xml -notmatch '\$\{applicationId\}\.car') { throw 'MISSING_DYNAMIC_CAR_AUTHORITY' }
if ($xml -notmatch 'FOREGROUND_SERVICE_MEDIA_PLAYBACK') { throw 'MISSING_MEDIA_PLAYBACK_FGS' }
$bg = Get-Content 'D:\limoplay\app\build.gradle.kts' -Raw
if ($bg -notmatch 'applicationId\s*=\s*"com\.personal\.limoplay"') { throw 'WRONG_APP_ID' }
if ($bg -notmatch 'minSdk\s*=\s*28') { throw 'WRONG_MIN_SDK' }
Write-Output 'TASK2_STATIC_CHECKS_OK'
```
Expected: `TASK2_STATIC_CHECKS_OK`.

- [ ] **Step 6: Commit Task 2**

Chạy:
```powershell
git -C 'D:\limoplay' add app/build.gradle.kts app/src/main/AndroidManifest.xml app/src/main/res/values/strings.xml app/src/test/java/com/personal/limoplay/LimoPlayManifestAndConfigTest.kt
git -C 'D:\limoplay' add -u
git -C 'D:\limoplay' commit -m "feat: rebrand to LimoPlay, remove AccessibilityService, and make provider authority dynamic"
```

---

### Task 3: Cấu hình GitHub Actions CI & Release Workflows cho LimoPlay

**Files:**
- Modify: `D:\limoplay\.github\workflows\ci.yml`
- Modify: `D:\limoplay\.github\workflows\release.yml`

**Interfaces:**
- Consumes: Cấu hình Gradle KTS (`versionName = "0.1.0"`, `versionCode = 100`, biến `LIMOPLAY_KEYSTORE*`) từ Task 2.
- Produces:
  - Workflow `CI` chạy trên mọi `push` vào `main`, mọi `pull_request`, và kích hoạt thủ công `workflow_dispatch`; chạy `:aap:test :app:testDebugUnitTest :headunit:test :app:assembleDebug :headunit:installDist` và upload artifact `limoplay-debug-apk` (`app/build/outputs/apk/debug/app-debug.apk`), `limoplay-headunit` (`headunit/build/install/headunit/`), và `test-reports`.
  - Workflow `Release` chạy khi push tag `v*` (hoặc `workflow_dispatch`), kiểm tra khớp `versionName`/`versionCode`, chạy test, build APK có ký bằng secrets `LIMOPLAY_KEYSTORE_BASE64`, `LIMOPLAY_KEYSTORE_PASSWORD`, `LIMOPLAY_KEY_ALIAS`, `LIMOPLAY_KEY_PASSWORD` (hoặc fallback sang debug APK nếu chưa nạp secrets), đóng gói `limoplay-<version>.apk`, `limoplay-headunit-<version>.zip`, `SHA256SUMS` và đăng lên GitHub Releases (không đóng gói module Magisk root).

- [ ] **Step 1: Cập nhật `D:\limoplay\.github\workflows\ci.yml`**

Cấu hình `ci.yml` dùng `ubuntu-latest`, Temurin JDK `21`, `gradle/actions/setup-gradle`, giữ nguyên các action SHA đã pin từ AARE, thêm trigger `workflow_dispatch:`, đổi tên artifact thành `limoplay-debug-apk` và bổ sung artifact `limoplay-headunit` từ `headunit/build/install/headunit/`.

- [ ] **Step 2: Cập nhật `D:\limoplay\.github\workflows\release.yml`**

Chỉnh `release.yml` từ bản gốc của AARE:
- Đổi toàn bộ tên biến bí mật từ `AARE_KEYSTORE*` → `LIMOPLAY_KEYSTORE*`.
- Đổi tên file phát hành từ `aare-*` → `limoplay-*` (`limoplay-$VERSION.apk`, `limoplay-headunit-$VERSION.zip`).
- **Xóa bỏ bước đóng gói Magisk module** (`*-magisk.zip`) để phù hợp ràng buộc Non-Root của LimoPlay.
- Giữ bước đối chiếu tag `vX.Y.Z` với `versionName` và `versionCode` trong `app/build.gradle.kts` (`major * 10000 + minor * 100 + patch`, với `v0.1.0` = `100`).

- [ ] **Step 3: Kiểm tra cú pháp YAML & các khóa bắt buộc của 2 workflow**

Chạy (dùng Python có sẵn nếu cài, hoặc kiểm tra bằng regex PowerShell):
```powershell
$ci = Get-Content 'D:\limoplay\.github\workflows\ci.yml' -Raw
$rel = Get-Content 'D:\limoplay\.github\workflows\release.yml' -Raw
if ($ci -notmatch 'workflow_dispatch' -or $ci -notmatch 'limoplay-debug-apk' -or $ci -notmatch ':app:testDebugUnitTest') { throw 'CI_WORKFLOW_INVALID' }
if ($rel -notmatch 'LIMOPLAY_KEYSTORE_BASE64' -or $rel -match 'magisk') { throw 'RELEASE_WORKFLOW_INVALID' }
if (Get-Command python -ErrorAction SilentlyContinue) {
  python -c "import yaml, pathlib; [yaml.safe_load(pathlib.Path(p).read_text(encoding='utf-8')) for p in [r'D:\limoplay\.github\workflows\ci.yml', r'D:\limoplay\.github\workflows\release.yml']]; print('YAML_PARSED_OK')"
} else {
  Write-Output 'WORKFLOW_STATIC_CHECKS_OK'
}
```
Expected: `YAML_PARSED_OK` hoặc `WORKFLOW_STATIC_CHECKS_OK`.

- [ ] **Step 4: Commit Task 3**

Chạy:
```powershell
git -C 'D:\limoplay' add .github/workflows/ci.yml .github/workflows/release.yml
git -C 'D:\limoplay' commit -m "ci: configure LimoPlay GitHub Actions debug/release APK pipelines"
```

---

### Task 4: Xây dựng `SpikeDiagnostics` (TDD) & Tài liệu kiểm chứng thực địa Pha 0

**Files:**
- Create: `D:\limoplay\app\src\main\java\com\personal\limoplay\spike\SpikeDiagnostics.kt`
- Test (Create): `D:\limoplay\app\src\test\java\com\personal\limoplay\spike\SpikeDiagnosticsTest.kt`
- Create: `D:\limoplay\docs\phase0-spike-checklist.md`

**Interfaces:**
- Consumes: Không phụ thuộc tầng UI Android (pure Kotlin data models + formatter để dễ unit test trên JVM và tái sử dụng cho màn hình Pre-drive Checklist ở Pha 1).
- Produces:
  - `enum class OperatingMode { SAFE_MODE, FULL_MODE }`
  - `enum class AudioRoute { CAR_BLUETOOTH, AAP_USB_AUDIO }`
  - `data class NegotiatedVideoProfile(val widthPx: Int, val heightPx: Int, val fps: Int, val dpi: Int)`
  - `data class SpikeSnapshot(val androidSdkInt: Int, val osDisplay: String, val aaCertificateInstalled: Boolean, val developerOptionsEnabled: Boolean, val shizukuRunning: Boolean, val shizukuPermissionGranted: Boolean, val videoProfile: NegotiatedVideoProfile?, val audioRoute: AudioRoute)`
  - `object SpikeDiagnostics`:
    - `fun resolveMode(snapshot: SpikeSnapshot): OperatingMode`
    - `fun bankingSafetySummary(snapshot: SpikeSnapshot): String`
    - `fun formatReport(snapshot: SpikeSnapshot): String`

- [ ] **Step 1: Viết unit test `SpikeDiagnosticsTest.kt` trước (TDD)**

Tạo `D:\limoplay\app\src\test\java\com\personal\limoplay\spike\SpikeDiagnosticsTest.kt`:
```kotlin
package com.personal.limoplay.spike

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpikeDiagnosticsTest {

    @Test
    fun resolveModeReturnsSafeModeWhenShizukuInactiveOrDenied() {
        val off = SpikeSnapshot(
            androidSdkInt = 37,
            osDisplay = "HyperOS 4",
            aaCertificateInstalled = true,
            developerOptionsEnabled = false,
            shizukuRunning = false,
            shizukuPermissionGranted = false,
            videoProfile = null,
            audioRoute = AudioRoute.CAR_BLUETOOTH
        )
        assertEquals(OperatingMode.SAFE_MODE, SpikeDiagnostics.resolveMode(off))

        val noPerm = off.copy(developerOptionsEnabled = true, shizukuRunning = true, shizukuPermissionGranted = false)
        assertEquals(OperatingMode.SAFE_MODE, SpikeDiagnostics.resolveMode(noPerm))
    }

    @Test
    fun resolveModeReturnsFullModeWhenShizukuRunningAndGranted() {
        val full = SpikeSnapshot(
            androidSdkInt = 37,
            osDisplay = "HyperOS 4",
            aaCertificateInstalled = true,
            developerOptionsEnabled = true,
            shizukuRunning = true,
            shizukuPermissionGranted = true,
            videoProfile = NegotiatedVideoProfile(1280, 720, 30, 160),
            audioRoute = AudioRoute.CAR_BLUETOOTH
        )
        assertEquals(OperatingMode.FULL_MODE, SpikeDiagnostics.resolveMode(full))
    }

    @Test
    fun bankingSafetySummaryReflectsDeveloperOptionsState() {
        val safe = SpikeSnapshot(37, "HyperOS 4", true, false, false, false, null, AudioRoute.CAR_BLUETOOTH)
        val devOn = safe.copy(developerOptionsEnabled = true)

        assertTrue(SpikeDiagnostics.bankingSafetySummary(safe).contains("SAFE"))
        assertTrue(SpikeDiagnostics.bankingSafetySummary(devOn).contains("DEV_OPTIONS_ON"))
    }

    @Test
    fun formatReportHandlesNullAndPresentVideoProfile() {
        val disconnected = SpikeSnapshot(37, "HyperOS 4", false, false, false, false, null, AudioRoute.CAR_BLUETOOTH)
        val reportOff = SpikeDiagnostics.formatReport(disconnected)
        assertTrue(reportOff.contains("API 37"))
        assertTrue(reportOff.contains("SAFE_MODE"))
        assertTrue(reportOff.contains("Video: N/A"))

        val connected = disconnected.copy(
            aaCertificateInstalled = true,
            developerOptionsEnabled = true,
            shizukuRunning = true,
            shizukuPermissionGranted = true,
            videoProfile = NegotiatedVideoProfile(1280, 720, 30, 160),
            audioRoute = AudioRoute.AAP_USB_AUDIO
        )
        val reportOn = SpikeDiagnostics.formatReport(connected)
        assertTrue(reportOn.contains("FULL_MODE"))
        assertTrue(reportOn.contains("1280x720@30fps (160dpi)"))
        assertTrue(reportOn.contains("AAP_USB_AUDIO"))
    }
}
```

- [ ] **Step 2: Triển khai `SpikeDiagnostics.kt`**

Tạo `D:\limoplay\app\src\main\java\com\personal\limoplay\spike\SpikeDiagnostics.kt` triển khai đúng các kiểu dữ liệu và 3 hàm `resolveMode`, `bankingSafetySummary`, `formatReport` để thỏa mãn mọi assertion ở Step 1:
- `resolveMode`: trả về `OperatingMode.FULL_MODE` khi `snapshot.shizukuRunning && snapshot.shizukuPermissionGranted`, ngược lại trả về `OperatingMode.SAFE_MODE`.
- `bankingSafetySummary`: trả về `"SAFE (Developer Options OFF)"` nếu `!snapshot.developerOptionsEnabled`, ngược lại `"DEV_OPTIONS_ON (Turn OFF before opening Banking/VNeID)"`.
- `formatReport`: định dạng chuỗi nhiều dòng ngắn gọn gồm OS/SDK (`API ${snapshot.androidSdkInt}`), Mode, Banking status, AA Certificate, `Video: ${profile?.let { "${it.widthPx}x${it.heightPx}@${it.fps}fps (${it.dpi}dpi)" } ?: "N/A"}`, và `Audio: ${snapshot.audioRoute.name}`.

- [ ] **Step 3: Viết tài liệu hướng dẫn thực địa `D:\limoplay\docs\phase0-spike-checklist.md`**

Viết bảng kiểm 5 hạng mục thực địa ngắn gọn, rõ từng lệnh cho người dùng tự test ngay sau khi GitHub Actions build xong `limoplay-debug.apk`:
1. Tạo repo GitHub cá nhân, `git remote add origin <URL>` và `git push -u origin main` → tải artifact `limoplay-debug-apk` từ tab Actions.
2. Chuẩn bị chứng chỉ mTLS Android Auto (dùng `extract_key.py` trên PC hoặc bộ nạp chứng chỉ trong app).
3. Cài `app-debug.apk` lên **Xiaomi HyperOS 4 (Android 17)**, bật `Autostart` + Pin `No restrictions`.
4. Cắm cáp USB dữ liệu vào **VinFast Limo Green (10.1" cảm ứng)** và ghi lại 5 kết quả:
   - [ ] Kết nối USB AOA + mTLS lên hình thành công.
   - [ ] Cảm ứng đa điểm màn 10.1" khớp vị trí.
   - [ ] Độ phân giải / FPS / DPI thực tế của đầu màn Limo Green (`VideoConfiguration`).
   - [ ] Tuyến âm thanh hoạt động mượt (Bluetooth xe vs AAP USB).
   - [ ] Kiểm chứng `WRITE_SECURE_SETTINGS`, `Shizuku`, và tắt Developer Options → mở App Ngân hàng & VNeID không bị văng.

- [ ] **Step 4: Commit Task 4**

Chạy:
```powershell
git -C 'D:\limoplay' add app/src/main/java/com/personal/limoplay/spike/SpikeDiagnostics.kt app/src/test/java/com/personal/limoplay/spike/SpikeDiagnosticsTest.kt docs/phase0-spike-checklist.md
git -C 'D:\limoplay' commit -m "feat: add Phase 0 SpikeDiagnostics module, unit tests, and field checklist"
```

---

### Task 5: Cập nhật `README.md` cho LimoPlay & Kiểm chứng tổng thể Pha 0

**Files:**
- Modify: `D:\limoplay\README.md`

**Interfaces:**
- Consumes: Toàn bộ repo sau Task 1–4.
- Produces: `README.md` súc tích bằng tiếng Việt cho dự án cá nhân LimoPlay (ghi rõ nguồn gốc GPL-3.0 từ `prototux/AARE`), cách đẩy lên GitHub để build APK qua GitHub Actions, và liên kết tới tài liệu thiết kế + checklist Pha 0.

- [ ] **Step 1: Viết lại `D:\limoplay\README.md`**

Bao gồm:
- Giới thiệu **LimoPlay** cho **VinFast Limo Green + Xiaomi HyperOS 4 (Android 17)**.
- Ghi nhận rõ nền tảng mã nguồn mở kế thừa từ [`prototux/AARE`](https://github.com/prototux/AARE) theo giấy phép **GPL-3.0**.
- Các lệnh Git đẩy lên GitHub và cách lấy `limoplay-debug.apk` từ GitHub Actions (hoặc tạo tag `v0.1.0` để phát hành Release).
- Liên kết tới `docs/superpowers/specs/2026-12-15-limoplay-design.md` và `docs/phase0-spike-checklist.md`.

- [ ] **Step 2: Chạy bộ kiểm tra tổng thể Pha 0 trước khi bàn giao**

Chạy:
```powershell
git -C 'D:\limoplay' add README.md
git -C 'D:\limoplay' commit -m "docs: add LimoPlay README with GitHub Actions build instructions"
git -C 'D:\limoplay' status
git -C 'D:\limoplay' log -6 --oneline
```
Expected: `working tree clean`, đủ các commit rõ ràng từ `docs:` → `chore: import prototux/AARE` → `feat: rebrand...` → `ci: configure...` → `feat: add Phase 0...` → `docs: add LimoPlay README`.

- [ ] **Step 3: Hướng dẫn đẩy lên GitHub để kích hoạt bản build GitHub Actions đầu tiên**

Kiểm tra nếu người dùng đã gắn remote `origin` (`git -C 'D:\limoplay' remote -v`); nếu chưa, hướng dẫn ngắn gọn lệnh tạo repo (hoặc dùng `gh repo create`) để chạy CI và xác nhận toàn bộ `:aap:test`, `:app:testDebugUnitTest` (gồm `LimoPlayManifestAndConfigTest` và `SpikeDiagnosticsTest`), `:headunit:test`, `:app:assembleDebug` đều PASS xanh trên GitHub Actions.
