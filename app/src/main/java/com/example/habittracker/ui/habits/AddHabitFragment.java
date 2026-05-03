package com.example.habittracker.ui.habits;

import android.graphics.Color;
import android.os.Bundle;
import android.view.*;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import com.example.habittracker.R;
import com.example.habittracker.data.entity.Habit;
import com.example.habittracker.databinding.FragmentAddHabitBinding;
import com.example.habittracker.viewmodel.HabitViewModel;
import com.google.android.material.chip.Chip;

/**
 * Экран добавления и редактирования привычки.
 *
 * Один фрагмент выполняет две роли:
 * - habitId == -1: режим создания новой привычки
 * - habitId != -1: режим редактирования существующей
 *
 * Это стандартная практика в Android — переиспользовать фрагменты
 * вместо создания двух почти одинаковых экранов.
 */
public class AddHabitFragment extends Fragment {

    private FragmentAddHabitBinding binding;
    private HabitViewModel viewModel;

    /** Текущий выбранный цвет в формате HEX */
    private String selectedColor = "#6200EA";

    /** Текущая выбранная emoji-иконка */
    private String selectedIcon = "⭐";

    /** Доступные цвета для выбора */
    private final String[] COLORS = {
        "#6200EA", "#00BCD4", "#FF5722", "#4CAF50",
        "#FF9800", "#E91E63", "#2196F3", "#795548"
    };

    /** Доступные emoji-иконки для выбора */
    private final String[] ICONS = {
        "⭐", "💪", "📚", "🏃", "💧", "🧘", "🎯", "😴", "🥗", "🎵", "✏️", "🌿"
    };

    /** ID редактируемой привычки (-1 если создаём новую) */
    private long editHabitId = -1;

    /** Объект редактируемой привычки (null пока не загрузился из БД) */
    private Habit editingHabit = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAddHabitBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(HabitViewModel.class);

        // Проверяем, пришли ли с ID привычки (режим редактирования)
        if (getArguments() != null) {
            editHabitId = getArguments().getLong("habitId", -1);
        }

        setupColorChips();
        setupIconChips();

        // Если редактирование — загружаем данные и заполняем поля
        if (editHabitId != -1) {
            binding.tvTitle.setText("Редактировать привычку");
            binding.btnSave.setText("Сохранить");

            // observe с проверкой editingHabit == null, чтобы не перезатирать
            // данные при повторных обновлениях LiveData
            viewModel.getHabitById(editHabitId).observe(getViewLifecycleOwner(), habit -> {
                if (habit != null && editingHabit == null) {
                    editingHabit = habit;
                    // Заполняем форму данными существующей привычки
                    binding.etName.setText(habit.name);
                    binding.etDescription.setText(habit.description);
                    selectedColor = habit.color;
                    selectedIcon = habit.icon;
                    updateColorPreview();
                    binding.tvSelectedIcon.setText(selectedIcon);
                }
            });
        }

        binding.btnSave.setOnClickListener(v -> saveHabit(view));
        binding.btnCancel.setOnClickListener(v ->
                Navigation.findNavController(view).popBackStack()); // вернуться назад

        // Слушаем ошибки валидации из ViewModel
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Динамически создаёт Chip-кнопки для выбора цвета.
     * Чипы создаются в коде (а не XML), потому что их количество и цвета
     * могут меняться без перекомпиляции layout.
     */
    private void setupColorChips() {
        for (String color : COLORS) {
            Chip chip = new Chip(requireContext());
            chip.setText("");
            chip.setChipMinHeight(80f);
            chip.setChipCornerRadius(40f);
            chip.setChipStrokeWidth(2f);
            chip.setChipBackgroundColorResource(android.R.color.transparent);
            try {
                chip.setChipBackgroundColor(
                    android.content.res.ColorStateList.valueOf(Color.parseColor(color)));
            } catch (Exception ignored) {}

            // При выборе цвета — обновляем selectedColor и превью
            chip.setOnClickListener(v -> {
                selectedColor = color;
                updateColorPreview();
            });
            binding.colorChipGroup.addView(chip);
        }
        updateColorPreview();
    }

    /**
     * Динамически создаёт Chip-кнопки для выбора иконки.
     * При нажатии обновляет selectedIcon и большой превью-иконку.
     */
    private void setupIconChips() {
        for (String icon : ICONS) {
            Chip chip = new Chip(requireContext());
            chip.setText(icon);
            chip.setTextSize(18f);
            chip.setOnClickListener(v -> {
                selectedIcon = icon;
                binding.tvSelectedIcon.setText(icon); // обновляем большой превью
            });
            binding.iconChipGroup.addView(chip);
        }
        binding.tvSelectedIcon.setText(selectedIcon);
    }

    /** Обновляет цветной прямоугольник-превью выбранного цвета */
    private void updateColorPreview() {
        try {
            binding.colorPreview.setBackgroundColor(Color.parseColor(selectedColor));
        } catch (Exception ignored) {}
    }

    /**
     * Сохраняет привычку: создаёт новую или обновляет существующую.
     * Валидирует название перед сохранением.
     */
    private void saveHabit(View view) {
        String name = binding.etName.getText().toString().trim();
        String description = binding.etDescription.getText().toString().trim();

        // Валидация — название обязательно
        if (name.isEmpty()) {
            binding.etName.setError("Введите название");
            return;
        }

        if (editingHabit != null) {
            // Режим редактирования — обновляем поля существующего объекта
            editingHabit.name = name;
            editingHabit.description = description;
            editingHabit.color = selectedColor;
            editingHabit.icon = selectedIcon;
            viewModel.updateHabit(editingHabit);
        } else {
            // Режим создания — ViewModel создаст новый объект Habit
            viewModel.addHabit(name, description, selectedColor, selectedIcon);
        }

        // Возвращаемся на предыдущий экран
        Navigation.findNavController(view).popBackStack();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null; // предотвращаем утечку памяти
    }
}
