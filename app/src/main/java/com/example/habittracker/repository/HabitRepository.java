package com.example.habittracker.repository;

import android.app.Application;
import androidx.lifecycle.LiveData;
import com.example.habittracker.data.dao.HabitDao;
import com.example.habittracker.data.database.AppDatabase;
import com.example.habittracker.data.entity.Habit;
import com.example.habittracker.data.entity.HabitCompletion;
import com.example.habittracker.data.entity.HabitWithStats;
import com.example.habittracker.util.DateUtils;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Repository — паттерн, который скрывает источник данных от ViewModel.
 *
 * ViewModel не знает, откуда берутся данные (БД, сеть, кэш) — она просто
 * вызывает методы репозитория. Это упрощает тестирование и замену источника.
 *
 * Все операции записи выполняются через ExecutorService в фоновом потоке,
 * потому что Room запрещает операции с БД на главном (UI) потоке.
 */
public class HabitRepository {

    private final HabitDao habitDao;

    /**
     * Однопоточный исполнитель для фоновых операций с БД.
     * Single thread гарантирует последовательность операций (нет гонки данных).
     */
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public HabitRepository(Application application) {
        // Получаем единственный экземпляр БД и нужный DAO
        AppDatabase db = AppDatabase.getInstance(application);
        habitDao = db.habitDao();
    }

    // ===================== Чтение (возвращают LiveData — UI обновляется автоматически) =====================

    /** Все активные привычки для отображения в списке */
    public LiveData<List<Habit>> getAllActiveHabits() {
        return habitDao.getAllActiveHabits();
    }

    /**
     * Привычки со статистикой для главного экрана.
     * Даты вычисляются здесь, чтобы DAO не зависел от логики дат.
     */
    public LiveData<List<HabitWithStats>> getHabitsWithStats() {
        String today = DateUtils.today();
        String weekStart = DateUtils.daysAgo(6); // 6 дней назад = последние 7 дней
        return habitDao.getHabitsWithStats(today, weekStart);
    }

    /** Одна привычка по ID для экрана деталей */
    public LiveData<Habit> getHabitById(long id) {
        return habitDao.getHabitById(id);
    }

    /** История выполнений привычки для построения сетки дней */
    public LiveData<List<HabitCompletion>> getCompletionsForHabit(long habitId) {
        return habitDao.getCompletionsForHabit(habitId);
    }

    // ===================== Запись (выполняются в фоновом потоке) =====================

    /**
     * Добавляет новую привычку в БД.
     * Callback нужен, если после вставки нужно получить ID (например, сразу открыть детали).
     */
    public void insertHabit(Habit habit, OnInsertCallback callback) {
        executor.execute(() -> {
            long id = habitDao.insertHabit(habit);
            if (callback != null) callback.onInserted(id);
        });
    }

    /** Обновляет существующую привычку (изменение имени, цвета, иконки) */
    public void updateHabit(Habit habit) {
        executor.execute(() -> habitDao.updateHabit(habit));
    }

    /** Удаляет привычку вместе со всеми её выполнениями (CASCADE в БД) */
    public void deleteHabit(Habit habit) {
        executor.execute(() -> habitDao.deleteHabit(habit));
    }

    /**
     * Переключает выполнение привычки на указанную дату (toggle):
     * - если уже выполнена — снимает отметку (DELETE)
     * - если не выполнена — добавляет отметку (INSERT)
     *
     * @param onDone вызывается после завершения операции (можно null)
     */
    public void toggleCompletion(long habitId, String date, Runnable onDone) {
        executor.execute(() -> {
            boolean alreadyDone = habitDao.isCompletedOnDate(habitId, date);
            if (alreadyDone) {
                habitDao.deleteCompletion(habitId, date);
            } else {
                habitDao.insertCompletion(new HabitCompletion(habitId, date));
            }
            if (onDone != null) onDone.run();
        });
    }

    /**
     * Загружает данные для экрана статистики:
     * - habitStats: сколько раз выполнялась каждая привычка (для пирога)
     * - dayCounts: сколько привычек выполнялось каждый день (для гистограммы)
     *
     * Результат возвращается через callback, так как это синхронные запросы БД
     * и UI нужно обновить после их завершения через runOnUiThread.
     */
    public void getHabitStats(String from, OnStatsCallback callback) {
        executor.execute(() -> {
            List<HabitDao.HabitStat> stats = habitDao.getHabitStats(from);
            List<HabitDao.DayCount> days = habitDao.getCompletionsByDay(from);
            if (callback != null) callback.onResult(stats, days);
        });
    }

    /**
     * Вычисляет серию (streak) для привычки.
     * Логика вынесена в Java (не SQL), так как требует последовательного перебора дат.
     */
    public void getStreakForHabit(long habitId, OnStreakCallback callback) {
        executor.execute(() -> {
            // Получаем все даты выполнения, отсортированные от новых к старым
            List<String> dates = habitDao.getCompletionDatesForHabit(habitId);
            int streak = DateUtils.calculateStreak(dates);
            if (callback != null) callback.onResult(streak);
        });
    }

    // ===================== Интерфейсы обратного вызова =====================

    /** Вызывается после вставки привычки, передаёт присвоенный ID */
    public interface OnInsertCallback {
        void onInserted(long id);
    }

    /** Вызывается после загрузки статистики */
    public interface OnStatsCallback {
        void onResult(List<HabitDao.HabitStat> stats, List<HabitDao.DayCount> days);
    }

    /** Вызывается после вычисления серии */
    public interface OnStreakCallback {
        void onResult(int streak);
    }
}
