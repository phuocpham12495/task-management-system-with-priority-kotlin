# 01 — Nhật Ký Xây Dựng
> Vai trò: Người Quan Sát Xây Dựng

## Tổng quan chuyển đổi

| Thuộc tính | Java Desktop | Kotlin Android |
|---|---|---|
| Ngôn ngữ | Java 17 | Kotlin 1.9.22 |
| UI Framework | Swing / FlatLaf | Android Views + Material 3 |
| Database | SQLite (JDBC) | Room (SQLite wrapper) |
| Kiến trúc | MVC (MainFrame điều phối) | MVVM (ViewModel + LiveData) |
| Concurrency | Đồng bộ (EDT) | Coroutines + viewModelScope |
| Build Tool | Maven | Gradle (KSP) |

---

## Bước 1 — Tạo cấu trúc thư mục `[2026-04-06 09:00]`

**Hành động:**
```
task-management-system-with-priority-kotlin/
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/taskmanager/
│       │   ├── model/Task.kt
│       │   ├── database/TaskDao.kt + TaskDatabase.kt
│       │   ├── repository/TaskRepository.kt
│       │   ├── viewmodel/TaskViewModel.kt + Factory
│       │   ├── ui/MainActivity.kt + TaskAdapter.kt + AddEditTaskActivity.kt
│       │   └── utils/DateUtils.kt
│       └── res/
│           ├── layout/ (3 layouts)
│           ├── values/ (colors, strings, themes)
│           └── drawable/ (4 drawables)
├── build.gradle
└── settings.gradle
```

**Lý do quyết định:** Tuân theo Android project standard; tách biệt rõ ràng các tầng để sau này có thể thêm module mới dễ dàng.

---

## Bước 2 — Cấu hình build.gradle `[2026-04-06 09:05]`

**Dependencies được chọn:**
- Room 2.6.1 → thay thế JDBC SQLite thủ công
- ViewModel + LiveData 2.7.0 → quản lý state reactive
- Coroutines 1.7.3 → async database operations
- KSP (thay kapt) → annotation processing nhanh hơn

**Lý do chọn KSP thay kapt:** KSP nhanh hơn ~2x so với kapt trong incremental builds.

---

## Bước 3 — Chuyển đổi Task model `[2026-04-06 09:10]`

**Java → Kotlin:**
- `class Task` với getters/setters → `data class Task` với `val` properties
- `static final PRIORITY_*` → `companion object` constants
- `LocalDateTime dueDate` → `String? dueDate` (ISO format, Room không hỗ trợ LocalDateTime trực tiếp)
- `isCompleted()` method → `val isCompleted: Boolean` computed property
- `isUrgent()` method → `val isUrgent: Boolean` computed property

**Quyết định lưu date dạng String:** Room cần TypeConverter cho LocalDateTime. Để đơn giản, dùng ISO string và parse khi cần. Đây là đánh đổi giữa đơn giản hóa code vs type safety.

---

## Bước 4 — Database Layer `[2026-04-06 09:20]`

**TaskDAO.java → TaskDao.kt (interface):**
- JDBC PreparedStatement → Room `@Query` annotations
- SQL động (StringBuilder) → Room query với nullable parameters
- `mapResultSetToTask()` → tự động bởi Room

**DatabaseManager.java → TaskDatabase.kt:**
- Singleton pattern giữ nguyên (`companion object`)
- `DriverManager.getConnection()` → `Room.databaseBuilder()`
- `initializeTable()` SQL → Room `@Entity` + `@Database` annotations tự sinh schema

---

## Bước 5 — Repository Pattern `[2026-04-06 09:30]`

**Thêm mới so với Java Desktop:**
- Java Desktop không có Repository — DAO gọi trực tiếp từ MainFrame
- Android: Repository là tầng trung gian chuẩn trong Clean Architecture
- Tất cả `suspend fun` chạy trên background thread tự động

---

## Bước 6 — ViewModel `[2026-04-06 09:40]`

**MainFrame state fields → ViewModel:**
```kotlin
// Java: fields trong MainFrame
private String currentPriority = null;
private String currentStatus = null;

// Kotlin: MutableLiveData trong ViewModel
private val _filterPriority = MutableLiveData<String?>(null)
```

**Lợi ích lớn nhất:** ViewModel survive xoay màn hình — Java Desktop không có vấn đề này.

**MediatorLiveData:** Kết hợp 4 filter params thành 1 trigger duy nhất, sau đó `switchMap` để query database mới khi bất kỳ filter nào thay đổi.

---

## Bước 7 — UI Layer `[2026-04-06 09:55]`

**Mapping Java → Android:**

| Java Desktop | Android Kotlin |
|---|---|
| `JFrame` MainFrame | `Activity` MainActivity |
| `JDialog` TaskFormDialog | `Activity` AddEditTaskActivity |
| `JPanel` TaskListPanel | `RecyclerView` + `TaskAdapter` |
| `JPanel` TaskItemPanel | `ViewHolder` trong adapter |
| `JPanel` FilterSortPanel | Spinners trong AppBar |
| `JScrollPane` | `NestedScrollView` |
| `JButton` FAB | `ExtendedFloatingActionButton` |
| `JOptionPane.showConfirmDialog` | `AlertDialog.Builder` |
| `dialog.getResult()` | `ActivityResult` launcher |
| `loadTasks()` thủ công | `LiveData.observe()` tự động |

---

## Bước 8 — Resources `[2026-04-06 10:05]`

**Màu sắc chuyển đổi:**
- `Color(30,30,36)` → `#1E1E24` bg_primary
- `Color(40,40,50)` → `#28283A` bg_surface
- `Color(59,130,246)` → `#3B82F6` primary (giống hệt)
- `Color(239,68,68)` → `#EF4444` priority_high (giống hệt)

**Dark theme:** Dùng `Theme.MaterialComponents.DayNight.DarkActionBar` làm base, override màu theo design Java Desktop.
