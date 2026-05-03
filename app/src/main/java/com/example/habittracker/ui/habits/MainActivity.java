package com.example.habittracker.ui.habits;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;
import com.example.habittracker.R;
import com.example.habittracker.databinding.ActivityMainBinding;

/**
 * Единственная Activity в приложении — реализует паттерн Single Activity.
 *
 * Вся навигация между экранами происходит через смену Fragment'ов,
 * а не через запуск новых Activity. Это современный подход в Android:
 * - меньше накладных расходов
 * - проще передавать данные между экранами
 * - Navigation Component управляет back stack автоматически
 *
 * Activity здесь выполняет минимум работы:
 * - держит NavHostFragment (контейнер для фрагментов)
 * - связывает BottomNavigationView с NavController
 */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // ViewBinding — безопасная замена setContentView + findViewById
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Получаем NavController из NavHostFragment
        // NavHostFragment — это контейнер, который показывает текущий фрагмент
        NavHostFragment navHostFragment = (NavHostFragment)
                getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
        NavController navController = navHostFragment.getNavController();

        // Связываем BottomNav с навигацией: при нажатии на таб открывается нужный фрагмент.
        // ID пунктов меню должны совпадать с ID фрагментов в nav_graph.xml
        NavigationUI.setupWithNavController(binding.bottomNav, navController);
    }
}
