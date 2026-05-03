package com.example.habittracker.util;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Утилитарный класс для работы с датами.
 * Все методы статические — создавать объект DateUtils не нужно.
 *
 * Формат дат в БД: "yyyy-MM-dd" (ISO 8601).
 * Такой формат удобен для сортировки в SQL — лексикографический порядок
 * совпадает с хронологическим.
 */
public class DateUtils {

    /** Общий форматтер для сохранения/чтения дат из БД */
    public static final SimpleDateFormat SDF = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    /** Возвращает сегодняшнюю дату в формате "yyyy-MM-dd" */
    public static String today() {
        return SDF.format(new Date());
    }

    /**
     * Возвращает дату N дней назад в формате "yyyy-MM-dd".
     * Например, daysAgo(6) = начало последней недели (7 дней включая сегодня).
     */
    public static String daysAgo(int days) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -days);
        return SDF.format(cal.getTime());
    }

    /**
     * Форматирует ISO-дату для отображения пользователю.
     * Например: "2024-03-15" → "15 мар"
     */
    public static String formatDisplay(String isoDate) {
        try {
            Date d = SDF.parse(isoDate);
            SimpleDateFormat display = new SimpleDateFormat("d MMM", Locale.getDefault());
            return display.format(d);
        } catch (Exception e) {
            return isoDate; // если парсинг не удался — возвращаем как есть
        }
    }

    /**
     * Вычисляет текущую серию (streak) по списку дат выполнения.
     *
     * Алгоритм:
     * 1. Берём последнюю дату — если это не сегодня и не вчера, серия = 0
     *    (допускаем вчера, чтобы серия не обнулялась в начале дня)
     * 2. Идём от последней даты назад, проверяя каждый день подряд
     * 3. Как только пропуск — останавливаемся
     *
     * @param sortedDatesDesc даты в формате "yyyy-MM-dd", отсортированные от новых к старым
     * @return длина серии в днях
     */
    public static int calculateStreak(List<String> sortedDatesDesc) {
        if (sortedDatesDesc == null || sortedDatesDesc.isEmpty()) return 0;

        String todayStr = today();
        String yesterdayStr = daysAgo(1);

        // Серия активна только если последнее выполнение — сегодня или вчера
        String latest = sortedDatesDesc.get(0);
        if (!latest.equals(todayStr) && !latest.equals(yesterdayStr)) return 0;

        int streak = 0;
        Calendar cal = Calendar.getInstance();

        // Начинаем отсчёт с сегодня или вчера (в зависимости от последней даты)
        if (!latest.equals(todayStr)) {
            cal.add(Calendar.DAY_OF_YEAR, -1);
        }

        // Проверяем каждый день подряд
        for (String dateStr : sortedDatesDesc) {
            String expected = SDF.format(cal.getTime());
            if (dateStr.equals(expected)) {
                streak++;
                cal.add(Calendar.DAY_OF_YEAR, -1); // переходим к предыдущему дню
            } else {
                break; // пропуск — серия прервана
            }
        }
        return streak;
    }

    /**
     * Возвращает список дат последних 7 дней включая сегодня.
     * Порядок: от 6 дней назад до сегодня (хронологический).
     * Используется для построения сетки недели на экране деталей.
     */
    public static List<String> getLast7Days() {
        List<String> days = new ArrayList<>();
        Calendar cal = Calendar.getInstance();
        for (int i = 6; i >= 0; i--) {
            Calendar c = (Calendar) cal.clone();
            c.add(Calendar.DAY_OF_YEAR, -i);
            days.add(SDF.format(c.getTime()));
        }
        return days;
    }

    /**
     * Возвращает короткое название дня недели для отображения в сетке.
     * Например: "2024-03-15" → "Пт"
     */
    public static String getDayLabel(String isoDate) {
        try {
            Date d = SDF.parse(isoDate);
            SimpleDateFormat sdf = new SimpleDateFormat("EEE", Locale.getDefault());
            return sdf.format(d);
        } catch (Exception e) {
            return "";
        }
    }
}
