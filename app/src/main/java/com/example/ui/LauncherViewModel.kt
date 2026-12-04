package com.example.ui

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ConsoleSoundEngine
import com.example.data.AppCatalogRepository
import com.example.data.LauncherPreferencesStore
import com.example.data.MENU_ID_HOME
import com.example.model.AppCategory
import com.example.model.BackdropStyle
import com.example.model.ConsoleMenu
import com.example.model.InstalledApp
import com.example.model.LauncherOverlay
import com.example.model.LauncherSettings
import com.example.model.LauncherUiState
import com.example.model.LibraryFilter
import com.example.model.OrientationMode
import com.example.model.SystemTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsStore = LauncherPreferencesStore(application.applicationContext)
    private val repository = AppCatalogRepository(application.applicationContext)
    private val soundEngine = ConsoleSoundEngine(application.applicationContext)

    private val _activeMenuId = MutableStateFlow(MENU_ID_HOME)
    private val _focusedPackage = MutableStateFlow<String?>(null)

    private val _activeOverlay = MutableStateFlow<LauncherOverlay>(LauncherOverlay.None)
    val activeOverlay: StateFlow<LauncherOverlay> = _activeOverlay.asStateFlow()

    private val _librarySearchQuery = MutableStateFlow("")
    val librarySearchQuery: StateFlow<String> = _librarySearchQuery.asStateFlow()

    private val _libraryFilter = MutableStateFlow(LibraryFilter.ALL)
    val libraryFilter: StateFlow<LibraryFilter> = _libraryFilter.asStateFlow()

    private val _launchingApp = MutableStateFlow<InstalledApp?>(null)
    val launchingApp: StateFlow<InstalledApp?> = _launchingApp.asStateFlow()
    private var launchStartedAtMs: Long = 0L

    private val _systemRecentPackages = MutableStateFlow<List<String>>(emptyList())
    private val _hasUsageAccess = MutableStateFlow(repository.hasUsageAccessPermission())

    private data class BaseCatalogSnapshot(
        val hasCompletedSetup: Boolean,
        val menus: List<ConsoleMenu>,
        val activeMenu: ConsoleMenu,
        val allApps: List<InstalledApp>,
        val shelfApps: List<InstalledApp>,
        val telemetry: SystemTelemetry,
        val settings: LauncherSettings
    )

    // Heavy list mapping & sorting ONLY runs when apps, prefs, telemetry, or active menu changes — NOT on D-pad focus moves!
    private val baseCatalogFlow = combine(
        repository.observeRawApps(),
        repository.observeSystemTelemetry(),
        prefsStore.stateFlow,
        _activeMenuId
    ) { rawApps, telemetry, persisted, activeMenuId ->
        val homeMenu = ConsoleMenu(id = MENU_ID_HOME, title = "Home", isDefaultHome = true)
        val allMenus = listOf(homeMenu) + persisted.customMenus
        val activeMenu = allMenus.firstOrNull { it.id == activeMenuId } ?: homeMenu
        val activeMenuPackages = persisted.menuPackages[activeMenu.id] ?: emptySet()

        val allApps = rawApps.map { raw ->
            val category = when {
                raw.packageName in persisted.customGamePackages -> AppCategory.GAME
                raw.packageName in persisted.customMediaPackages -> AppCategory.MEDIA
                else -> raw.defaultCategory
            }
            InstalledApp(
                packageName = raw.packageName,
                activityName = raw.activityName,
                label = raw.label,
                category = category,
                accentColorArgb = repository.getCachedAccent(raw.packageName),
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

        BaseCatalogSnapshot(
            hasCompletedSetup = persisted.hasCompletedSetup,
            menus = allMenus,
            activeMenu = activeMenu,
            allApps = allApps,
            shelfApps = shelfApps,
            telemetry = telemetry,
            settings = persisted.settings
        )
    }.flowOn(Dispatchers.Default)

    // Fast O(1) focus & accent merge without re-sorting 200+ apps on every D-pad tick
    val uiState: StateFlow<LauncherUiState> = combine(
        baseCatalogFlow,
        _focusedPackage,
        repository.observeFocusedAccent(),
        _systemRecentPackages,
        _hasUsageAccess
    ) { base, focusedPkg, focusedAccentPair, sysRecentPkgs, hasUsageAccess ->
        val rawFocused = base.shelfApps.firstOrNull { it.packageName == focusedPkg }
            ?: base.shelfApps.firstOrNull()

        val resolvedFocused = if (
            rawFocused != null &&
            focusedAccentPair != null &&
            focusedAccentPair.first == rawFocused.packageName
        ) {
            rawFocused.copy(accentColorArgb = focusedAccentPair.second)
        } else {
            rawFocused
        }

        val visibleByPackage = base.allApps
            .filter { !it.isHidden }
            .associateBy { it.packageName }

        val mergedRecents = LinkedHashMap<String, InstalledApp>(6)
        for (pkg in sysRecentPkgs) {
            val match = visibleByPackage[pkg] ?: continue
            mergedRecents[pkg] = match
            if (mergedRecents.size >= 6) break
        }
        if (mergedRecents.size < 6) {
            base.allApps
                .asSequence()
                .filter { !it.isHidden && it.lastLaunchedAt > 0L && it.packageName !in mergedRecents }
                .sortedByDescending { it.lastLaunchedAt }
                .take(6 - mergedRecents.size)
                .forEach { app -> mergedRecents[app.packageName] = app }
        }

        LauncherUiState.Ready(
            hasCompletedSetup = base.hasCompletedSetup,
            menus = base.menus,
            activeMenu = base.activeMenu,
            allApps = base.allApps,
            shelfApps = base.shelfApps,
            recentApps = mergedRecents.values.toList(),
            hasUsageAccess = hasUsageAccess,
            focusedApp = resolvedFocused,
            telemetry = base.telemetry,
            settings = base.settings
        ) as LauncherUiState
    }.catch { throwable ->
        emit(LauncherUiState.Error(throwable.localizedMessage ?: "Gagal memuat aplikasi"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState.Loading
    )

    init {
        viewModelScope.launch {
            uiState
                .map { (it as? LauncherUiState.Ready)?.focusedApp?.packageName }
                .distinctUntilChanged()
                .collect { pkg ->
                    if (pkg != null) {
                        repository.ensureFocusedAccent(pkg)
                    }
                }
        }

        viewModelScope.launch {
            uiState
                .map { (it as? LauncherUiState.Ready)?.settings?.ps5SoundEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled != null) {
                        soundEngine.enabled = enabled
                    }
                }
        }

        viewModelScope.launch {
            uiState
                .map { (it as? LauncherUiState.Ready)?.settings?.soundVolume }
                .distinctUntilChanged()
                .collect { volume ->
                    if (volume != null) {
                        soundEngine.volume = volume
                    }
                }
        }

        refreshSystemRecentApps()
    }

    fun playNavSound() = soundEngine.playNavTick()

    fun playConfirmSound() = soundEngine.playConfirm()

    fun getCachedIcon(packageName: String): ImageBitmap? = repository.getCachedIcon(packageName)

    suspend fun loadIcon(packageName: String): ImageBitmap? = repository.getAppIcon(packageName)

    fun completeInitialSetup() {
        soundEngine.playLaunch()
        viewModelScope.launch {
            prefsStore.setSetupCompleted(true)
        }
    }

    fun selectMenu(menuId: String) {
        if (_activeMenuId.value != menuId) {
            soundEngine.playConfirm()
        }
        _activeMenuId.value = menuId
        _focusedPackage.value = null
    }

    fun addCustomMenu(title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        soundEngine.playConfirm()
        viewModelScope.launch {
            val newId = prefsStore.addCustomMenu(clean)
            _activeMenuId.value = newId
            _focusedPackage.value = null
        }
    }

    fun renameCustomMenu(menuId: String, newTitle: String) {
        soundEngine.playConfirm()
        viewModelScope.launch {
            prefsStore.renameCustomMenu(menuId, newTitle)
        }
    }

    fun deleteCustomMenu(menuId: String) {
        if (menuId == MENU_ID_HOME) return
        soundEngine.playBack()
        viewModelScope.launch {
            prefsStore.deleteCustomMenu(menuId)
            if (_activeMenuId.value == menuId) {
                _activeMenuId.value = MENU_ID_HOME
                _focusedPackage.value = null
            }
        }
    }

    fun focusApp(packageName: String) {
        if (_focusedPackage.value != packageName) {
            soundEngine.playNavTick()
            _focusedPackage.value = packageName
        }
    }

    fun focusFirstApp() {
        val ready = uiState.value as? LauncherUiState.Ready ?: return
        val target = ready.shelfApps.firstOrNull()?.packageName
        if (_focusedPackage.value != target) {
            soundEngine.playNavTick()
        }
        _focusedPackage.value = target
    }

    fun focusLastApp() {
        val ready = uiState.value as? LauncherUiState.Ready ?: return
        val target = ready.shelfApps.lastOrNull()?.packageName
        if (_focusedPackage.value != target) {
            soundEngine.playNavTick()
        }
        _focusedPackage.value = target
    }

    fun focusNextApp(): Boolean {
        val ready = uiState.value as? LauncherUiState.Ready ?: return false
        val apps = ready.shelfApps
        if (apps.isEmpty()) return false
        val currentIdx = apps.indexOfFirst { it.packageName == ready.focusedApp?.packageName }
        return if (currentIdx in 0 until apps.lastIndex) {
            _focusedPackage.value = apps[currentIdx + 1].packageName
            soundEngine.playNavTick()
            true
        } else if (currentIdx < 0) {
            _focusedPackage.value = apps.first().packageName
            soundEngine.playNavTick()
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
            soundEngine.playNavTick()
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
        if (_launchingApp.value != null) return
        soundEngine.playLaunch()
        _focusedPackage.value = app.packageName
        _activeOverlay.value = LauncherOverlay.None
        _librarySearchQuery.value = ""
        launchStartedAtMs = System.currentTimeMillis()
        _launchingApp.value = app

        viewModelScope.launch {
            delay(130L)
            if (repository.launchApp(app)) {
                prefsStore.recordLaunch(app.packageName)
            }
            delay(200L)
            _launchingApp.value = null
        }
    }

    fun refreshSystemRecentApps() {
        viewModelScope.launch {
            val granted = repository.hasUsageAccessPermission()
            _hasUsageAccess.value = granted
            _systemRecentPackages.value = if (granted) {
                repository.getSystemRecentPackages(limit = 10)
            } else {
                emptyList()
            }
        }
    }

    fun openUsageAccessSettings() {
        soundEngine.playConfirm()
        repository.openUsageAccessSettings()
    }

    fun onHostResumed() {
        if (_launchingApp.value != null && System.currentTimeMillis() - launchStartedAtMs > 160L) {
            _launchingApp.value = null
        }
        refreshSystemRecentApps()
    }

    fun openOverlay(overlay: LauncherOverlay) {
        soundEngine.playConfirm()
        _activeOverlay.value = overlay
    }

    fun closeOverlay() {
        if (_activeOverlay.value !is LauncherOverlay.None) {
            soundEngine.playBack()
        }
        _activeOverlay.value = LauncherOverlay.None
        _librarySearchQuery.value = ""
    }

    fun updateLibrarySearchQuery(query: String) {
        _librarySearchQuery.value = query
    }

    fun selectLibraryFilter(filter: LibraryFilter) {
        soundEngine.playNavTick()
        _libraryFilter.value = filter
    }

    fun toggleAppInActiveMenu(app: InstalledApp) {
        soundEngine.playConfirm()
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
        soundEngine.playConfirm()
        val targetMenuId = _activeMenuId.value
        viewModelScope.launch {
            if (!app.isInActiveMenu) {
                prefsStore.setAppInMenu(targetMenuId, app.packageName, true)
            }
            prefsStore.togglePinned(app.packageName)
        }
    }

    fun setAppCategory(app: InstalledApp, category: AppCategory) {
        soundEngine.playConfirm()
        viewModelScope.launch {
            prefsStore.setCategoryOverride(app.packageName, category)
        }
    }

    fun setAppHidden(app: InstalledApp, hidden: Boolean) {
        soundEngine.playConfirm()
        viewModelScope.launch {
            prefsStore.setHidden(app.packageName, hidden)
            if (hidden && _focusedPackage.value == app.packageName) {
                _focusedPackage.value = null
            }
        }
    }

    fun clearAllHidden() {
        soundEngine.playConfirm()
        viewModelScope.launch {
            prefsStore.clearAllHidden()
        }
    }

    fun updateBackdropStyle(style: BackdropStyle) {
        soundEngine.playConfirm()
        viewModelScope.launch {
            prefsStore.updateBackdropStyle(style)
        }
    }

    fun updateCustomWallpaper(uri: String?) {
        soundEngine.playConfirm()
        viewModelScope.launch {
            if (uri.isNullOrBlank()) {
                prefsStore.updateCustomWallpaper(null)
            } else {
                val durableUri = repository.saveCustomWallpaperFromGallery(uri) ?: uri
                prefsStore.updateCustomWallpaper(durableUri)
            }
        }
    }

    fun setPs5SoundEnabled(enabled: Boolean) {
        soundEngine.enabled = enabled
        if (enabled) {
            soundEngine.playConfirm()
        }
        viewModelScope.launch {
            prefsStore.setPs5SoundEnabled(enabled)
        }
    }

    fun setSoundVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        soundEngine.volume = clamped
        viewModelScope.launch {
            prefsStore.setSoundVolume(clamped)
        }
    }

    fun setFullscreenMode(enabled: Boolean) {
        soundEngine.playConfirm()
        viewModelScope.launch {
            prefsStore.setFullscreenMode(enabled)
        }
    }

    fun setDynamicAccentGlow(enabled: Boolean) {
        soundEngine.playConfirm()
        viewModelScope.launch {
            prefsStore.setDynamicAccentGlow(enabled)
        }
    }

    fun setShowAppNamesOnShelf(show: Boolean) {
        soundEngine.playConfirm()
        viewModelScope.launch {
            prefsStore.setShowAppNamesOnShelf(show)
        }
    }

    fun updateOrientationMode(mode: OrientationMode) {
        soundEngine.playConfirm()
        viewModelScope.launch {
            prefsStore.updateOrientationMode(mode)
        }
    }

    fun openAppInfo(packageName: String) {
        repository.openAppInfo(packageName)
    }

    fun openDefaultLauncherChooser() {
        soundEngine.playConfirm()
        repository.openHomeLauncherChooser()
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
        repository.release()
    }
}
