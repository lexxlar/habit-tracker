package com.example.habittracker.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

/**
 * Сущность (Entity) — описывает таблицу "habits" в базе данных Room (SQLite).
 * Каждый объект Habit = одна строка в таблице.
 */
@Entity(tableName = "habits")
public class Habit {

    /** Автоинкрементный первичный ключ — Room сам назначает ID при вставке */
    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "name")
    public String name;

    @ColumnInfo(name = "description")
    public String description;

    /** Цвет в формате HEX, например "#FF5722" */
    @ColumnInfo(name = "color")
    public String color;

    /** Emoji-иконка привычки, например "💪" */
    @ColumnInfo(name = "icon")
    public String icon;

    /** Время создания в миллисекундах */
    @ColumnInfo(name = "created_at")
    public long createdAt;

    /** Флаг активности (false = мягкое удаление) */
    @ColumnInfo(name = "is_active")
    public boolean isActive;

    /**
     * Пустой конструктор — используется Room при чтении из БД.
     * Room всегда выбирает no-arg конструктор для создания объектов.
     */
    public Habit() {}

    /**
     * Конструктор для создания новой привычки в коде.
     * @Ignore сообщает Room: "этот конструктор не для тебя, не путайся".
     * Без @Ignore Room выдаёт предупреждение о нескольких подходящих конструкторах.
     */
    @Ignore
    public Habit(String name, String description, String color, String icon) {
        this.name = name;
        this.description = description;
        this.color = color;
        this.icon = icon;
        this.createdAt = System.currentTimeMillis();
        this.isActive = true;
    }
}
