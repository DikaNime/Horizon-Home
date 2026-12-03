package com.example.ui

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppCatalogRepository
import com.example.data.LauncherPreferencesStore
import com.example.data.MENU_ID_HOME
import com.example.model.AppCategory
import com.example.model.BackdropStyle
import com.example.model.ConsoleMenu
import com.example.model.InstalledApp
import com.example.model.LauncherOverlay
import com.example.model.LauncherUiState
import com.example.model.LibraryFilter
import com.example.model.OrientationMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsStore = LauncherPreferencesStore(application.applicationContext)
    private val repository = AppCatalogRepository(application.applicationContext)

    private val _activeMenuId = MutableStateFlow(MENU_ID_HOME)
    private val _focusedPackage = MutableStateFlow<String?>(null)

    private val _activeOverlay = MutableStateFlow<LauncherOverlay>(LauncherOverlay.None)
    val activeOverlay: StateFlow<LauncherOverlay> = _activeOverlay.asStateFlow()

    private val _librarySearchQuery = MutableStateFlow("")
    val librarySearchQuery: StateFlow<String> = _librarySearchQuery.asStateFlow()

    private val _libraryFilter = MutableStateFlow(LibraryFilter.ALL)
    val libraryFilter: StateFlow<LibraryFilter> = _libraryFilter.asStateFlow()

    private data class SelectionSnapshot(
        val activeMenuId: String,
        val focusedPkg: String?
    )

    private val selectionFlow = combine(_activeMenuId, _focusedPackage) { menuId, focused ->
        SelectionSnapshot(menuId, focused)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        repository.observeRawApps(),
        repository.observeFocusedAccent(),
        repository.observeSystemTelemetry(),
        prefsStore.stateFlow,
        selectionFlow
    ) { rawApps, focusedAccentPair, telemetry, persisted, selection ->
        val homeMenu = ConsoleMenu(id = MENU_ID_HOME, title = "Home", isDefaultHome = true)
        val allMenus = listOf(homeMenu) + persisted.customMenus
        val activeMenu = allMenus.firstOrNull { it.id == selection.activeMenuId } ?: homeMenu
        val activeMenuPackages = persisted.menuPackages[activeMenu.id] ?: emptySet()

        val allApps = rawApps.map { raw ->
            val category = when {
                raw.packageName in persisted.customGamePackages -> AppCategory.GAME
                raw.packageName in persisted.customMediaPackages -> AppCategory.MEDIA
                else -> raw.defaultCategory
            }
            val accent = if (focusedAccentPair != null && focusedAccentPair.first == raw.packageName) {
                focusedAccentPair.second
            } else {
                repository.getCachedAccent(raw.packageName)
            }
            InstalledApp(
                packageName = raw.packageName,
                activityName = raw.activityName,
                label = raw.label,
                category = category,
                accentColorArgb = accent,
                isInActiveMenu = raw.packageName in activeMenuPackages,
                isPinned = raw.packageName in persisted.pinnedPackages,
                isHidden = raw.packageName in persisted.hiddenPackages,
                lastLaunchedAt = persisted.recentLaunchTimestamps[raw.packageName] ?: 0L,
                isSystemApp = raw.isSystemApp
            )
        }

        // Each menu starts empty and displays ONLY apps manually added to that menu
        val shelfApps = allApps
            .filter { it.isInActiveMenu && !it.isHidden }
            .sortedWith(
                compareByDescending<InstalledApp> { it.isPinned }
                    .thenByDescending { it.lastLaunchedAt }
                    .thenBy { it.label.lowercase() }
            )

        val focusedApp = shelfApps.firstOrNull { it.packageName == selection.focusedPkg }
            ?: shelfApps.firstOrNull()

        if (focusedApp != null && focusedAccentPair?.first != focusedApp.packageName) {
            viewModelScope.launch {
                repository.ensureFocusedAccent(focusedApp.packageName)
            }
        }

        LauncherUiState.Ready(
            menus = allMenus,
            activeMenu = activeMenu,
            allApps = allApps,
            shelfApps = shelfApps,
            focusedApp = focusedApp,
            telemetry = telemetry,
            settings = persisted.settings
        ) as LauncherUiState
    }.flowOn(Dispatchers.Default)
        .catch { throwable ->
            emit(LauncherUiState.Error(throwable.localizedMessage ?: "Gagal memuat aplikasi"))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LauncherUiState.Loading
        )

    fun getCachedIcon(packageName: String): ImageBitmap? = repository.getCachedIcon(packageName)

    suspend fun loadIcon(packageName: String): ImageBitmap? = repository.getAppIcon(packageName)

    fun selectMenu(menuId: String) {
        _activeMenuId.value = menuId
        _focusedPackage.value = null
    }

    fun addCustomMenu(title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val newId = prefsStore.addCustomMenu(clean)
            _activeMenuId.value = newId
            _focusedPackage.value = null
        }
    }

    fun renameCustomMenu(menuId: String, newTitle: String) {
        viewModelScope.launch {
            prefsStore.renameCustomMenu(menuId, newTitle)
        }
    }

    fun deleteCustomMenu(menuId: String) {
        if (menuId == MENU_ID_HOME) return
        viewModelScope.launch {
            prefsStore.deleteCustomMenu(menuId)
            if (_activeMenuId.value == menuId) {
                _activeMenuId.value = MENU_ID_HOME
                _focusedPackage.value = null
            }
        }
    }

    fun focusApp(packageName: String) {
        _focusedPackage.value = packageName
    }

    fun focusFirstApp() {
        val ready = uiState.value as? LauncherUiState.Ready ?: return
        _focusedPackage.value = ready.shelfApps.firstOrNull()?.packageName
    }

    fun focusLastApp() {
        val ready = uiState.value as? LauncherUiState.Ready ?: return
        _focusedPackage.value = ready.shelfApps.lastOrNull()?.packageName
    }

    fun focusNextApp(): Boolean {
        val ready = uiState.value as? LauncherUiState.Ready ?: return false
        val apps = ready.shelfApps
        if (apps.isEmpty()) return false
        val currentIdx = apps.indexOfFirst { it.packageName == ready.focusedApp?.packageName }
        return if (currentIdx in 0 until apps.lastIndex) {
            _focusedPackage.value = apps[currentIdx + 1].packageName
            true
        } else if (currentIdx < 0) {
            _focusedPackage.value = apps.first().packageName
            true
        } else {
            false
        }
    }

    fun focusPreviousApp(): Boolean {
        val ready = uiState.value as? LauncherUiState.Ready ?: return false
        val apps = ready.shelfApps
        if (apps.isEmpty()) return false
        val currentIdx = apps.indexOfFirst { it.packageName == ready.focusedApp?.packageName }
        return if (currentIdx > 0) {
            _focusedPackage.value = apps[currentIdx - 1].packageName
            true
        } else {
            false
        }
    }

    fun selectNextMenu() {
        val ready = uiState.value as? LauncherUiState.Ready ?: return
        if (ready.menus.size <= 1) return
        val idx = ready.menus.indexOfFirst { it.id == ready.activeMenu.id }
        val nextIdx = if (idx < 0) 0 else (idx + 1) % ready.menus.size
        selectMenu(ready.menus[nextIdx].id)
    }

    fun selectPreviousMenu() {
        val ready = uiState.value as? LauncherUiState.Ready ?: return
        if (ready.menus.size <= 1) return
        val idx = ready.menus.indexOfFirst { it.id == ready.activeMenu.id }
        val prevIdx = if (idx <= 0) ready.menus.lastIndex else idx - 1
        selectMenu(ready.menus[prevIdx].id)
    }

    fun resetFocusToHome() {
        _activeOverlay.value = LauncherOverlay.None
        _focusedPackage.value = null
    }

    fun launchApp(app: InstalledApp) {
        _focusedPackage.value = app.packageName
        if (repository.launchApp(app)) {
            viewModelScope.launch {
                prefsStore.recordLaunch(app.packageName)
            }
            _activeOverlay.value = LauncherOverlay.None
        }
    }

    fun openOverlay(overlay: LauncherOverlay) {
        _activeOverlay.value = overlay
    }

    fun closeOverlay() {
        _activeOverlay.value = LauncherOverlay.None
        _librarySearchQuery.value = ""
    }

    fun updateLibrarySearchQuery(query: String) {
        _librarySearchQuery.value = query
    }

    fun selectLibraryFilter(filter: LibraryFilter) {
        _libraryFilter.value = filter
    }

    fun toggleAppInActiveMenu(app: InstalledApp) {
        val targetMenuId = _activeMenuId.value
        viewModelScope.launch {
            val nextInMenu = !app.isInActiveMenu
            if (nextInMenu) {
                prefsStore.setHidden(app.packageName, false)
                prefsStore.setAppInMenu(targetMenuId, app.packageName, true)
                _focusedPackage.value = app.packageName
            } else {
                prefsStore.setAppInMenu(targetMenuId, app.packageName, false)
                if (_focusedPackage.value == app.packageName) {
                    _focusedPackage.value = null
                }
            }
        }
    }

    fun togglePin(app: InstalledApp) {
        val targetMenuId = _activeMenuId.value
        viewModelScope.launch {
            if (!app.isInActiveMenu) {
                prefsStore.setAppInMenu(targetMenuId, app.packageName, true)
            }
            prefsStore.togglePinned(app.packageName)
        }
    }

    fun setAppCategory(app: InstalledApp, category: AppCategory) {
        viewModelScope.launch {
            prefsStore.setCategoryOverride(app.packageName, category)
        }
    }

    fun setAppHidden(app: InstalledApp, hidden: Boolean) {
        viewModelScope.launch {
            prefsStore.setHidden(app.packageName, hidden)
            if (hidden && _focusedPackage.value == app.packageName) {
                _focusedPackage.value = null
            }
        }
    }

    fun clearAllHidden() {
        viewModelScope.launch {
            prefsStore.clearAllHidden()
        }
    }

    fun updateBackdropStyle(style: BackdropStyle) {
        viewModelScope.launch {
            prefsStore.updateBackdropStyle(style)
        }
    }

    fun updateCustomWallpaper(uri: String?) {
        viewModelScope.launch {
            prefsStore.updateCustomWallpaper(uri)
        }
    }

    fun setDynamicAccentGlow(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setDynamicAccentGlow(enabled)
        }
    }

    fun setShowAppNamesOnShelf(show: Boolean) {
        viewModelScope.launch {
            prefsStore.setShowAppNamesOnShelf(show)
        }
    }

    fun updateOrientationMode(mode: OrientationMode) {
        viewModelScope.launch {
            prefsStore.updateOrientationMode(mode)
        }
    }

    fun openAppInfo(packageName: String) {
        repository.openAppInfo(packageName)
    }

    fun openDefaultLauncherChooser() {
        repository.openHomeLauncherChooser()
    }

    fun openSystemSetting(action: String) {
        repository.openSystemSetting(action)
    }

    override fun onCleared() {
        super.onCleared()
        repository.release()
    }
}
