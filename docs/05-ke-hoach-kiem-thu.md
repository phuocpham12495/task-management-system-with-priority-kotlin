# 05 — Kế Hoạch Kiểm Thử
> Vai trò: Kiến Trúc Sư QA

## Chiến Lược Kiểm Thử

```
E2E Tests (ít nhất)        ← Chậm, fragile, tốn kém
    ▲
Integration Tests           ← Test Room + ViewModel cùng nhau
    ▲
Unit Tests (nhiều nhất)    ← Nhanh, isolated, rẻ
```

---

## Unit Tests — ViewModel

```kotlin
// TaskViewModelTest.kt
class TaskViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var viewModel: TaskViewModel
    private lateinit var repository: FakeTaskRepository

    @Before
    fun setUp() {
        repository = FakeTaskRepository()
        viewModel = TaskViewModel(repository)
    }

    @Test
    fun `setFilter updates filter params correctly`() {
        viewModel.setFilter("High", "pending", "priority", "desc")
        assertEquals("High", viewModel.filterPriority.getOrAwaitValue())
        assertEquals("pending", viewModel.filterStatus.getOrAwaitValue())
    }

    @Test
    fun `clearFilters resets all filter params to null`() {
        viewModel.setFilter("High", "completed", "dueDate", "asc")
        viewModel.clearFilters()

        assertNull(viewModel.filterPriority.getOrAwaitValue())
        assertNull(viewModel.filterStatus.getOrAwaitValue())
        assertNull(viewModel.sortBy.getOrAwaitValue())
    }

    @Test
    fun `createTask calls repository createTask`() = runTest {
        val task = Task(title = "Test Task", priority = Task.PRIORITY_HIGH)
        viewModel.createTask(task)
        advanceUntilIdle()
        assertTrue(repository.insertedTasks.contains(task.title))
    }

    @Test
    fun `deleteTask calls repository deleteTask`() = runTest {
        viewModel.deleteTask(1)
        advanceUntilIdle()
        assertTrue(repository.deletedIds.contains(1))
    }

    @Test
    fun `toggleComplete flips isCompleted state`() = runTest {
        val task = Task(id = 1, title = "Test", completedAt = null)
        viewModel.toggleComplete(task)
        advanceUntilIdle()
        val updated = repository.updatedTasks.last()
        assertNotNull(updated.completedAt)
    }

    @Test
    fun `hasActiveFilters returns false when no filters`() {
        assertFalse(viewModel.hasActiveFilters())
    }

    @Test
    fun `hasActiveFilters returns true when priority filter set`() {
        viewModel.setFilter("High", null, null, null)
        assertTrue(viewModel.hasActiveFilters())
    }
}
```

---

## Unit Tests — Task Model

```kotlin
// TaskTest.kt
class TaskTest {

    @Test
    fun `isCompleted returns false when completedAt is null`() {
        val task = Task(title = "Test", completedAt = null)
        assertFalse(task.isCompleted)
    }

    @Test
    fun `isCompleted returns true when completedAt is set`() {
        val task = Task(title = "Test", completedAt = "2026-01-15T09:00:00")
        assertTrue(task.isCompleted)
    }

    @Test
    fun `isUrgent returns false when dueDate is null`() {
        val task = Task(title = "Test", dueDate = null)
        assertFalse(task.isUrgent)
    }

    @Test
    fun `isUrgent returns false when task is completed`() {
        val futureDate = LocalDateTime.now().plusHours(1).toString()
        val task = Task(title = "Test", dueDate = futureDate, completedAt = "2026-01-01T00:00:00")
        assertFalse(task.isUrgent)
    }

    @Test
    fun `isUrgent returns true when dueDate within 24h`() {
        val soonDate = LocalDateTime.now().plusHours(12).toString()
        val task = Task(title = "Test", dueDate = soonDate)
        assertTrue(task.isUrgent)
    }

    @Test
    fun `isUrgent returns true when dueDate in past`() {
        val pastDate = LocalDateTime.now().minusDays(1).toString()
        val task = Task(title = "Test", dueDate = pastDate)
        assertTrue(task.isUrgent)
    }

    @Test
    fun `priorityOrder correct for all values`() {
        assertEquals(1, Task(title = "T", priority = Task.PRIORITY_HIGH).priorityOrder)
        assertEquals(2, Task(title = "T", priority = Task.PRIORITY_MEDIUM).priorityOrder)
        assertEquals(3, Task(title = "T", priority = Task.PRIORITY_LOW).priorityOrder)
    }
}
```

---

## Unit Tests — DateUtils

