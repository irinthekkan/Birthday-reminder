package com.irinthekkan.birthdayreminder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.irinthekkan.birthdayreminder.ui.MainApp
import com.irinthekkan.birthdayreminder.ui.theme.BirthdayReminderTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val openBackup = intent?.getBooleanExtra(EXTRA_OPEN_BACKUP, false) ?: false

        setContent {
            BirthdayReminderTheme {
                MainApp(openBackupInitially = openBackup)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_BACKUP = "extra_open_backup"
    }
}
