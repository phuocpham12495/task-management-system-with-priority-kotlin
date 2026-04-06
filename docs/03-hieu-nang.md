# 03 — Hiệu Năng
> Vai trò: Kỹ Sư Hiệu Năng

## Bảng Chỉ Số Mục Tiêu

| Chỉ số | Mục tiêu | Ngưỡng Đạt | Ghi chú |
|---|---|---|---|
| **Cold build time** | < 60s | < 90s | Gradle daemon chưa warm |
| **Warm build time** | < 15s | < 25s | Gradle daemon đã warm |
| **APK size (debug)** | < 10 MB | < 15 MB | Không minify |
| **APK size (release)** | < 5 MB | < 8 MB | R8 minify + shrink |
| **App startup (cold)** | < 800ms | < 1.5s | Time to first frame |
| **App startup (warm)** | < 300ms | < 500ms | From background |
| **RAM usage (idle)** | < 60 MB | < 100 MB | Sau khi load 50 tasks |
| **RAM usage (100 tasks)** | < 80 MB | < 120 MB | RecyclerView với view recycling |
| **DB query (100 tasks)** | < 50ms | < 100ms | Room trên background thread |
| **UI thread jank** | 0 frame drops | < 2 frame drops / scroll | 60fps target |

---

## Phân Tích Hiệu Năng So Với Java Desktop

### 1. Database Operations

**Java Desktop:**
```java
// Chạy trên EDT (Event Dispatch Thread) — có thể block UI
List<Task> tasks = taskDAO.getAllTasks(...); // Đồng bộ
taskListPanel.setTasks(tasks); // Render ngay
```

**Kotlin Android:**
```kotlin
// Room tự động enforce: KHÔNG cho phép query trên main thread
// viewModelScope tự động chuyển sang Dispatchers.IO
viewModelScope.launch {
    repository.createTask(task) // Chạy trên IO thread
}
// LiveData cập nhật UI trên main thread sau khi query xong
```

**Kết luận:** Android version tốt hơn — không block UI thread khi query database.

### 2. List Rendering

**Java Desktop:**
```java
// TaskListPanel.setTasks() — rebuild hoàn toàn
removeAll();
for (Task task : tasks) {
    add(new TaskItemPanel(task, ...)); // Tạo mới toàn bộ
}
revalidate(); repaint(); // Repaint toàn bộ
```

**Kotlin Android:**
```kotlin
// ListAdapter với DiffUtil — chỉ update items thay đổi
taskAdapter.submitList(tasks)
// DiffUtil tính diff trên background thread
// Chỉ animate/rebind các items thực sự thay đổi
```

**Kết luận:** Android version hiệu quả hơn nhiều với DiffUtil — O(n) diff thay vì O(n) rebuild.

### 3. Memory Management

**Java Desktop:** Swing tạo mới toàn bộ panel mỗi lần refresh → nhiều garbage.

**Android:** RecyclerView tái sử dụng ViewHolder (view recycling) → ít garbage hơn đáng kể.

---

## Các Tối Ưu Đã Áp Dụng

### Database
- `@Query` với nullable parameters thay vì SQL động → Room optimize query plan
- LiveData `switchMap` → hủy subscription cũ khi filter thay đổi, không leak
- `fallbackToDestructiveMigration()` cho dev → production nên dùng `Migration` class

### RecyclerView
- `DiffUtil.ItemCallback` với `areContentsTheSame` dựa trên `data class equals()`
- `nestedScrollingEnabled = false` khi trong NestedScrollView → tránh double scroll event
- `LinearLayoutManager` thay vì custom layout → tận dụng RecyclerView optimization

### Memory
- `viewModelScope` tự cancel coroutines khi ViewModel destroyed → không memory leak
- `ListAdapter` giữ reference đến list hiện tại, tự diff khi list mới được submit

---

## APK Size Breakdown (Ước tính Release)

| Thành phần | Kích thước (ước tính) |
|---|---|
| Kotlin runtime | ~0.5 MB (sau R8) |
| AndroidX core | ~0.3 MB |
| Material Components | ~0.8 MB |
| Room runtime | ~0.2 MB |
| ViewModel/LiveData | ~0.1 MB |
| App code + resources | ~0.3 MB |
| **Tổng** | **~2.2 MB** |

---

## Khuyến Nghị Tối Ưu Thêm (Tương Lai)

1. **Paging 3** — khi task list > 500 items, load theo trang
2. **WorkManager** — sync định kỳ nếu thêm cloud backup
3. **ProGuard rules** — thêm rules cho Room nếu build release bị lỗi
4. **Database index** — thêm `@Index` trên `priority`, `completedAt` nếu filter chậm
5. **Baseline Profiles** — Android 9+ giảm startup time ~30%
