# LimoPlay Phases 1–3 Implementation Plan — Log Exporter, SAFE_MODE MVP, FULL_MODE Multi-App & HyperOS 4 Survival Kit

> **For agentic workers:** Implementing Milestone 1 through Milestone 5 on branch `feat/phases-1-3-full`, verified via GitHub Actions CI (`ngtrongha/limoplay`) and whole-branch code review (`pro`).

**Goal:** Hoàn thiện toàn bộ cơ chế thu thập & xuất file log lỗi `.zip`, Pha 1 (`SAFE_MODE` 4-layer plugin UI `unslop` + YouTube Native + MapLibre & `SpeedAlertEngine`), Pha 2 (`FULL_MODE` 1–4 `VirtualDisplay` + Multi-Touch `TouchRouter` + 5 bố cục chia màn hình + Graceful Fallback), và Pha 3 (OLED Dimmer + Banking Mode Quick Settings Tile & Home Widget + Pre-drive Checklist & Phone UI).

**Spec:** [2026-12-15-limoplay-design.md](file:///D:/limoplay/docs/superpowers/specs/2026-12-15-limoplay-design.md)

## Milestones
1. **Milestone 1:** Dependencies (`MapLibre OpenGL 13.8.0`, `NewPipeExtractor v0.27.0`, `desugar_jdk_libs_nio 2.1.5`), `LimoPlaySettings`, `CrashLogger` + `EnvironmentInspector` + `DiagnosticBundleExporter` (`.zip` qua `FileProvider` & SAF), và dọn Minor Pha 0.
2. **Milestone 2 (Pha 1):** `CarThemeTokens` (`unslop`), `DashboardLayoutSpec`, `DayNightResolver`, `DashboardRegistry`, `WidgetRegistry` (3 Bảng lái VIP + Dock nổi đáy/trái), `YouTubeStreamService`/`YouTubePlayerController`/`YouTubeCarScreen`, `SpeedAlertStore`/`SpeedAlertParser`/`SpeedAlertEngine`/`MapLibreCarView`.
3. **Milestone 3 (Pha 2):** Multi-slot `ILaunchHost.aidl` + `LaunchHostService.kt`, `SplitLayoutSpec`, `TouchRouter`, `MultiSlotManager`, `MultiAppSlotView`, `CarAppDrawerOverlay`, `LimoPlayCarRoot` gắn vào `CarRuntime.Root()` và `CarSession.kt`.
4. **Milestone 4 (Pha 3):** `OledDimmerActivity`, `BankingModeController` + `BankingModeTileService` + `BankingModeWidgetProvider`, `LimoPlayPhoneScreens` (Crash Banner, Pre-drive Checklist, `LIMO_SETTINGS`, `LIMO_CAMERAS`) tích hợp vào `MainActivity.kt`, cập nhật `LimoPlayManifestAndConfigTest.kt`.
5. **Milestone 5:** Đẩy lên GitHub Actions CI, chạy xanh 100%, Code Review toàn nhánh (`pro`), sửa Critical/Important (nếu có), merge `main` và bàn giao APK hoàn chỉnh.
