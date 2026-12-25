package com.joe.week14

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.joe.week14.ui.Week14App
import com.joe.week14.ui.Week14Theme

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()

    private val askForNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { viewModel.refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Week14Theme(viewModel.data.look) {
                Week14App(
                    viewModel = viewModel,
                    onAskForNotifications = { askForNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    onOpenNotificationSettings = ::openNotificationSettings,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun openNotificationSettings() {
        startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        )
    }
}