```kotlin
// DateUtilsTest.kt
class DateUtilsTest {

    @Test
    fun `parseIso returns null for null input`() {
        assertNull(DateUtils.parseIso(null))
    }

    @Test
    fun `parseIso parses valid ISO string`() {
        val result = DateUtils.parseIso("2026-01-15T09:00:00")
        assertNotNull(result)
        assertEquals(2026, result!!.year)
        assertEquals(1, result.monthValue)
        assertEquals(15, result.dayOfMonth)
    }

    @Test
    fun `formatDisplay returns empty string for null`() {
        assertEquals("", DateUtils.formatDisplay(null))
    }

    @Test
    fun `parseFromInput returns null for empty string`() {
        assertNull(DateUtils.parseFromInput(""))
    }

    @Test
    fun `parseFromInput returns null for invalid format`() {
        assertNull(DateUtils.parseFromInput("invalid-date"))
    }

    @Test
    fun `parseFromInput returns ISO string for valid input`() {
        val result = DateUtils.parseFromInput("2026-01-15T09:00")
        assertNotNull(result)
        assertTrue(result!!.startsWith("2026-01-15T09:00"))
    }
}
```

---

## Integration Tests — Room Database

```kotlin
// TaskDaoTest.kt (instrumented test)
@RunWith(AndroidJUnit4::class)
class TaskDaoTest {

    private lateinit var database: TaskDatabase
    private lateinit var dao: TaskDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            TaskDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.taskDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndGetTask() = runTest {
        val task = Task(title = "Test Task", priority = Task.PRIORITY_HIGH)
        val id = dao.insertTask(task)
        val retrieved = dao.getTaskById(id.toInt())
        assertNotNull(retrieved)
        assertEquals("Test Task", retrieved!!.title)
    }

    @Test
    fun updateTask() = runTest {
        val task = Task(title = "Original")
        val id = dao.insertTask(task)
        val updated = task.copy(id = id.toInt(), title = "Updated")
        dao.updateTask(updated)
        val retrieved = dao.getTaskById(id.toInt())
        assertEquals("Updated", retrieved!!.title)
    }

    @Test
    fun deleteTask() = runTest {
        val task = Task(title = "To Delete")
        val id = dao.insertTask(task)
        dao.deleteTaskById(id.toInt())
        val retrieved = dao.getTaskById(id.toInt())
        assertNull(retrieved)
    }

    @Test
    fun getAllTasksLive_returnsAllTasks() {
        val tasks = listOf(
            Task(title = "Task 1"),
            Task(title = "Task 2"),
            Task(title = "Task 3")
        )
        runBlocking { tasks.forEach { dao.insertTask(it) } }

        val liveData = dao.getAllTasksLive()
        val result = liveData.getOrAwaitValue()
        assertEquals(3, result.size)
    }
}
```

---

## E2E Tests — Espresso

```kotlin
// MainActivityTest.kt
@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val activityRule = ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun addNewTask_appearsInList() {
        // Click FAB
        onView(withId(R.id.fabAddTask)).perform(click())

        // Nhập title
        onView(withId(R.id.etTitle)).perform(typeText("My New Task"), closeSoftKeyboard())

        // Chọn priority High
        onView(withId(R.id.spinnerPriority)).perform(click())
        onData(allOf(`is`(instanceOf(String::class.java)), `is`("High"))).perform(click())

        // Save
        onView(withId(R.id.btnSave)).perform(click())

        // Verify task xuất hiện trong list
        onView(withText("My New Task")).check(matches(isDisplayed()))
    }

    @Test
    fun deleteTask_removedFromList() {
        // Giả sử đã có task trong DB...
        onView(withId(R.id.btnDelete)).perform(click())

        // Confirm dialog
        onView(withText("Xóa")).perform(click())

        // Verify danh sách trống
        onView(withId(R.id.layoutEmptyState)).check(matches(isDisplayed()))
    }

    @Test
    fun filterByPriority_showsOnlyHighPriority() {
        onView(withId(R.id.spinnerPriority)).perform(click())
        onData(allOf(`is`(instanceOf(String::class.java)), `is`("High"))).perform(click())
        // Verify chỉ hiện High priority tasks
    }
}
```

---

## CI/CD Pipeline — GitHub Actions

```yaml
# .github/workflows/android.yml
name: Android CI

on:
  push:
    branches: [ main, develop ]
  pull_request:
    branches: [ main ]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Cache Gradle
        uses: actions/cache@v3
        with:
          path: ~/.gradle/caches
          key: gradle-${{ hashFiles('**/*.gradle') }}

      - name: Run Unit Tests
        run: ./gradlew test

      - name: Build Debug APK
        run: ./gradlew assembleDebug

      - name: Upload APK artifact
        uses: actions/upload-artifact@v3
        with:
          name: debug-apk
          path: app/build/outputs/apk/debug/app-debug.apk

  instrumented_tests:
    runs-on: macos-latest  # macOS hỗ trợ hardware acceleration cho emulator
    steps:
      - uses: actions/checkout@v4
      - name: Run Instrumented Tests
        uses: reactivecircus/android-emulator-runner@v2
        with:
          api-level: 34
          script: ./gradlew connectedAndroidTest
```
