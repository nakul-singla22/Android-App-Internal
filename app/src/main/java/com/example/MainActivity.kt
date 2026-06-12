package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.data.AppDatabase
import com.example.data.CashTransactionRepository
import com.example.ui.CashTrackerViewModel
import com.example.ui.CashTrackerViewModelFactory
import com.example.ui.MainDashboardApp
import com.example.ui.theme.MyApplicationTheme
import androidx.compose.material3.Text

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val database = AppDatabase.getDatabase(applicationContext)
    val repository = CashTransactionRepository(database.cashTransactionDao)
    val viewModel: CashTrackerViewModel by viewModels {
      CashTrackerViewModelFactory(repository)
    }

    setContent {
      MyApplicationTheme {
        MainDashboardApp(viewModel = viewModel)
      }
    }
  }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
  Text(text = "Hello $name!", modifier = modifier)
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
  MyApplicationTheme { Greeting("Android") }
}
