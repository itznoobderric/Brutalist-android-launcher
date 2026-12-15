package com.brutallauncher.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.brutallauncher.data.AppInfo
import com.brutallauncher.data.AppRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application.applicationContext)

    private val _allApps = MutableStateFlow<List<AppInfo>>(emptyList())
    private val _hiddenPackages = MutableStateFlow(repository.getHiddenPackages())
    private val _searchQuery = MutableStateFlow("")
    private val _isDrawerOpen = MutableStateFlow(false)
    private val _drawerOpenSession = MutableStateFlow(0)
    private val _homeEntranceTrigger = MutableStateFlow(1)
    private val _showHiddenOnly = MutableStateFlow(false)

    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    val isDrawerOpen: StateFlow<Boolean> = _isDrawerOpen.asStateFlow()
    val drawerOpenSession: StateFlow<Int> = _drawerOpenSession.asStateFlow()
    val homeEntranceTrigger: StateFlow<Int> = _homeEntranceTrigger.asStateFlow()
    val hiddenPackages: StateFlow<Set<String>> = _hiddenPackages.asStateFlow()
    val showHiddenOnly: StateFlow<Boolean> = _showHiddenOnly.asStateFlow()

    val filteredApps: StateFlow<List<AppInfo>> = combine(
        _allApps,
        _hiddenPackages,
        _searchQuery,
        _showHiddenOnly
    ) { apps, hidden, query, hiddenOnly ->
        val trimmed = query.trim()
        apps.filter { app ->
            val isHidden = app.packageName in hidden
            val visibilityMatch = if (hiddenOnly) isHidden else !isHidden
            val queryMatch = trimmed.isEmpty() || app.label.contains(trimmed, ignoreCase = true)
            visibilityMatch && queryMatch
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    init {
        refreshApps()
    }

    fun refreshApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = repository.loadInstalledApps()
            _allApps.value = loaded
        }
    }

    fun openDrawer() {
        if (!_isDrawerOpen.value) {
            _drawerOpenSession.value += 1
            _isDrawerOpen.value = true
        }
    }

    fun closeDrawer() {
        if (_isDrawerOpen.value) {
            _isDrawerOpen.value = false
            _searchQuery.value = ""
            _showHiddenOnly.value = false
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun hideApp(packageName: String) {
        _hiddenPackages.value = repository.hidePackage(packageName)
    }

    fun unhideApp(packageName: String) {
        val updated = repository.unhidePackage(packageName)
        _hiddenPackages.value = updated
        if (updated.isEmpty()) {
            _showHiddenOnly.value = false
        }
    }

    fun toggleShowHiddenOnly() {
        _showHiddenOnly.value = !_showHiddenOnly.value
    }

    fun onHomeResumed() {
        if (!_isDrawerOpen.value) {
            _homeEntranceTrigger.value += 1
        }
    }
}
