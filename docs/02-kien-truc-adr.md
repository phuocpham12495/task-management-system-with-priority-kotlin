# 02 — Kiến Trúc & ADR (Architecture Decision Records)
> Vai trò: Kiểm Toán Kiến Trúc

---

## ADR-001: Chọn mẫu kiến trúc MVVM

**Trạng thái:** Đã quyết định  
**Ngày:** 2026-04-06

### Bối cảnh
Java Desktop dùng mẫu MVC biến thể: `MainFrame` vừa là View vừa là Controller, `TaskDAO` là Model. Khi chuyển sang Android cần kiến trúc phù hợp với lifecycle Android.

### Quyết định
Chọn **MVVM** (Model-View-ViewModel) với Android Architecture Components.

### Các lựa chọn đã xem xét
| Lựa chọn | Ưu điểm | Nhược điểm |
|---|---|---|
| MVC (giữ nguyên như Java) | Đơn giản, ít file | Activity bị phình to, không survive rotation |
| MVP | Tách View/Presenter rõ ràng | Nhiều interface boilerplate |
| **MVVM** ✓ | LiveData reactive, survive rotation, testable | Phức tạp hơn MVC |
| MVI | Unidirectional data flow | Over-engineering cho app này |

### Hậu quả
- `+` ViewModel survive configuration changes (xoay màn hình)
- `+` LiveData tự động update UI, không cần `loadTasks()` thủ công
- `+` Dễ unit test ViewModel độc lập với Android
- `-` Cần thêm Repository layer (không có trong Java Desktop)
- `-` Nhiều file hơn (ViewModelFactory, Repository)

---

## ADR-002: Chọn Room thay vì raw SQLite (JDBC)

**Trạng thái:** Đã quyết định

### Bối cảnh
Java Desktop dùng JDBC trực tiếp với `DatabaseManager` (singleton connection) và `TaskDAO` (PreparedStatement thủ công).

### Quyết định
Dùng **Room** — Android ORM chính thức của Google.

### So sánh
| Tiêu chí | JDBC (Java) | Room (Kotlin) |
|---|---|---|
| Schema creation | SQL string thủ công | `@Entity` annotation |
| Query | PreparedStatement | `@Query` annotation |
| Result mapping | `mapResultSetToTask()` | Tự động |
| Type safety | Compile-time check hạn chế | Compile-time verify SQL |
| Migration | Thủ công | `Migration` class |
| Background thread | Thủ công | Tự động enforce |

### Hậu quả
- `+` Loại bỏ ~80 dòng boilerplate SQL code
- `+` Room báo lỗi SQL tại compile time (không phải runtime)
- `+` Tự động enforce background thread (crash nếu query trên main thread)
- `-` Không hỗ trợ `LocalDateTime` trực tiếp → phải lưu dạng String

---

## ADR-003: Lưu DateTime dạng ISO String

**Trạng thái:** Đã quyết định

### Bối cảnh
Java Desktop dùng `LocalDateTime` cho tất cả date fields. Room không hỗ trợ `LocalDateTime` trực tiếp, cần `@TypeConverter`.

### Quyết định
Lưu tất cả date dưới dạng **ISO String** (`yyyy-MM-ddTHH:mm:ss`) trong database và `Task` data class.

### Các lựa chọn
| Lựa chọn | Ưu điểm | Nhược điểm |
|---|---|---|
| TypeConverter LocalDateTime | Type safety | Thêm converter code |
| Long (Unix timestamp) | Dễ so sánh | Khó đọc khi debug |
| **ISO String** ✓ | Đơn giản, tương thích với Java Desktop schema | Parse khi cần display |

### Hậu quả
- `+` Schema giống hệt Java Desktop → có thể migrate database
- `+` Không cần TypeConverter
- `-` Parse string khi cần tính toán (`isUrgent`, display)

---

## ADR-004: Sử dụng KSP thay kapt

**Trạng thái:** Đã quyết định

### Quyết định
Dùng **KSP** (Kotlin Symbol Processing) cho Room annotation processing, thay vì `kapt`.

### Lý do
- KSP nhanh hơn kapt ~2x trong incremental builds
- kapt deprecated dần từ Kotlin 1.8+
- KSP native Kotlin, không cần Java stub generation

---

## ADR-005: ActivityResult thay startActivityForResult

**Trạng thái:** Đã quyết định

### Bối cảnh
Java Desktop: `TaskFormDialog` trả kết quả qua `dialog.getResult()` (blocking). Android cần mechanism khác để truyền data giữa Activities.

### Quyết định
Dùng `ActivityResultContracts.StartActivityForResult` (API mới, không deprecated).

### So sánh với Java
```java
// Java Desktop — blocking dialog
TaskFormDialog dialog = new TaskFormDialog(this, editingTask);
dialog.setVisible(true);
Task result = dialog.getResult(); // chờ kết quả

// Android Kotlin — callback
val launcher = registerForActivityResult(...) { result ->
    if (result.resultCode == RESULT_OK) handleResult(result.data)
}
launcher.launch(intent)
```

---

## Sơ đồ kiến trúc

```
┌─────────────────────────────────────────────────────┐
│                    UI Layer                          │
│  MainActivity ──── TaskAdapter ──── AddEditTask     │
│       │                                              │
│       │ observe LiveData                            │
└───────┼─────────────────────────────────────────────┘
        │
┌───────▼─────────────────────────────────────────────┐
│                 ViewModel Layer                      │
│  TaskViewModel (filterParams → switchMap → tasks)   │
│  TaskViewModelFactory                               │
└───────┬─────────────────────────────────────────────┘
        │ suspend functions (coroutines)
┌───────▼─────────────────────────────────────────────┐
│                Repository Layer                      │
│  TaskRepository (trung gian DAO ↔ ViewModel)        │
└───────┬─────────────────────────────────────────────┘
        │
┌───────▼─────────────────────────────────────────────┐
│                 Data Layer                           │
│  TaskDao (Room @Query) ──── TaskDatabase (Room)     │
│  Task (data class + @Entity)                        │
│  DateUtils                                          │
└─────────────────────────────────────────────────────┘
```

## Dependency Graph

```
MainActivity
    ├── TaskAdapter
    │   └── Task (model)
    ├── TaskViewModel
    │   ├── TaskRepository
    │   │   └── TaskDao
    │   │       └── TaskDatabase
    │   │           └── Task (@Entity)
    │   └── FilterParams (inner data class)
    └── AddEditTaskActivity
        └── DateUtils
```
