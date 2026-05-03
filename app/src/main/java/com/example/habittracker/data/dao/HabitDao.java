package com.example.habittracker.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.*;

import com.example.habittracker.data.entity.Habit;
import com.example.habittracker.data.entity.HabitCompletion;
import com.example.habittracker.data.entity.HabitWithStats;

import java.util.List;

/**
 * DAO (Data Access Object) — интерфейс для работы с базой данных.
 * Room генерирует реализацию этого интерфейса автоматически при компиляции.
 *
 * LiveData<T> — особый тип: UI автоматически обновляется при изменении данных в БД.
 * Методы без LiveData выполняются синхронно, поэтому их нужно вызывать из фонового потока.
 */
@Dao
public interface HabitDao {

    // ===================== CRUD для привычек =====================

    /**
     * Вставляет новую привычку в БД.
     * @return ID вставленной записи (autoGenerate)
     */
    @Insert
    long insertHabit(Habit habit);

    /** Обновляет существующую привычку (ищет по id) */
    @Update
    void updateHabit(Habit habit);

    /** Удаляет привычку (каскадно удалит все её выполнения) */
    @Delete
    void deleteHabit(Habit habit);

    /**
     * Возвращает все активные привычки, отсортированные по дате создания.
     * LiveData обновляет список в UI автоматически при любом изменении таблицы.
     */
    @Query("SELECT * FROM habits WHERE is_active = 1 ORDER BY created_at DESC")
    LiveData<List<Habit>> getAllActiveHabits();

    /** Возвращает одну привычку по ID — используется на экране деталей */
    @Query("SELECT * FROM habits WHERE id = :id")
    LiveData<Habit> getHabitById(long id);

    // ===================== CRUD для выполнений =====================

    /** Добавляет отметку о выполнении привычки за конкретный день */
    @Insert
    void insertCompletion(HabitCompletion completion);

    /** Удаляет отметку выполнения (для отмены — "снять галочку") */
    @Query("DELETE FROM habit_completions WHERE habit_id = :habitId AND date = :date")
    void deleteCompletion(long habitId, String date);

    /**
     * Возвращает все выполнения привычки в обратном хронологическом порядке.
     * Используется на экране деталей для построения сетки дней.
     */
    @Query("SELECT * FROM habit_completions WHERE habit_id = :habitId ORDER BY date DESC")
    LiveData<List<HabitCompletion>> getCompletionsForHabit(long habitId);

    /**
     * Проверяет, выполнена ли привычка в указанный день.
     * EXISTS возвращает 1 (true) или 0 (false).
     */
    @Query("SELECT EXISTS(SELECT 1 FROM habit_completions WHERE habit_id = :habitId AND date = :date)")
    boolean isCompletedOnDate(long habitId, String date);

    /**
     * Возвращает список дат выполнения привычки (для расчёта серии).
     * Сортировка по убыванию — чтобы начинать с самой последней даты.
     */
    @Query("SELECT date FROM habit_completions WHERE habit_id = :habitId ORDER BY date DESC")
    List<String> getCompletionDatesForHabit(long habitId);

    // ===================== Статистика =====================

    /** Считает количество выполнений привычки начиная с указанной даты */
    @Query("SELECT COUNT(*) FROM habit_completions WHERE habit_id = :habitId AND date >= :weekStart")
    int getCompletionsCountSince(long habitId, String weekStart);

    /** Считает общее количество выполнений привычки за всё время */
    @Query("SELECT COUNT(*) FROM habit_completions WHERE habit_id = :habitId")
    int getTotalCompletions(long habitId);

    /**
     * Главный запрос главного экрана — возвращает привычки со статистикой.
     *
     * Для каждой привычки вычисляет через подзапросы:
     * - completionsThisWeek: выполнения за 7 дней (от weekStart до сегодня)
     * - totalCompletions: всего выполнений
     * - completedToday: выполнена ли сегодня (COUNT > 0 = true = 1)
     * - currentStreak: заглушка 0 (серия вычисляется отдельно в Java для сложной логики)
     */
    @Query("SELECT h.*, " +
           "(SELECT COUNT(*) FROM habit_completions c WHERE c.habit_id = h.id AND c.date >= :weekStart) as completionsThisWeek, " +
           "(SELECT COUNT(*) FROM habit_completions c2 WHERE c2.habit_id = h.id) as totalCompletions, " +
           "(SELECT COUNT(*) > 0 FROM habit_completions c3 WHERE c3.habit_id = h.id AND c3.date = :today) as completedToday, " +
           "0 as currentStreak " +
           "FROM habits h WHERE h.is_active = 1 ORDER BY h.created_at DESC")
    LiveData<List<HabitWithStats>> getHabitsWithStats(String today, String weekStart);

    /**
     * Группирует выполнения по дням за период.
     * Используется для построения гистограммы активности.
     * @param from начальная дата в формате "yyyy-MM-dd"
     */
    @Query("SELECT date, COUNT(*) as cnt FROM habit_completions WHERE date >= :from GROUP BY date ORDER BY date ASC")
    List<DayCount> getCompletionsByDay(String from);

    /**
     * Статистика по каждой привычке — сколько раз выполнялась за период.
     * Используется для круговой диаграммы на экране статистики.
     * LEFT JOIN нужен, чтобы включить привычки с 0 выполнений.
     */
    @Query("SELECT h.id, h.name, h.color, COUNT(c.id) as total FROM habits h " +
           "LEFT JOIN habit_completions c ON h.id = c.habit_id AND c.date >= :from " +
           "WHERE h.is_active = 1 GROUP BY h.id ORDER BY total DESC")
    List<HabitStat> getHabitStats(String from);

    // ===================== Вспомогательные POJO для raw-запросов =====================

    /** Результат группировки выполнений по дням (для гистограммы) */
    class DayCount {
        public String date; // дата в формате "yyyy-MM-dd"
        public int cnt;     // количество выполнений в этот день
    }

    /** Статистика одной привычки за период (для круговой диаграммы) */
    class HabitStat {
        public long id;
        public String name;
        public String color;
        public int total; // суммарное количество выполнений
    }
}
