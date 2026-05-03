package com.example.habittracker.data.database;

import android.content.Context;
import androidx.room.*;
import com.example.habittracker.data.dao.HabitDao;
import com.example.habittracker.data.entity.Habit;
import com.example.habittracker.data.entity.HabitCompletion;

/**
 * Главный класс базы данных — точка входа для всей работы с Room.
 *
 * @Database — аннотация Room, которая:
 *   - entities: перечисляет все таблицы БД
 *   - version: версия схемы (увеличивать при изменении структуры таблиц)
 *   - exportSchema: false — отключает экспорт схемы в JSON (не нужен для учебного проекта)
 *
 * Паттерн Singleton гарантирует, что во всём приложении существует
 * только один экземпляр базы данных — это важно для корректной работы SQLite.
 */
@Database(entities = {Habit.class, HabitCompletion.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    /** Единственный экземпляр БД (volatile — видим из разных потоков) */
    private static volatile AppDatabase INSTANCE;

    /**
     * Абстрактный метод — Room генерирует реализацию автоматически.
     * Возвращает DAO для работы с таблицами habits и habit_completions.
     */
    public abstract HabitDao habitDao();

    /**
     * Получить экземпляр базы данных (Singleton с двойной проверкой блокировки).
     *
     * Двойная проверка (double-checked locking) нужна для потокобезопасности:
     * первая проверка — быстрая, без синхронизации;
     * вторая — внутри synchronized блока, чтобы не создать два экземпляра
     * при одновременном вызове из разных потоков.
     *
     * @param context используем applicationContext, чтобы не хранить ссылку на Activity
     */
    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "habit_tracker.db" // имя файла БД на устройстве
                    ).build();
                }
            }
        }
        return INSTANCE;
    }
}
