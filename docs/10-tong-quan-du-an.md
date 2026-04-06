# 10 — Tổng Quan Dự Án
> Task Management System with Priority — Kotlin Android

## Mô Tả

Ứng dụng Android quản lý công việc theo độ ưu tiên, được chuyển đổi từ phiên bản Java Desktop. Lưu trữ offline bằng Room/SQLite, kiến trúc MVVM với LiveData reactive.

## Cấu Trúc Dự Án

```
task-management-system-with-priority-kotlin/
├── app/
│   ├── build.gradle                    ← Dependencies, compile options
│   └── src/main/
│       ├── AndroidManifest.xml         ← App entry, Activity registration
│       ├── java/com/taskmanager/
│       │   ├── model/
│       │   │   └── Task.kt             ← Data class + Room entity
│       │   ├── database/
│       │   │   ├── TaskDao.kt          ← Room @Dao interface
│       │   │   └── TaskDatabase.kt     ← Room @Database singleton
│       │   ├── repository/
│       │   │   └── TaskRepository.kt   ← Business logic layer
│       │   ├── viewmodel/
│       │   │   ├── TaskViewModel.kt    ← State + actions
│       │   │   └── TaskViewModelFactory.kt
│       │   ├── ui/
│       │   │   ├── MainActivity.kt     ← Main screen
│       │   │   ├── TaskAdapter.kt      ← RecyclerView adapter
│       │   │   └── AddEditTaskActivity.kt  ← Form tạo/sửa
│       │   └── utils/
│       │       └── DateUtils.kt        ← Date parsing/formatting
│       └── res/
│           ├── layout/
│           │   ├── activity_main.xml
│           │   ├── activity_add_edit_task.xml
│           │   └── item_task.xml
│           ├── values/
│           │   ├── colors.xml
│           │   ├── strings.xml
│           │   └── themes.xml
│           └── drawable/
│               ├── bg_badge.xml
│               ├── bg_spinner.xml
│               ├── bg_btn_edit.xml
│               └── bg_btn_delete.xml
├── build.gradle
├── settings.gradle
└── docs/
    ├── 01-nhat-ky-xay-dung.md
    ├── 02-kien-truc-adr.md
    ├── 03-hieu-nang.md
    ├── 04-huong-dan-cai-dat.md
    ├── 05-ke-hoach-kiem-thu.md
    ├── 06-api-reference.md
    ├── 07-ke-hoach-trien-khai.md
    ├── 08-huong-dan-code.md
    ├── 09-tien-trinh-hoc-tap.md
    └── 10-tong-quan-du-an.md (file này)
```

## Stack Công Nghệ

| Layer | Technology |
|---|---|
| Language | Kotlin 1.9.22 |
| UI | Android Views + Material Components 1.11 |
| Architecture | MVVM (ViewModel + LiveData) |
| Database | Room 2.6.1 (SQLite) |
| Async | Coroutines 1.7.3 |
| Build | Gradle + KSP 1.9.22 |
| Min SDK | API 26 (Android 8.0) |

## Tính Năng

- ✅ Thêm, sửa, xóa task
- ✅ Độ ưu tiên: Thấp / Trung bình / Cao (màu sắc phân biệt)
- ✅ Hạn chót với cảnh báo urgent (trong 24h)
- ✅ Toggle hoàn thành (strike-through title)
- ✅ Lọc theo độ ưu tiên
- ✅ Lọc theo trạng thái (đang làm / hoàn thành)
- ✅ Sắp xếp theo ngày tạo / ưu tiên / hạn chót
- ✅ Dark theme
- ✅ Empty state UI

## Mapping Java Desktop → Android Kotlin

| Java Desktop | Android Kotlin | Ghi chú |
|---|---|---|
| `Task.java` POJO | `Task.kt` data class | ~60% ít code hơn |
| `DatabaseManager.java` | `TaskDatabase.kt` | Room thay JDBC |
| `TaskDAO.java` | `TaskDao.kt` interface | @Query thay PreparedStatement |
| `MainFrame.java` | `MainActivity.kt` + `TaskViewModel.kt` | Tách View/ViewModel |
| `TaskListPanel.java` | `TaskAdapter.kt` + RecyclerView | DiffUtil thay removeAll() |
| `TaskItemPanel.java` | `TaskViewHolder` trong Adapter | View recycling |
| `FilterSortPanel.java` | Spinners trong AppBar | Horizontal scroll |
| `TaskFormDialog.java` | `AddEditTaskActivity.kt` | Activity thay Dialog |
| `loadTasks()` thủ công | `LiveData.observe()` | Reactive, tự động |
| `JOptionPane.showConfirmDialog` | `AlertDialog.Builder` | Material style |

## Tài Liệu

| File | Nội dung |
|---|---|
| [01-nhat-ky-xay-dung.md](01-nhat-ky-xay-dung.md) | Nhật ký xây dựng từng bước |
| [02-kien-truc-adr.md](02-kien-truc-adr.md) | ADR — quyết định kiến trúc |
| [03-hieu-nang.md](03-hieu-nang.md) | Bảng chỉ số hiệu năng |
| [04-huong-dan-cai-dat.md](04-huong-dan-cai-dat.md) | Cài đặt & build |
| [05-ke-hoach-kiem-thu.md](05-ke-hoach-kiem-thu.md) | Unit/Integration/E2E tests |
| [06-api-reference.md](06-api-reference.md) | Internal API reference |
| [07-ke-hoach-trien-khai.md](07-ke-hoach-trien-khai.md) | Sprint planning + risk |
| [08-huong-dan-code.md](08-huong-dan-code.md) | Code walkthrough |
| [09-tien-trinh-hoc-tap.md](09-tien-trinh-hoc-tap.md) | Learning progress JSON |
| [10-tong-quan-du-an.md](10-tong-quan-du-an.md) | File này |
