package com.example.habittracker.ui.habits;

import android.os.Bundle;
import android.view.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.habittracker.R;
import com.example.habittracker.databinding.FragmentHabitsBinding;
import com.example.habittracker.viewmodel.HabitViewModel;
import com.example.habittracker.util.DateUtils;

/**
 * Главный экран приложения — список привычек с возможностью отметить выполнение.
 *
 * Использует ViewBinding для доступа к элементам layout без findViewById().
 * Подписывается на LiveData из ViewModel — UI обновляется автоматически при изменении БД.
 */
public class HabitsFragment extends Fragment {

    /** ViewBinding — типобезопасный доступ к View из fragment_habits.xml */
    private FragmentHabitsBinding binding;

    /** ViewModel — общая для всех фрагментов в рамках одной Activity */
    private HabitViewModel viewModel;

    /** Адаптер для RecyclerView */
    private HabitAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // Инфлейтим layout через ViewBinding (вместо обычного inflate + findViewById)
        binding = FragmentHabitsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // requireActivity() — получаем ViewModel, общую с другими фрагментами
        // Это позволяет, например, StatisticsFragment видеть те же данные
        viewModel = new ViewModelProvider(requireActivity()).get(HabitViewModel.class);

        // Создаём адаптер с двумя обработчиками:
        adapter = new HabitAdapter(
                habit -> {
                    // Нажатие на галочку — переключаем выполнение на сегодня
                    viewModel.toggleTodayCompletion(habit.id);
                },
                habit -> {
                    // Нажатие на карточку — переходим на экран деталей
                    Bundle args = new Bundle();
                    args.putLong("habitId", habit.id); // передаём ID через аргументы навигации
                    Navigation.findNavController(view).navigate(R.id.action_habits_to_detail, args);
                }
        );

        // Настраиваем RecyclerView
        binding.recyclerHabits.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerHabits.setAdapter(adapter);

        // Подписываемся на LiveData — при любом изменении БД список обновится автоматически
        viewModel.getHabitsWithStats().observe(getViewLifecycleOwner(), habits -> {
            adapter.submitList(habits); // DiffUtil сам вычислит изменения

            // Показываем заглушку, если привычек нет
            if (habits == null || habits.isEmpty()) {
                binding.emptyState.setVisibility(View.VISIBLE);
                binding.recyclerHabits.setVisibility(View.GONE);
            } else {
                binding.emptyState.setVisibility(View.GONE);
                binding.recyclerHabits.setVisibility(View.VISIBLE);
            }
        });

        // FAB (кнопка +) — переход на экран добавления привычки
        binding.fabAdd.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_habits_to_addHabit)
        );

        // Показываем сегодняшнюю дату в заголовке
        binding.tvDate.setText(DateUtils.formatDisplay(DateUtils.today()));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Обязательно обнуляем binding, чтобы избежать утечек памяти
        // (Fragment живёт дольше своего View)
        binding = null;
    }
}
