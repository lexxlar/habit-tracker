package com.example.habittracker.ui.statistics;

import android.graphics.Color;
import android.os.Bundle;
import android.view.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.example.habittracker.databinding.FragmentStatisticsBinding;
import com.example.habittracker.viewmodel.HabitViewModel;
import com.example.habittracker.data.dao.HabitDao;
import com.example.habittracker.util.DateUtils;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.*;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import java.util.*;

/**
 * Экран статистики — визуализация данных с помощью библиотеки MPAndroidChart.
 *
 * Содержит два графика:
 * - Гистограмма (BarChart): активность по дням за последние 7 дней
 * - Круговая диаграмма (PieChart): распределение выполнений по привычкам за 30 дней
 *
 * Данные загружаются через callback из фонового потока, поэтому обновление UI
 * выполняется через requireActivity().runOnUiThread().
 */
public class StatisticsFragment extends Fragment {

    private FragmentStatisticsBinding binding;
    private HabitViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentStatisticsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(HabitViewModel.class);

        // Периоды для графиков
        String from30 = DateUtils.daysAgo(29); // последние 30 дней (для пирога)
        String from7 = DateUtils.daysAgo(6);   // последние 7 дней (для гистограммы)

        // Загружаем статистику в фоновом потоке, рисуем графики в UI-потоке
        viewModel.getStatsData(from30, (habitStats, dayCounts) ->
            requireActivity().runOnUiThread(() -> {
                setupPieChart(habitStats);
                setupBarChart(dayCounts, from7);
            })
        );

        // Показываем общее количество привычек в заголовке
        viewModel.getAllActiveHabits().observe(getViewLifecycleOwner(), habits -> {
            binding.tvTotalHabits.setText("Привычек: " + habits.size());
        });
    }

    /**
     * Настраивает круговую диаграмму распределения выполнений по привычкам.
     *
     * Каждый сектор = одна привычка, размер сектора = количество выполнений.
     * Цвет сектора берётся из настроек привычки.
     *
     * @param stats список привычек с количеством выполнений за 30 дней
     */
    private void setupPieChart(List<HabitDao.HabitStat> stats) {
        if (stats == null || stats.isEmpty()) {
            binding.pieChart.setNoDataText("Нет данных за 30 дней");
            return;
        }

        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();

        for (HabitDao.HabitStat stat : stats) {
            if (stat.total > 0) { // не включаем привычки с 0 выполнений
                entries.add(new PieEntry(stat.total, stat.name));
                try {
                    colors.add(Color.parseColor(stat.color));
                } catch (Exception e) {
                    colors.add(Color.parseColor("#6200EA")); // дефолт если цвет некорректный
                }
            }
        }

        if (entries.isEmpty()) {
            binding.pieChart.setNoDataText("Нет выполненных привычек");
            return;
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(colors);
        dataSet.setValueTextSize(11f);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setSliceSpace(2f); // зазор между секторами

        PieData pieData = new PieData(dataSet);

        // Настраиваем внешний вид диаграммы
        binding.pieChart.setData(pieData);
        binding.pieChart.setDrawHoleEnabled(true);     // "пончик" — отверстие в центре
        binding.pieChart.setHoleRadius(40f);
        binding.pieChart.setTransparentCircleRadius(45f);
        binding.pieChart.getDescription().setEnabled(false); // убираем подпись "Description"
        binding.pieChart.getLegend().setEnabled(true);
        binding.pieChart.getLegend().setWordWrapEnabled(true);
        binding.pieChart.setCenterText("30 дней");
        binding.pieChart.setCenterTextSize(12f);
        binding.pieChart.animateY(800); // анимация появления за 800мс
        binding.pieChart.invalidate();  // принудительная перерисовка
    }

    /**
     * Настраивает гистограмму активности за последние 7 дней.
     *
     * По оси X — дни недели (Пн, Вт, ...), по оси Y — количество выполненных привычек.
     * Использует Map для быстрого поиска данных по дате.
     *
     * @param dayCounts данные из БД: дата → количество выполнений
     * @param from7 дата начала периода (6 дней назад)
     */
    private void setupBarChart(List<HabitDao.DayCount> dayCounts, String from7) {
        // Получаем список последних 7 дней в хронологическом порядке
        List<String> last7 = DateUtils.getLast7Days();

        // Преобразуем список в Map для быстрого доступа по дате O(1)
        Map<String, Integer> countMap = new HashMap<>();
        if (dayCounts != null) {
            for (HabitDao.DayCount dc : dayCounts) {
                countMap.put(dc.date, dc.cnt);
            }
        }

        // Формируем данные для графика: индекс 0..6 = позиция столбца
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < last7.size(); i++) {
            String day = last7.get(i);
            int count = countMap.containsKey(day) ? countMap.get(day) : 0;
            entries.add(new BarEntry(i, count));
            labels.add(DateUtils.getDayLabel(day)); // "Пн", "Вт" и т.д.
        }

        BarDataSet dataSet = new BarDataSet(entries, "Выполнено за день");
        dataSet.setColor(Color.parseColor("#6200EA"));
        dataSet.setValueTextSize(10f);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f); // ширина столбца (от 0 до 1)

        BarChart chart = binding.barChart;
        chart.setData(barData);
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setFitBars(true); // подгоняем ось X под количество столбцов

        // Настройка оси X: подписи дней снизу
        XAxis xAxis = chart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f); // один столбец = одно деление

        chart.getAxisRight().setEnabled(false);      // убираем правую ось Y
        chart.getAxisLeft().setGranularity(1f);      // только целые числа на оси Y
        chart.animateY(600);
        chart.invalidate();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
