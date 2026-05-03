package com.example.habittracker.ui.habits;

import android.graphics.Color;
import android.view.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.example.habittracker.data.entity.HabitWithStats;
import com.example.habittracker.databinding.ItemHabitBinding;

/**
 * Адаптер для RecyclerView на главном экране.
 *
 * Наследуем ListAdapter (а не RecyclerView.Adapter), потому что ListAdapter:
 * - автоматически вычисляет diff между старым и новым списком (DiffUtil)
 * - обновляет только изменившиеся элементы, а не весь список
 * - анимирует добавление/удаление элементов
 */
public class HabitAdapter extends ListAdapter<HabitWithStats, HabitAdapter.HabitViewHolder> {

    /** Интерфейс для нажатия на кнопку-галочку */
    public interface OnCheckListener { void onCheck(HabitWithStats habit); }

    /** Интерфейс для нажатия на карточку привычки */
    public interface OnClickListener { void onClick(HabitWithStats habit); }

    private final OnCheckListener checkListener;
    private final OnClickListener clickListener;

    public HabitAdapter(OnCheckListener checkListener, OnClickListener clickListener) {
        super(DIFF_CALLBACK);
        this.checkListener = checkListener;
        this.clickListener = clickListener;
    }

    /**
     * DiffUtil.ItemCallback — определяет, как сравнивать элементы списка.
     * Используется ListAdapter для эффективного обновления RecyclerView.
     *
     * areItemsTheSame: один и тот же объект? (сравниваем по ID)
     * areContentsTheSame: изменилось ли отображаемое содержимое?
     */
    private static final DiffUtil.ItemCallback<HabitWithStats> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<HabitWithStats>() {
                @Override
                public boolean areItemsTheSame(@NonNull HabitWithStats a, @NonNull HabitWithStats b) {
                    return a.id == b.id; // один и тот же элемент = одинаковый ID
                }

                @Override
                public boolean areContentsTheSame(@NonNull HabitWithStats a, @NonNull HabitWithStats b) {
                    // Перерисовываем только если изменились видимые данные
                    return a.completedToday == b.completedToday
                            && a.completionsThisWeek == b.completionsThisWeek
                            && a.name.equals(b.name);
                }
            };

    /** Создаётся новый ViewHolder — инфлейтим layout одной карточки */
    @NonNull
    @Override
    public HabitViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHabitBinding binding = ItemHabitBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new HabitViewHolder(binding);
    }

    /** Привязываем данные к ViewHolder для позиции position */
    @Override
    public void onBindViewHolder(@NonNull HabitViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    /**
     * ViewHolder — хранит ссылки на View одной карточки.
     * Паттерн ViewHolder предотвращает повторный вызов findViewById при скролле.
     */
    class HabitViewHolder extends RecyclerView.ViewHolder {
        private final ItemHabitBinding b;

        HabitViewHolder(ItemHabitBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }

        /** Заполняет карточку данными одной привычки */
        void bind(HabitWithStats habit) {
            b.tvHabitName.setText(habit.name);
            b.tvHabitIcon.setText(habit.icon != null ? habit.icon : "✅");
            b.tvDescription.setText(habit.description != null ? habit.description : "");
            b.tvWeekCount.setText(habit.completionsThisWeek + "/7 на этой неделе");

            // Цветная полоска слева — пробуем распарсить HEX цвет
            try {
                b.colorBar.setBackgroundColor(Color.parseColor(habit.color));
            } catch (Exception e) {
                b.colorBar.setBackgroundColor(Color.parseColor("#6200EA")); // дефолтный цвет
            }

            // Визуально показываем, выполнена ли привычка сегодня
            if (habit.completedToday) {
                b.btnCheck.setIconResource(android.R.drawable.checkbox_on_background);
                b.btnCheck.setAlpha(1f);
                b.cardHabit.setAlpha(0.85f); // немного приглушаем выполненные
            } else {
                b.btnCheck.setIconResource(android.R.drawable.checkbox_off_background);
                b.btnCheck.setAlpha(0.6f);
                b.cardHabit.setAlpha(1f);
            }

            // Строим текстовую полоску недели: ●●●○○○○
            renderWeekDots(habit.completionsThisWeek);

            b.btnCheck.setOnClickListener(v -> checkListener.onCheck(habit));
            b.cardHabit.setOnClickListener(v -> clickListener.onClick(habit));
        }

        /**
         * Рисует 7 точек-индикаторов выполнений за неделю.
         * ● — день выполнен, ○ — не выполнен.
         * @param count количество выполнений за последние 7 дней
         */
        private void renderWeekDots(int count) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 7; i++) {
                sb.append(i < count ? "●" : "○");
                if (i < 6) sb.append(" ");
            }
            b.tvWeekDots.setText(sb.toString());
        }
    }
}
