package com.example.habittracker.ui.habits;

import android.graphics.Color;
import android.os.Bundle;
import android.view.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import com.example.habittracker.R;
import com.example.habittracker.databinding.FragmentHabitDetailBinding;
import com.example.habittracker.viewmodel.HabitViewModel;
import com.example.habittracker.data.entity.Habit;
import com.example.habittracker.data.entity.HabitCompletion;
import com.example.habittracker.util.DateUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.*;

/**
 * Экран деталей привычки — показывает полную информацию и историю выполнений.
 */
public class HabitDetailFragment extends Fragment {

    private FragmentHabitDetailBinding binding;
    private HabitViewModel viewModel;
    private long habitId = -1;

    // Храним ссылку на загруженную привычку для операции удаления
    private Habit loadedHabit = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHabitDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(HabitViewModel.class);

        // Получаем habitId из аргументов навигации
        if (getArguments() != null) {
            habitId = getArguments().getLong("habitId", -1);
        }

        // Если ID не передан — некорректное состояние, возвращаемся назад
        if (habitId == -1) {
            Navigation.findNavController(view).popBackStack();
            return;
        }

        // Подписываемся на данные привычки
        viewModel.getHabitById(habitId).observe(getViewLifecycleOwner(), habit -> {
            if (habit == null) return;
            loadedHabit = habit; // сохраняем для удаления
            binding.tvHabitName.setText(habit.name);
            binding.tvHabitIcon.setText(habit.icon != null ? habit.icon : "⭐");
            binding.tvDescription.setText(
                habit.description != null && !habit.description.isEmpty()
                    ? habit.description : "Нет описания");
            try {
                binding.colorAccent.setBackgroundColor(Color.parseColor(habit.color));
            } catch (Exception ignored) {}
        });

        // Подписываемся на историю выполнений
        viewModel.getCompletionsForHabit(habitId).observe(getViewLifecycleOwner(), completions -> {
            updateWeekGrid(completions);
            binding.tvTotalCompletions.setText(String.valueOf(completions.size()));
        });

        // Серия — вычисляется в фоне, обновляем UI через runOnUiThread
        viewModel.getStreak(habitId, streak -> {
            if (getActivity() != null) {
                requireActivity().runOnUiThread(() -> {
                    if (binding != null) {
                        binding.tvStreak.setText(streak + " дней");
                    }
                });
            }
        });

        // Кнопка редактирования
        binding.btnEdit.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putLong("habitId", habitId);
            Navigation.findNavController(v).navigate(R.id.action_detail_to_addHabit, args);
        });

        // Кнопка удаления — диалог подтверждения
        binding.btnDelete.setOnClickListener(v -> {
            new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Удалить привычку?")
                .setMessage("Все данные о выполнении будут удалены")
                .setPositiveButton("Удалить", (d, w) -> {
                    // Используем loadedHabit вместо повторного observe — безопаснее
                    if (loadedHabit != null) {
                        viewModel.deleteHabit(loadedHabit);
                        Navigation.findNavController(requireView()).popBackStack();
                    }
                })
                .setNegativeButton("Отмена", null)
                .show();
        });

        binding.btnBack.setOnClickListener(v ->
            Navigation.findNavController(v).popBackStack());
    }

    /**
     * Строит сетку последних 7 дней программно.
     * Фиолетовый кружок = выполнено, серый = нет.
     */
    private void updateWeekGrid(List<HabitCompletion> completions) {
        // Set для быстрой проверки выполнения за конкретный день O(1)
        Set<String> doneSet = new HashSet<>();
        for (HabitCompletion c : completions) {
            doneSet.add(c.date);
        }

        List<String> last7 = DateUtils.getLast7Days();
        binding.weekGridContainer.removeAllViews();

        // Горизонтальный ряд из 7 ячеек
        android.widget.LinearLayout row = new android.widget.LinearLayout(requireContext());
        row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        row.setWeightSum(7);

        for (String day : last7) {
            android.widget.LinearLayout cell = new android.widget.LinearLayout(requireContext());
            cell.setOrientation(android.widget.LinearLayout.VERTICAL);
            cell.setGravity(android.view.Gravity.CENTER);
            android.widget.LinearLayout.LayoutParams lp =
                new android.widget.LinearLayout.LayoutParams(0,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(4, 0, 4, 0);
            cell.setLayoutParams(lp);

            // Подпись дня (Пн, Вт, ...)
            android.widget.TextView label = new android.widget.TextView(requireContext());
            label.setText(DateUtils.getDayLabel(day));
            label.setTextSize(10);
            label.setGravity(android.view.Gravity.CENTER);

            // Кружок-индикатор
            android.view.View dot = new android.view.View(requireContext());
            float density = requireContext().getResources().getDisplayMetrics().density;
            int size = (int)(32 * density);
            android.widget.LinearLayout.LayoutParams dotLp =
                new android.widget.LinearLayout.LayoutParams(size, size);
            dotLp.topMargin = 4;
            dot.setLayoutParams(dotLp);

            android.graphics.drawable.GradientDrawable shape =
                new android.graphics.drawable.GradientDrawable();
            shape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            shape.setColor(doneSet.contains(day)
                ? Color.parseColor("#6200EA")
                : Color.parseColor("#E0E0E0"));
            dot.setBackground(shape);

            cell.addView(label);
            cell.addView(dot);
            row.addView(cell);
        }
        binding.weekGridContainer.addView(row);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
