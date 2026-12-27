package com.mankeu

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import com.mankeu.backup.EncryptedBackupManager
import com.mankeu.data.AppDatabase
import com.mankeu.data.FinanceRepository
import com.mankeu.presentation.AppViewModel
import com.mankeu.presentation.MankeuApp
import com.mankeu.presentation.guide.PracticeCoach
import com.mankeu.presentation.guide.PracticeProgress
import com.mankeu.presentation.withAppLanguage
import kotlinx.coroutines.launch
import java.io.File

/**
 * "Warung latihan" (DEC-061): the same app on a database that only exists in memory, with [PracticeCoach] on top.
 * Nothing done here can reach the owner's records, their backups or their other phones, and closing it leaves nothing.
 */
class PracticeActivity : ComponentActivity() {
    private val progress: PracticeProgress by viewModels()
    private val viewModel: AppViewModel by viewModels {
        viewModelFactory {
            initializer {
                val app = application as MankeuApplication
                val database = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).build()
                val repository = FinanceRepository(database)
                AppViewModel(
                    repository, app.workbookImporter, EncryptedBackupManager(database, File(app.cacheDir, "latihan.aabk")),
                    app.identity, app.cloudBackupClient,
                ).apply {
                    addCloseable { database.close() }
                    viewModelScope.launch { repository.createBusinessWithUnit(getString(R.string.practice_business), getString(R.string.default_unit_name)) }
                }
            }
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withAppLanguage())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // The records here are gone once this closes, so the last Back does not close it by accident; the × does.
            BackHandler { Toast.makeText(this, R.string.practice_back, Toast.LENGTH_SHORT).show() }
            MankeuApp(viewModel, practice = { PracticeCoach(it, progress, ::finish) })
        }
    }
}
