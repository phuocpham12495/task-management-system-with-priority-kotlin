# 07 — Kế Hoạch Triển Khai
> Vai trò: Quản Lý Dự Án

## Phân Tích Tính Năng

| Tính năng | Mức ưu tiên | Sprint | Trạng thái |
|---|---|---|---|
| Data model Task.kt | P0 | 1 | ✅ Hoàn thành |
| Room database setup | P0 | 1 | ✅ Hoàn thành |
| TaskDao CRUD | P0 | 1 | ✅ Hoàn thành |
| Repository layer | P0 | 1 | ✅ Hoàn thành |
| ViewModel + LiveData | P0 | 1 | ✅ Hoàn thành |
| MainActivity layout | P0 | 1 | ✅ Hoàn thành |
| RecyclerView + Adapter | P0 | 1 | ✅ Hoàn thành |
| AddEditTaskActivity | P0 | 1 | ✅ Hoàn thành |
| Filter theo Priority | P1 | 1 | ✅ Hoàn thành |
| Filter theo Status | P1 | 1 | ✅ Hoàn thành |
| Sort (priority/date/createdAt) | P1 | 1 | ✅ Hoàn thành |
| Dark theme | P1 | 1 | ✅ Hoàn thành |
| Toggle complete | P1 | 1 | ✅ Hoàn thành |
| Xác nhận xóa (AlertDialog) | P1 | 1 | ✅ Hoàn thành |
| Priority badge màu sắc | P2 | 1 | ✅ Hoàn thành |
| Urgent deadline highlight | P2 | 1 | ✅ Hoàn thành |
| Empty state UI | P2 | 1 | ✅ Hoàn thành |
| Notifications nhắc deadline | P2 | 2 | ⬜ TODO |
| Widget màn hình chính | P3 | 2 | ⬜ TODO |
| Export/Import CSV | P3 | 3 | ⬜ TODO |
| Cloud sync (Firebase) | P3 | 3 | ⬜ TODO |
| Tìm kiếm task | P2 | 2 | ⬜ TODO |
| Dark/Light theme toggle | P3 | 2 | ⬜ TODO |
| Recurring tasks | P3 | 3 | ⬜ TODO |

---

## Phân Rã Sprint

### Sprint 1 — MVP (✅ Hoàn thành)
**Thời gian:** 1 ngày  
**Mục tiêu:** Ứng dụng hoạt động đầy đủ tính năng cốt lõi

**Deliverables:**
- [x] Toàn bộ CRUD operations
- [x] Filter/Sort hoạt động
- [x] UI dark theme
- [x] Validation form

### Sprint 2 — Enhancement
**Thời gian:** 3-5 ngày  
**Mục tiêu:** Trải nghiệm người dùng tốt hơn

**Tasks:**
- [ ] NotificationManager — nhắc deadline 1 ngày trước
- [ ] SearchView trong Toolbar
- [ ] Swipe-to-delete với undo (Snackbar)
- [ ] Sort animation khi filter thay đổi

### Sprint 3 — Advanced Features
**Thời gian:** 1-2 tuần  
**Mục tiêu:** Tính năng nâng cao

**Tasks:**
- [ ] Room Migration nếu thay đổi schema
- [ ] Firebase Firestore sync
- [ ] App Widget
- [ ] CSV export/import

---

## Đồ Thị Phụ Thuộc Module

```
AndroidManifest.xml
    ├── MainActivity
    │   ├── TaskViewModel ← TaskViewModelFactory
    │   │   └── TaskRepository
    │   │       └── TaskDao ← TaskDatabase
    │   │           └── Task (model)
    │   ├── TaskAdapter
    │   │   ├── Task (model)
    │   │   └── DateUtils
    │   └── AddEditTaskActivity
    │       ├── Task (model)
    │       └── DateUtils
    └── AddEditTaskActivity (registered)
```

---

## Đánh Giá Rủi Ro

| Rủi ro | Mức độ | Xác suất | Giảm thiểu |
|---|---|---|---|
| Room migration lỗi khi update schema | Cao | Trung bình | Dùng `fallbackToDestructiveMigration()` trong dev; viết Migration class trong prod |
| `LocalDateTime` parse lỗi khi format cũ | Trung bình | Thấp | `try-catch` trong `DateUtils.parseIso()` |
| Memory leak từ LiveData observe | Cao | Thấp | Dùng `this` (LifecycleOwner) trong `observe()`, không dùng lambda lâu dài |
| UI jank khi list quá dài (>500 tasks) | Trung bình | Thấp | Paging 3 nếu cần, RecyclerView đã tối ưu sẵn |
| ProGuard xóa Room/Kotlin reflection | Cao | Thấp | Thêm `-keep` rules trong `proguard-rules.pro` |
| `ActivityResult` không nhận result | Thấp | Rất thấp | Test kỹ trên các Android versions khác nhau |

---

## JSON Schema — Task

```json
{
  "$schema": "https://json-schema.org/draft/2020-12",
  "title": "Task",
  "type": "object",
  "required": ["id", "title", "priority", "createdAt", "updatedAt"],
  "properties": {
    "id": {
      "type": "integer",
      "description": "Auto-generated primary key"
    },
    "title": {
      "type": "string",
      "minLength": 1,
      "description": "Tiêu đề task"
    },
    "description": {
      "type": ["string", "null"],
      "description": "Mô tả chi tiết"
    },
    "priority": {
      "type": "string",
      "enum": ["Low", "Medium", "High"],
      "default": "Medium"
    },
    "dueDate": {
      "type": ["string", "null"],
      "format": "date-time",
      "description": "Hạn chót, ISO 8601"
    },
    "completedAt": {
      "type": ["string", "null"],
      "format": "date-time",
      "description": "Thời điểm hoàn thành, null = chưa xong"
    },
    "createdAt": {
      "type": "string",
      "format": "date-time"
    },
    "updatedAt": {
      "type": "string",
      "format": "date-time"
    }
  }
}
```
