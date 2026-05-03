package com.example.habittracker.data.entity;

import androidx.room.ColumnInfo;

/**
 * POJO (Plain Old Java Object) — не сущность БД, а вспомогательный класс
 * для получения данных привычки вместе с её статистикой одним SQL-запросом.
 *
 * Поля с @ColumnInfo должны точно совпадать с именами столбцов в SQL-запросе.
 * Без аннотации Room ищет поле по имени столбца напрямую, что ломается
 * при несовпадении camelCase и snake_case (например, createdAt vs created_at).
 */
public class HabitWithStats {

    // Основные поля привычки — маппятся из таблицы habits
    public long id;
    public String name;
    public String description;
    public String color;
    public String icon;

    // @ColumnInfo нужен, чтобы Room знал: поле createdAt = столбец created_at
    @ColumnInfo(name = "created_at")
    public long createdAt;

    // Аналогично: поле isActive соответствует столбцу is_active
    @ColumnInfo(name = "is_active")
    public boolean isActive;

    // Вычисляемые поля — результаты подзапросов из getHabitsWithStats().
    // Имена совпадают с алиасами в SQL, поэтому @ColumnInfo не нужен.
    public int completionsThisWeek;   // количество выполнений за последние 7 дней
    public int totalCompletions;      // всего выполнений за всё время
    public boolean completedToday;    // выполнена ли привычка сегодня
    public int currentStreak;         // текущая серия (заполняется отдельно в репозитории)
}
