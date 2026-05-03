package com.example.habittracker.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Сущность для таблицы "habit_completions" — фиксирует факт выполнения привычки за день.
 *
 * ForeignKey с onDelete = CASCADE: при удалении привычки все её выполнения удаляются автоматически.
 * Index на habit_id ускоряет запросы "все выполнения для привычки X".
 */
@Entity(
    tableName = "habit_completions",
    foreignKeys = @ForeignKey(
        entity = Habit.class,
        parentColumns = "id",
        childColumns = "habit_id",
        onDelete = ForeignKey.CASCADE
    ),
    indices = {@Index("habit_id")}
)
public class HabitCompletion {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "habit_id")
    public long habitId;

    /**
     * Дата выполнения в формате "yyyy-MM-dd".
     * Строковый ISO-формат удобен для сравнений в SQL.
     */
    @ColumnInfo(name = "date")
    public String date;

    @ColumnInfo(name = "completed_at")
    public long completedAt;

    /** Пустой конструктор — используется Room при чтении из БД */
    public HabitCompletion() {}

    /**
     * Конструктор для создания отметки в коде.
     * @Ignore — говорим Room использовать только no-arg конструктор,
     * этот конструктор предназначен для ручного создания объектов.
     */
    @Ignore
    public HabitCompletion(long habitId, String date) {
        this.habitId = habitId;
        this.date = date;
        this.completedAt = System.currentTimeMillis();
    }
}
