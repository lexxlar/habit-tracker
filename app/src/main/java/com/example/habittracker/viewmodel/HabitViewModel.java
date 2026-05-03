package com.example.habittracker.viewmodel;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.*;
import com.example.habittracker.data.dao.HabitDao;
import com.example.habittracker.data.entity.Habit;
import com.example.habittracker.data.entity.HabitCompletion;
import com.example.habittracker.data.entity.HabitWithStats;
import com.example.habittracker.repository.HabitRepository;
import com.example.habittracker.util.DateUtils;

import java.util.List;

/**
 * ViewModel — хранит данные для UI и переживает пересоздание Activity/Fragment
 * (например, при повороте экрана).
 *
 * Наследуем AndroidViewModel (а не ViewModel), так как нам нужен Application
 * для создания репозитория и доступа к БД.
 *
 * Принцип работы:
 * Fragment подписывается на LiveData через observe() → при изменении данных
 * в БД LiveData автоматически уведомляет Fragment → UI перерисовывается.
 */
public class HabitViewModel extends AndroidViewModel {

    private final HabitRepository repository;

    /**
     * LiveData со списком привычек + статистика для главного экрана.
     * Инициализируется один раз в конструкторе — не пересоздаётся при повороте.
     */
    private final LiveData<List<HabitWithStats>> habitsWithStats;

    /** MutableLiveData для передачи ошибок валидации во фрагмент */
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public HabitViewModel(@NonNull Application application) {
        super(application);
        repository = new HabitRepository(application);
        // Получаем LiveData один раз — Room сам обновит при изменении БД
        habitsWithStats = repository.getHabitsWithStats();
    }

    // ===================== Геттеры LiveData для подписки во фрагментах =====================

    /** LiveData с привычками + статистикой (главный экран) */
    public LiveData<List<HabitWithStats>> getHabitsWithStats() {
        return habitsWithStats;
    }

    /** LiveData со всеми активными привычками (без статистики) */
    public LiveData<List<Habit>> getAllActiveHabits() {
        return repository.getAllActiveHabits();
    }

    /** LiveData для одной привычки — используется на экране деталей и редактирования */
    public LiveData<Habit> getHabitById(long id) {
        return repository.getHabitById(id);
    }

    /** LiveData с историей выполнений — для сетки дней на экране деталей */
    public LiveData<List<HabitCompletion>> getCompletionsForHabit(long habitId) {
        return repository.getCompletionsForHabit(habitId);
    }

    /** LiveData для отображения ошибок (например, пустое название) */
    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    // ===================== Действия пользователя =====================

    /**
     * Создаёт новую привычку с валидацией.
     * Если название пустое — пишет ошибку в errorMessage, не сохраняет.
     */
    public void addHabit(String name, String description, String color, String icon) {
        if (name == null || name.trim().isEmpty()) {
            errorMessage.setValue("Введите название привычки");
            return;
        }
        Habit habit = new Habit(name.trim(), description, color, icon);
        repository.insertHabit(habit, null);
    }

    /** Сохраняет изменения существующей привычки */
    public void updateHabit(Habit habit) {
        repository.updateHabit(habit);
    }

    /** Удаляет привычку (вместе со всеми выполнениями — каскадно) */
    public void deleteHabit(Habit habit) {
        repository.deleteHabit(habit);
    }

    /**
     * Переключает выполнение привычки на СЕГОДНЯ.
     * Вызывается при нажатии кнопки-галочки в списке.
     */
    public void toggleTodayCompletion(long habitId) {
        String today = DateUtils.today();
        repository.toggleCompletion(habitId, today, null);
    }

    /**
     * Загружает данные для экрана статистики.
     * @param fromDate начальная дата периода (формат "yyyy-MM-dd")
     * @param callback вызывается в фоновом потоке — нужен runOnUiThread для обновления UI
     */
    public void getStatsData(String fromDate, HabitRepository.OnStatsCallback callback) {
        repository.getHabitStats(fromDate, callback);
    }

    /**
     * Вычисляет серию для конкретной привычки.
     * @param callback вызывается в фоновом потоке
     */
    public void getStreak(long habitId, HabitRepository.OnStreakCallback callback) {
        repository.getStreakForHabit(habitId, callback);
    }
}
