package com.aurora.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aurora.launcher.data.AppInfo
import com.aurora.launcher.ui.drawer.AllAppsScreen
import com.aurora.launcher.ui.home.HomeScreen
import com.aurora.launcher.ui.theme.AuroraTheme
import com.aurora.launcher.viewmodel.LauncherViewModel

/**
 * Launcher entry point, declared as the device HOME in AndroidManifest.xml.
 */
class MainActivity : ComponentActivity() {

    private val vm: LauncherViewModel by viewModels()

    // Rebuild the app list when packages are installed/removed/updated.
    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            vm.refresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        // Protected system broadcasts -> NOT_EXPORTED is correct and policy-friendly.
        ContextCompat.registerReceiver(
            this,
            packageReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        setContent {
            AuroraTheme {
                LauncherRoot(vm)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(packageReceiver)
        } catch (_: Exception) {
            // Receiver may not have been registered; ignore.
        }
    }
}

@Composable
fun LauncherRoot(vm: LauncherViewModel = viewModel()) {
    val context = LocalContext.current
    var showDrawer by remember { mutableStateOf(false) }
    var menuApp by remember { mutableStateOf<AppInfo?>(null) }
    val apps by vm.apps.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        HomeScreen(
            vm = vm,
            onOpenDrawer = { showDrawer = true },
            onAppMenu = { menuApp = it }
        )

        AnimatedVisibility(
            visible = showDrawer,
            enter = slideInVertically(initialOffsetY = { it / 4 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 4 }) + fadeOut()
        ) {
            AllAppsScreen(
                apps = apps,
                onLaunch = { app ->
                    vm.launch(app)
                    showDrawer = false
                },
                onClose = { showDrawer = false },
                onAppMenu = { app -> menuApp = app }
            )
        }
    }

    // Inside a launcher: Back closes the drawer if open, otherwise stays home.
    BackHandler(enabled = showDrawer) {
        showDrawer = false
    }

    menuApp?.let { app ->
        AppMenuDialog(
            app = app,
            onDismiss = { menuApp = null },
            onAppInfo = {
                openAppInfo(context, app)
                menuApp = null
            },
            onUninstall = {
                uninstallApp(context, app)
                menuApp = null
            }
        )
    }
}

@Composable
private fun AppMenuDialog(
    app: AppInfo,
    onDismiss: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(app.label) },
        text = { Text("What would you like to do?") },
        confirmButton = {
            TextButton(onClick = onUninstall) { Text("Uninstall") }
        },
        dismissButton = {
            TextButton(onClick = onAppInfo) { Text("App info") }
        }
    )
}

private fun openAppInfo(context: Context, app: AppInfo) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.parse("package:${app.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}

private fun uninstallApp(context: Context, app: AppInfo) {
    val intent = Intent(Intent.ACTION_DELETE).apply {
        data = Uri.parse("package:${app.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
    }
}
