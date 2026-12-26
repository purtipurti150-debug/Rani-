package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.automation.AppLauncherHelper
import com.example.data.model.InstalledApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppLauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appLauncherHelper = AppLauncherHelper(application)

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledApp>> = _installedApps.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _favoritePackages = MutableStateFlow<Set<String>>(
        setOf("com.google.android.youtube", "com.whatsapp", "com.android.chrome", "com.android.settings")
    )

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val filteredApps: StateFlow<List<InstalledApp>> = combine(
        _installedApps,
        _searchQuery,
        _favoritePackages
    ) { apps, query, favorites ->
        val updatedApps = apps.map { app ->
            app.copy(isFavorite = favorites.contains(app.packageName))
        }

        if (query.isBlank()) {
            // Put favorites at the top
            updatedApps.sortedWith(compareByDescending<InstalledApp> { it.isFavorite }.thenBy { it.appName.lowercase() })
        } else {
            val q = query.trim().lowercase()
            updatedApps.filter {
                it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadApps()
    }

    fun loadApps() {
        viewModelScope.launch {
            _isLoading.value = true
            _installedApps.value = appLauncherHelper.getInstalledLaunchableApps()
            _isLoading.value = false
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavorite(packageName: String) {
        val current = _favoritePackages.value.toMutableSet()
        if (current.contains(packageName)) {
            current.remove(packageName)
        } else {
            current.add(packageName)
        }
        _favoritePackages.value = current
    }

    fun launchApp(packageName: String): Boolean {
        return appLauncherHelper.launchAppByPackage(packageName)
    }
}
