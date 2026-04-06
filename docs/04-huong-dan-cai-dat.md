# 04 — Hướng Dẫn Cài Đặt
> Vai trò: Kỹ Sư DevOps

## Yêu Cầu Tiên Quyết

| Công cụ | Phiên bản tối thiểu | Cách cài |
|---|---|---|
| **Android Studio** | Hedgehog (2023.1.1+) | [developer.android.com/studio](https://developer.android.com/studio) |
| **JDK** | 17+ | Bundled với Android Studio |
| **Android SDK** | API 26+ (Android 8.0) | Cài qua SDK Manager trong Android Studio |
| **Kotlin** | 1.9.22 | Bundled với Android Studio |
| **Git** | Bất kỳ | [git-scm.com](https://git-scm.com) |

> **Lưu ý:** Không cần Node.js, Maven, hay bất kỳ server nào — đây là ứng dụng Android thuần.

---

## Các Bước Cài Đặt

### Bước 1 — Clone dự án

```bash
# Clone toàn bộ monorepo
git clone <repository-url>

# Hoặc chỉ copy thư mục kotlin
cd "AI Agent Projects/Exercises"
```

### Bước 2 — Mở trong Android Studio

1. Mở **Android Studio**
2. Chọn **File → Open**
3. Navigate đến `task-management-system-with-priority-kotlin/`
4. Click **OK** — Android Studio tự detect `settings.gradle`

### Bước 3 — Sync Gradle

Android Studio sẽ tự động sync. Nếu không:
```
File → Sync Project with Gradle Files
```

Hoặc dùng terminal:
```bash
cd task-management-system-with-priority-kotlin
./gradlew build
```

### Bước 4 — Cấu hình Emulator hoặc thiết bị thật

**Emulator:**
1. `Tools → Device Manager → Create Device`
2. Chọn `Pixel 6` (hoặc bất kỳ)
3. System Image: `API 34 (Android 14)` hoặc cao hơn
4. Click **Finish**

**Thiết bị thật:**
1. Bật **Developer Options** trên điện thoại
2. Bật **USB Debugging**
3. Kết nối qua USB
4. Chấp nhận RSA key prompt

### Bước 5 — Chạy ứng dụng

```bash
# Dùng Gradle CLI
./gradlew installDebug

# Hoặc nhấn nút ▶ Run trong Android Studio
```

---

## Build Commands

```bash
# Build debug APK
./gradlew assembleDebug

# Build release APK (cần signing config)
./gradlew assembleRelease

# Chạy unit tests
./gradlew test

# Chạy instrumented tests (cần emulator/device)
./gradlew connectedAndroidTest

# Clean build
./gradlew clean

# Xem toàn bộ dependencies
./gradlew app:dependencies
```

---

## Bảng Tham Chiếu — Không Có Biến Môi Trường

> Khác với phiên bản React/Node.js, ứng dụng Android này **không cần** file `.env` hay environment variables. Database SQLite được lưu trực tiếp trong bộ nhớ thiết bị.

| Cấu hình | Vị trí | Giá trị mặc định |
|---|---|---|
| Database name | `TaskDatabase.kt:21` | `task_manager_database` |
| Min Android SDK | `app/build.gradle:10` | API 26 (Android 8.0) |
| Target SDK | `app/build.gradle:11` | API 34 (Android 14) |
| App package | `app/build.gradle:8` | `com.taskmanager` |

---

## Cấu Trúc APK Output

```
app/build/outputs/apk/
├── debug/
│   └── app-debug.apk          ← Cài trực tiếp lên device
└── release/
    └── app-release-unsigned.apk  ← Cần ký trước khi publish
```

---

## Troubleshooting

| Lỗi | Nguyên nhân | Giải pháp |
|---|---|---|
| `Gradle sync failed` | Network issue | Check internet, retry sync |
| `SDK not found` | SDK chưa cài | SDK Manager → Install API 34 |
| `Cannot find symbol Room` | KSP chưa generate | Clean → Rebuild |
| `INSTALL_FAILED_OLDER_SDK` | Device API < 26 | Dùng emulator API 26+ |
| `Room cannot be accessed on main thread` | Query trên UI thread | Đảm bảo dùng `suspend fun` + coroutine |

---

## Database Location Trên Thiết Bị

Database SQLite được lưu tại (cần root hoặc Android Studio Database Inspector):
```
/data/data/com.taskmanager/databases/task_manager_database
```

Xem trực tiếp trong Android Studio:
```
View → Tool Windows → App Inspection → Database Inspector
```
