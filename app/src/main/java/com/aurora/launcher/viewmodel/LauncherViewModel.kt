package com.aurora.launcher.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.launcher.data.AppInfo
import com.aurora.launcher.data.AppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LauncherViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = AppRepository(app)

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    init {
        refresh()
    }

    /** Call this when packages are added/removed to rebuild the list. */
    fun refresh() {
        viewModelScope.launch {
            _apps.value = repository.loadApps()
        }
    }

    fun launch(app: AppInfo) {
        val ctx: Application = getApplication()
        try {
            ctx.startActivity(repository.launchIntent(app))
        } catch (_: Exception) {
            // App may have been uninstalled since the list was built; ignore silently.
        }
    }
}
