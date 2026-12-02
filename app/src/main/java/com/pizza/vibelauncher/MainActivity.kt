package com.pizza.vibelauncher

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.LauncherApps
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.UserHandle
import android.os.UserManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.core.content.edit

data class AppInfo(
    val appName: String,
    val packageName: String,
    val icon: Drawable,
    val userHandle: UserHandle? = null,
    val isWorkApp: Boolean = false
)

data class LaunchStat(
    val label: String,
    val isWorkApp: Boolean,
    val count: Int,
    val lastLaunched: Long?,
    val available: Boolean
)

class AppLauncherViewModel : ViewModel() {

    private val _searchText = MutableStateFlow("")
    val searchText: StateFlow<String> = _searchText.asStateFlow()

    // "apps" or "web" - which category the search bar operates on
    private val _searchCategory = MutableStateFlow("apps")
    val searchCategory: StateFlow<String> = _searchCategory.asStateFlow()

    private val _allApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val allApps: StateFlow<List<AppInfo>> = _allApps.asStateFlow()

    private val _filteredApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val filteredApps: StateFlow<List<AppInfo>> = _filteredApps.asStateFlow()
    
    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()
    
    private val _showAppPicker = MutableStateFlow(false)
    val showAppPicker: StateFlow<Boolean> = _showAppPicker.asStateFlow()
    
    private val _pickingDirection = MutableStateFlow("left")
    val pickingDirection: StateFlow<String> = _pickingDirection.asStateFlow()
    
    private val _leftSwipeApp = MutableStateFlow<AppInfo?>(null)
    val leftSwipeApp: StateFlow<AppInfo?> = _leftSwipeApp.asStateFlow()
    
    private val _rightSwipeApp = MutableStateFlow<AppInfo?>(null)
    val rightSwipeApp: StateFlow<AppInfo?> = _rightSwipeApp.asStateFlow()
    
    private val _upSwipeApp = MutableStateFlow<AppInfo?>(null)
    val upSwipeApp: StateFlow<AppInfo?> = _upSwipeApp.asStateFlow()
    
    private val _downSwipeApp = MutableStateFlow<AppInfo?>(null)
    val downSwipeApp: StateFlow<AppInfo?> = _downSwipeApp.asStateFlow()
    
    private val _longPressApp = MutableStateFlow<AppInfo?>(null)
    val longPressApp: StateFlow<AppInfo?> = _longPressApp.asStateFlow()
    
    private val _autoLaunchApp = MutableStateFlow<AppInfo?>(null)
    val autoLaunchApp: StateFlow<AppInfo?> = _autoLaunchApp.asStateFlow()
    
    private val _autoLaunchEnabled = MutableStateFlow(true)
    val autoLaunchEnabled: StateFlow<Boolean> = _autoLaunchEnabled.asStateFlow()

    private val _delayedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val delayedApps: StateFlow<List<AppInfo>> = _delayedApps.asStateFlow()

    private val _isDelayingLaunch = MutableStateFlow(false)
    val isDelayingLaunch: StateFlow<Boolean> = _isDelayingLaunch.asStateFlow()

    private val _delayTimerSeconds = MutableStateFlow(0)
    val delayTimerSeconds: StateFlow<Int> = _delayTimerSeconds.asStateFlow()

    private val _pendingLaunchApp = MutableStateFlow<AppInfo?>(null)
    val pendingLaunchApp: StateFlow<AppInfo?> = _pendingLaunchApp.asStateFlow()

    private val _delayDurationSeconds = MutableStateFlow(60)
    val delayDurationSeconds: StateFlow<Int> = _delayDurationSeconds.asStateFlow()

    private val _frequentApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val frequentApps: StateFlow<List<AppInfo>> = _frequentApps.asStateFlow()

    private val _frequentAppsEnabled = MutableStateFlow(false)
    val frequentAppsEnabled: StateFlow<Boolean> = _frequentAppsEnabled.asStateFlow()

    // "top", "middle" or "bottom". Top and bottom are anchored to the screen
    // edges; bottom floats above the keyboard.
    private val _searchBarPosition = MutableStateFlow("middle")
    val searchBarPosition: StateFlow<String> = _searchBarPosition.asStateFlow()

    private val _autoShowKeyboard = MutableStateFlow(true)
    val autoShowKeyboard: StateFlow<Boolean> = _autoShowKeyboard.asStateFlow()

    private lateinit var sharedPrefs: SharedPreferences

    fun onSearchTextChanged(text: String) {
        try {
            _searchText.value = text
            filterApps(text)
        } catch (e: Exception) {
        }
    }

    private fun filterApps(query: String) {
        viewModelScope.launch {
            try {
                if (query.isBlank()) {
                    _filteredApps.value = _allApps.value
                    return@launch
                }
                
                val searchQuery = query.lowercase().trim()
                val allApps = _allApps.value
                

                // Split apps into categories based on match quality
                val startsWithApps = mutableListOf<AppInfo>()
                val containsApps = mutableListOf<AppInfo>()
                
                allApps.forEach { app ->
                    try {
                        val appNameLower = app.appName.lowercase()

                        when {
                            // Apps that start with the query (highest priority)
                            appNameLower.startsWith(searchQuery) -> {
                                startsWithApps.add(app)
                            }
                            // Apps that contain the query anywhere in the name
                            appNameLower.contains(searchQuery) -> {
                                containsApps.add(app)
                            }
                        }
                    } catch (_: Exception) {
                    }
                }
                
                // Sort each category alphabetically, then combine
                try {
                    startsWithApps.sortBy { it.appName.lowercase() }
                    containsApps.sortBy { it.appName.lowercase() }
                    
                    val filteredResults = startsWithApps + containsApps

                    _filteredApps.value = filteredResults
                    
                    // Auto-launch if only one result and auto-launch is enabled
                    if (filteredResults.size == 1 && _autoLaunchEnabled.value && _searchCategory.value == "apps") {
                        _autoLaunchApp.value = filteredResults.first()
                    } else {
                        _autoLaunchApp.value = null
                    }
                } catch (e: Exception) {
                    _filteredApps.value = emptyList()
                }
                
            } catch (e: Exception) {
                _filteredApps.value = emptyList()
            }
        }
    }

    fun initializeSettings(context: Context) {
        sharedPrefs = context.getSharedPreferences("launcher_settings", Context.MODE_PRIVATE)
        loadSavedSwipeApps()
        loadAutoLaunchSetting()
        loadDelayDuration()
        loadFrequentAppsEnabled()
        // Recent Apps was replaced by Frequent Apps; drop its leftover data
        sharedPrefs.edit {
            remove("recent_apps")
            remove("recent_apps_enabled")
        }
        loadSearchBarPosition()
        loadAutoShowKeyboard()
    }
    
    private fun loadSavedSwipeApps() {
        val leftPackage = sharedPrefs.getString("left_swipe_package", null)
        val leftIsWork = sharedPrefs.getBoolean("left_swipe_is_work", false)
        val rightPackage = sharedPrefs.getString("right_swipe_package", null)
        val rightIsWork = sharedPrefs.getBoolean("right_swipe_is_work", false)
        val upPackage = sharedPrefs.getString("up_swipe_package", null)
        val upIsWork = sharedPrefs.getBoolean("up_swipe_is_work", false)
        val downPackage = sharedPrefs.getString("down_swipe_package", null)
        val downIsWork = sharedPrefs.getBoolean("down_swipe_is_work", false)
        val longPressPackage = sharedPrefs.getString("long_press_package", null)
        val longPressIsWork = sharedPrefs.getBoolean("long_press_is_work", false)

        // Find apps in current app list, matching both package name and work profile status
        val apps = _allApps.value
        _leftSwipeApp.value = apps.find { it.packageName == leftPackage && it.isWorkApp == leftIsWork }
        _rightSwipeApp.value = apps.find { it.packageName == rightPackage && it.isWorkApp == rightIsWork }
        _upSwipeApp.value = apps.find { it.packageName == upPackage && it.isWorkApp == upIsWork }
        _downSwipeApp.value = apps.find { it.packageName == downPackage && it.isWorkApp == downIsWork }
        _longPressApp.value = apps.find { it.packageName == longPressPackage && it.isWorkApp == longPressIsWork }
    }
    
    private fun loadAutoLaunchSetting() {
        _autoLaunchEnabled.value = sharedPrefs.getBoolean("auto_launch_enabled", true)
    }

    private fun loadDelayDuration() {
        _delayDurationSeconds.value = sharedPrefs.getInt("delay_duration_seconds", 60)
    }

    private fun loadSearchBarPosition() {
        _searchBarPosition.value = sharedPrefs.getString("search_bar_position", "middle") ?: "middle"
    }

    fun setSearchBarPosition(position: String) {
        _searchBarPosition.value = position
        sharedPrefs.edit { putString("search_bar_position", position) }
    }

    private fun loadAutoShowKeyboard() {
        _autoShowKeyboard.value = sharedPrefs.getBoolean("auto_show_keyboard", true)
    }

    fun setAutoShowKeyboard(enabled: Boolean) {
        _autoShowKeyboard.value = enabled
        sharedPrefs.edit { putBoolean("auto_show_keyboard", enabled) }
    }

    
    fun setAutoLaunchEnabled(enabled: Boolean) {
        _autoLaunchEnabled.value = enabled
        sharedPrefs.edit { putBoolean("auto_launch_enabled", enabled) }
    }

    fun setDelayDuration(seconds: Int) {
        _delayDurationSeconds.value = seconds
        sharedPrefs.edit { putInt("delay_duration_seconds", seconds) }
    }

    private fun loadDelayedApps() {
        val delayedPackagesSet = sharedPrefs.getStringSet("delayed_apps_packages", emptySet()) ?: emptySet()
        val allApps = _allApps.value
        
        val delayed = allApps.filter { app ->
            val key = "${app.packageName}|${app.isWorkApp}"
            delayedPackagesSet.contains(key)
        }
        _delayedApps.value = delayed
    }

    fun addDelayedApp(app: AppInfo) {
        val currentList = _delayedApps.value.toMutableList()
        if (currentList.none { it.packageName == app.packageName && it.userHandle == app.userHandle }) {
            currentList.add(app)
            _delayedApps.value = currentList
            saveDelayedApps()
        }
    }

    fun removeDelayedApp(app: AppInfo) {
        val currentList = _delayedApps.value.toMutableList()
        val wasRemoved = currentList.removeIf { it.packageName == app.packageName && it.userHandle == app.userHandle }
        if (wasRemoved) {
            _delayedApps.value = currentList
            saveDelayedApps()
        }
    }

    private fun saveDelayedApps() {
        val set = _delayedApps.value.map { "${it.packageName}|${it.isWorkApp}" }.toSet()
        sharedPrefs.edit { putStringSet("delayed_apps_packages", set) }
    }

    // Launch counts keyed by "package|isWorkApp", persisted as "key=count,..."
    private val launchCounts = mutableMapOf<String, Int>()
    // When each app was last counted, epoch millis, persisted as "key=millis,..."
    private val lastLaunchTimes = mutableMapOf<String, Long>()

    private val _launchStats = MutableStateFlow<List<LaunchStat>>(emptyList())
    val launchStats: StateFlow<List<LaunchStat>> = _launchStats.asStateFlow()

    private fun parseKeyValues(raw: String?): List<Pair<String, String>> =
        raw?.split(",")
            ?.mapNotNull { entry ->
                val key = entry.substringBeforeLast("=", "")
                val value = entry.substringAfterLast("=", "")
                if (key.isNotEmpty() && value.isNotEmpty()) key to value else null
            }
            ?: emptyList()

    fun resetLaunchCounts() {
        launchCounts.clear()
        lastLaunchTimes.clear()
        sharedPrefs.edit {
            remove("launch_counts")
            remove("launch_last")
        }
        updateFrequentApps()
    }

    private fun loadFrequentAppsEnabled() {
        _frequentAppsEnabled.value = sharedPrefs.getBoolean("frequent_apps_enabled", false)
    }

    fun setFrequentAppsEnabled(enabled: Boolean) {
        _frequentAppsEnabled.value = enabled
        sharedPrefs.edit { putBoolean("frequent_apps_enabled", enabled) }
    }

    private fun loadLaunchCounts() {
        launchCounts.clear()
        lastLaunchTimes.clear()
        parseKeyValues(sharedPrefs.getString("launch_counts", null)).forEach { (key, value) ->
            value.toIntOrNull()?.let { launchCounts[key] = it }
        }
        parseKeyValues(sharedPrefs.getString("launch_last", null)).forEach { (key, value) ->
            value.toLongOrNull()?.let { lastLaunchTimes[key] = it }
        }
        updateFrequentApps()
    }

    private fun updateFrequentApps() {
        val apps = _allApps.value
        val sorted = launchCounts.entries.sortedByDescending { it.value }
        _frequentApps.value = sorted
            .mapNotNull { (key, _) -> apps.find { "${it.packageName}|${it.isWorkApp}" == key } }
            .take(MAX_FREQUENT_APPS)
        // Every tracked app, including ones the launcher can't currently see
        // (uninstalled, or work apps while the work profile is paused)
        _launchStats.value = sorted.map { (key, count) ->
            val app = apps.find { "${it.packageName}|${it.isWorkApp}" == key }
            LaunchStat(
                label = app?.appName ?: key.substringBeforeLast("|"),
                isWorkApp = key.substringAfterLast("|") == "true",
                count = count,
                lastLaunched = lastLaunchTimes[key],
                available = app != null
            )
        }
    }

    private fun recordAppLaunch(packageName: String, userHandle: UserHandle?) {
        if (!_frequentAppsEnabled.value) return
        val app = _allApps.value.find {
            it.packageName == packageName && (userHandle == null || it.userHandle == userHandle)
        } ?: return

        val key = "${app.packageName}|${app.isWorkApp}"
        launchCounts[key] = (launchCounts[key] ?: 0) + 1
        lastLaunchTimes[key] = System.currentTimeMillis()
        sharedPrefs.edit {
            putString("launch_counts", launchCounts.entries.joinToString(",") { "${it.key}=${it.value}" })
            putString("launch_last", lastLaunchTimes.entries.joinToString(",") { "${it.key}=${it.value}" })
        }
        updateFrequentApps()
    }

    private var timerJob: kotlinx.coroutines.Job? = null
    private var pendingLaunchRecordLaunch = true

    private fun startLaunchDelay(app: AppInfo, recordLaunch: Boolean) {
        pendingLaunchRecordLaunch = recordLaunch
        _pendingLaunchApp.value = app
        _delayTimerSeconds.value = _delayDurationSeconds.value
        _isDelayingLaunch.value = true
        
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_delayTimerSeconds.value > 0 && _isDelayingLaunch.value) {
                kotlinx.coroutines.delay(1000)
                if (!_isDelayingLaunch.value) return@launch
                _delayTimerSeconds.value -= 1
            }
        }
    }

    fun cancelLaunchDelay() {
        _isDelayingLaunch.value = false
        _pendingLaunchApp.value = null
        timerJob?.cancel()
    }

    fun completeDelayedLaunch(context: Context) {
        val app = _pendingLaunchApp.value
        if (app != null) {
            _isDelayingLaunch.value = false
            launchApp(context, app.packageName, app.userHandle, clearSearch = true, bypassDelay = true, recordLaunch = pendingLaunchRecordLaunch)
            _pendingLaunchApp.value = null
        }
    }
    
    private fun setLeftSwipeApp(app: AppInfo?) {
        _leftSwipeApp.value = app
        sharedPrefs.edit {
            putString("left_swipe_package", app?.packageName)
            putBoolean("left_swipe_is_work", app?.isWorkApp ?: false)
        }
    }
    
    private fun setRightSwipeApp(app: AppInfo?) {
        _rightSwipeApp.value = app
        sharedPrefs.edit {
            putString("right_swipe_package", app?.packageName)
            putBoolean("right_swipe_is_work", app?.isWorkApp ?: false)
        }
    }
    
    private fun setUpSwipeApp(app: AppInfo?) {
        _upSwipeApp.value = app
        sharedPrefs.edit {
            putString("up_swipe_package", app?.packageName)
            putBoolean("up_swipe_is_work", app?.isWorkApp ?: false)
        }
    }
    
    private fun setDownSwipeApp(app: AppInfo?) {
        _downSwipeApp.value = app
        sharedPrefs.edit {
            putString("down_swipe_package", app?.packageName)
            putBoolean("down_swipe_is_work", app?.isWorkApp ?: false)
        }
    }
    
    private fun setLongPressApp(app: AppInfo?) {
        _longPressApp.value = app
        sharedPrefs.edit {
            putString("long_press_package", app?.packageName)
            putBoolean("long_press_is_work", app?.isWorkApp ?: false)
        }
    }
    
    fun showSettings() {
        _showSettings.value = true
    }
    
    fun hideSettings() {
        _showSettings.value = false
    }
    
    fun openDefaultLauncherSettings(context: Context) {
        try {
            val intent = Intent(android.provider.Settings.ACTION_HOME_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
        }
    }
    
    fun showAppPickerForLeft() {
        _pickingDirection.value = "left"
        _showAppPicker.value = true
    }
    
    fun showAppPickerForRight() {
        _pickingDirection.value = "right"
        _showAppPicker.value = true
    }
    
    fun showAppPickerForUp() {
        _pickingDirection.value = "up"
        _showAppPicker.value = true
    }
    
    fun showAppPickerForDown() {
        _pickingDirection.value = "down"
        _showAppPicker.value = true
    }
    
    fun showAppPickerForLongPress() {
        _pickingDirection.value = "longpress"
        _showAppPicker.value = true
    }

    fun showAppPickerForDelayed() {
        _pickingDirection.value = "delayed"
        _showAppPicker.value = true
    }
    
    fun hideAppPicker() {
        _showAppPicker.value = false
    }
    
    fun selectAppFromPicker(app: AppInfo) {
        when (_pickingDirection.value) {
            "left" -> setLeftSwipeApp(app)
            "right" -> setRightSwipeApp(app)
            "up" -> setUpSwipeApp(app)
            "down" -> setDownSwipeApp(app)
            "longpress" -> setLongPressApp(app)
            "delayed" -> addDelayedApp(app)
        }
        hideAppPicker()
    }
    
    // Gesture launches are not counted as frequent - the user already has a
    // dedicated gesture for these apps.
    fun onSwipeLeft(context: Context) {
        _leftSwipeApp.value?.let { app ->
            launchApp(context, app.packageName, app.userHandle, recordLaunch = false)
        }
    }

    fun onSwipeRight(context: Context) {
        _rightSwipeApp.value?.let { app ->
            launchApp(context, app.packageName, app.userHandle, recordLaunch = false)
        }
    }

    fun onSwipeUp(context: Context) {
        _upSwipeApp.value?.let { app ->
            launchApp(context, app.packageName, app.userHandle, recordLaunch = false)
        }
    }

    fun onSwipeDown(context: Context) {
        _downSwipeApp.value?.let { app ->
            launchApp(context, app.packageName, app.userHandle, recordLaunch = false)
        }
    }

    fun onLongPress(context: Context) {
        _longPressApp.value?.let { app ->
            launchApp(context, app.packageName, app.userHandle, recordLaunch = false)
        }
    }

    private var launcherAppsCallback: LauncherApps.Callback? = null
    private var appContext: Context? = null

    // Reload the app list in the background whenever a package is installed,
    // removed or updated (covers work profile apps too).
    fun startListeningForAppChanges(context: Context) {
        if (launcherAppsCallback != null) return
        val app = context.applicationContext
        appContext = app
        val launcherApps = app.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val callback = object : LauncherApps.Callback() {
            override fun onPackageAdded(packageName: String?, user: UserHandle?) = reload()
            override fun onPackageRemoved(packageName: String?, user: UserHandle?) = reload()
            override fun onPackageChanged(packageName: String?, user: UserHandle?) = reload()
            override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = reload()
            override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = reload()

            private fun reload() {
                appContext?.let { loadInstalledApps(it) }
            }
        }
        try {
            launcherApps.registerCallback(callback, android.os.Handler(android.os.Looper.getMainLooper()))
            launcherAppsCallback = callback
        } catch (e: Exception) {
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            launcherAppsCallback?.let { callback ->
                (appContext?.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps)
                    ?.unregisterCallback(callback)
            }
        } catch (e: Exception) {
        }
        launcherAppsCallback = null
    }

    fun loadInstalledApps(context: Context) {
        viewModelScope.launch {
            val packageManager = context.packageManager
            val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            
            val apps = withContext(Dispatchers.IO) {
                val allApps = mutableListOf<AppInfo>()
                
                // Get all user profiles (including work profile)
                val userProfiles = try {
                    userManager.userProfiles
                } catch (e: Exception) {
                    listOf(android.os.Process.myUserHandle())
                }

                userProfiles.forEach { userHandle ->
                    try {
                        val isWorkProfile = userHandle != android.os.Process.myUserHandle()

                        // Get apps for this user profile
                        val launcherActivities = try {
                            launcherApps.getActivityList(null, userHandle)
                        } catch (e: Exception) {
                            emptyList()
                        }

                        var successCount = 0
                        var errorCount = 0
                        
                        launcherActivities.forEach { activityInfo ->
                            try {
                                val appName = activityInfo.label.toString()
                                val packageName = activityInfo.applicationInfo.packageName

                                val icon = try {
                                    activityInfo.getBadgedIcon(0)
                                } catch (e: Exception) {
                                    // Fallback to package manager icon
                                    try {
                                        packageManager.getApplicationIcon(packageName)
                                    } catch (e2: Exception) {
                                        null
                                    }
                                }
                                
                                if (icon != null) {
                                    allApps.add(
                                        AppInfo(
                                            appName = appName,
                                            packageName = packageName,
                                            icon = icon,
                                            userHandle = userHandle,
                                            isWorkApp = isWorkProfile
                                        )
                                    )
                                    successCount++
                                }
                            } catch (e: Exception) {
                                errorCount++
                            }
                        }
                    } catch (e: Exception) {
                    }
                }
                
                allApps
            }.sortedBy { it.appName.lowercase() }

            _allApps.value = apps
            loadSavedSwipeApps() // Reload swipe apps after loading all apps
            loadDelayedApps()
            loadLaunchCounts()
            filterApps(_searchText.value)
        }
    }

    fun clearSearchText() {
        _searchText.value = ""
        filterApps("")
    }

    fun toggleSearchCategory() {
        _searchCategory.value = if (_searchCategory.value == "apps") "web" else "apps"
        // Re-evaluate auto-launch under the new category
        filterApps(_searchText.value)
    }

    fun openAppSettings(context: Context, app: AppInfo) {
        try {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val userHandle = app.userHandle ?: android.os.Process.myUserHandle()
            val activities = launcherApps.getActivityList(app.packageName, userHandle)
            if (activities.isNotEmpty()) {
                // Works for both personal and work profile apps
                launcherApps.startAppDetailsActivity(activities[0].componentName, userHandle, null, null)
            } else {
                val intent = Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.fromParts("package", app.packageName, null)
                )
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
        } catch (e: Exception) {
        }
    }

    fun performWebSearch(context: Context) {
        val query = _searchText.value.trim()
        if (query.isEmpty()) return
        val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
        }
        context.startActivity(intent)
        clearSearchText()
    }

    fun launchApp(context: Context, packageName: String, userHandle: UserHandle? = null, clearSearch: Boolean = false, bypassDelay: Boolean = false, recordLaunch: Boolean = true) {
        try {
            // Check for delayed launch
            if (!bypassDelay) {
                val isDelayed = _delayedApps.value.any { it.packageName == packageName && (it.userHandle == userHandle || userHandle == null) }
                if (isDelayed) {
                    val app = _allApps.value.find { it.packageName == packageName && (it.userHandle == userHandle || userHandle == null) }
                    if (app != null) {
                        startLaunchDelay(app, recordLaunch)
                        return
                    }
                }
            }

            if (recordLaunch) {
                recordAppLaunch(packageName, userHandle)
            }

            if (userHandle != null && userHandle != android.os.Process.myUserHandle()) {
                // Launch work app using LauncherApps service
                val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
                try {
                    val activities = launcherApps.getActivityList(packageName, userHandle)
                    if (activities.isNotEmpty()) {
                        launcherApps.startMainActivity(
                            activities[0].componentName,
                            userHandle,
                            null,
                            null
                        )
                    } else {
                    }
                } catch (e: Exception) {
                }
            } else {
                // Launch regular app
                val packageManager = context.packageManager
                val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
                launchIntent?.let { intent ->
                    context.startActivity(intent)
                }
            }
            
            if (clearSearch) {
                clearSearchText()
            }
        } catch (e: Exception) {
        }
    }

    companion object {
        private const val MAX_FREQUENT_APPS = 6
    }
}


class MainActivity : ComponentActivity() {
    private val viewModel: AppLauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Set wallpaper flags for launcher
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        
        viewModel.initializeSettings(applicationContext)
        viewModel.loadInstalledApps(applicationContext)
        viewModel.startListeningForAppChanges(applicationContext)

        setContent {
            LauncherApp(viewModel = viewModel)
        }
    }

}

@Composable
fun LauncherApp(viewModel: AppLauncherViewModel) {
    val showSettings by viewModel.showSettings.collectAsState()
    val showAppPicker by viewModel.showAppPicker.collectAsState()
    val isDelayingLaunch by viewModel.isDelayingLaunch.collectAsState()
    
    // Base screen content
    if (showSettings) {
        SettingsScreen(viewModel = viewModel)
    } else {
        AppLauncherScreen(viewModel = viewModel)
    }
    
    // App picker overlay (renders on top)
    if (showAppPicker) {
        AppPickerDialog(viewModel = viewModel)
    }

    // Delay timer overlay (highest priority)
    if (isDelayingLaunch) {
        DelayTimerScreen(viewModel = viewModel)
    }
}

@Composable
fun AppLauncherScreen(viewModel: AppLauncherViewModel) {
    val searchText by viewModel.searchText.collectAsState()
    val searchCategory by viewModel.searchCategory.collectAsState()
    val filteredApps by viewModel.filteredApps.collectAsState()
    val autoLaunchApp by viewModel.autoLaunchApp.collectAsState()
    val autoLaunchEnabled by viewModel.autoLaunchEnabled.collectAsState()
    val frequentApps by viewModel.frequentApps.collectAsState()
    val frequentAppsEnabled by viewModel.frequentAppsEnabled.collectAsState()
    val searchBarPosition by viewModel.searchBarPosition.collectAsState()
    val autoShowKeyboard by viewModel.autoShowKeyboard.collectAsState()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val lifecycleOwner = LocalLifecycleOwner.current

    var dragStartX by remember { mutableFloatStateOf(0f) }
    var dragStartY by remember { mutableFloatStateOf(0f) }
    var isSearchFocused by remember { mutableStateOf(false) }
    
    // Auto-launch when only one result
    LaunchedEffect(autoLaunchApp) {
        autoLaunchApp?.let { app ->
            focusManager.clearFocus()
            viewModel.launchApp(context, app.packageName, app.userHandle, clearSearch = true)
        }
    }
    
    // Request focus on the search field when screen loads or resumes, which
    // opens the keyboard - unless the user turned that off
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && autoShowKeyboard) {
                focusRequester.requestFocus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(horizontal = 32.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = {
                        viewModel.onLongPress(context)
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        dragStartX = offset.x
                        dragStartY = offset.y
                    },
                    onDragEnd = {
                        // No action needed on drag end
                    }
                ) { change, _ ->
                    val deltaX = change.position.x - dragStartX
                    val deltaY = change.position.y - dragStartY
                    val minSwipeDistance = 200f
                    
                    // Determine if it's primarily horizontal or vertical swipe
                    if (abs(deltaX) > abs(deltaY)) {
                        // Horizontal swipe
                        if (abs(deltaX) > minSwipeDistance) {
                            if (deltaX > 0) {
                                // Swipe right
                                viewModel.onSwipeRight(context)
                            } else {
                                // Swipe left
                                viewModel.onSwipeLeft(context)
                            }
                        }
                    } else {
                        // Vertical swipe
                        if (abs(deltaY) > minSwipeDistance) {
                            if (deltaY > 0) {
                                // Swipe down
                                viewModel.onSwipeDown(context)
                            } else {
                                // Swipe up
                                viewModel.onSwipeUp(context)
                            }
                        }
                    }
                }
            }
    ) {
        // Search bar - text field on top, category chip below, one rounded container
        val searchBar: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(28.dp))
                .border(
                    1.5.dp,
                    Color.White.copy(alpha = if (isSearchFocused) 0.5f else 0.3f),
                    RoundedCornerShape(28.dp)
                )
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // Most frequently launched apps, one tap away. Hidden while typing
            // and in web mode so it never competes with results.
            if (frequentAppsEnabled && frequentApps.isNotEmpty() && searchText.isEmpty() && searchCategory == "apps") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    frequentApps.forEach { appInfo ->
                        FrequentAppIcon(
                            appInfo = appInfo,
                            onClick = {
                                focusManager.clearFocus()
                                viewModel.launchApp(context, appInfo.packageName, appInfo.userHandle, clearSearch = true)
                            },
                            onLongClick = {
                                focusManager.clearFocus()
                                viewModel.openAppSettings(context, appInfo)
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
            BasicTextField(
                value = searchText,
                onValueChange = { viewModel.onSearchTextChanged(it) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        if (searchCategory == "web") {
                            focusManager.clearFocus()
                            viewModel.performWebSearch(context)
                        } else if (filteredApps.size == 1 && autoLaunchEnabled) {
                            val app = filteredApps.first()
                            focusManager.clearFocus()
                            viewModel.launchApp(context, app.packageName, app.userHandle, clearSearch = true)
                        }
                    }
                ),
                decorationBox = { innerTextField ->
                    Box {
                        if (searchText.isEmpty()) {
                            Text(
                                if (searchCategory == "web") "Search the web..." else "Search apps...",
                                color = Color.White.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        innerTextField()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { isSearchFocused = it.isFocused }
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                        .clickable { viewModel.toggleSearchCategory() }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (searchCategory == "web") "Web" else "Apps",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                // Settings - lives inside the bar so it works for every position
                Box(
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                        .clickable { viewModel.showSettings() }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "⚙",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
        }

        // Results - flow next to the search bar (below it, or above
        // it when the bar is at the bottom). Web searches show no results card.
        val resultsSection: @Composable () -> Unit = {
        if (searchText.isNotEmpty() && searchCategory == "apps") {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color.Black.copy(alpha = 0.85f)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No apps found",
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    // In bottom mode the list is reversed so the best match sits
                    // at the bottom, closest to the search bar and the thumb
                    val displayApps = filteredApps.take(5)
                        .let { if (searchBarPosition == "bottom") it.reversed() else it }
                    LazyColumn(
                        modifier = Modifier.padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(displayApps, key = { "${it.packageName}_${it.userHandle?.hashCode() ?: 0}" }) { appInfo ->
                            AppListItem(
                                appInfo = appInfo,
                                onLongClick = {
                                    focusManager.clearFocus()
                                    viewModel.openAppSettings(context, appInfo)
                                    viewModel.clearSearchText()
                                }
                            ) {
                                // If we don't clear the focus then the keyboard still shows when the user
                                // returns to the launcher.
                                focusManager.clearFocus()
                                viewModel.launchApp(context, appInfo.packageName, appInfo.userHandle, clearSearch = true)
                            }
                        }
                    }
                }
            }
        }
        }

        Column(
            modifier = when (searchBarPosition) {
                "top" -> Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                "bottom" -> Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .imePadding() // slide up with the keyboard
                    .padding(bottom = 8.dp)
                else -> Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = 175.dp)
            }
        ) {
            if (searchBarPosition == "bottom") {
                resultsSection()
                Spacer(modifier = Modifier.height(12.dp))
                searchBar()
            } else {
                searchBar()
                Spacer(modifier = Modifier.height(12.dp))
                resultsSection()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FrequentAppIcon(appInfo: AppInfo, onClick: () -> Unit, onLongClick: () -> Unit) {
    val imageBitmap = remember(appInfo.icon) {
        try {
            appInfo.icon.toBitmap().asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
    val modifier = Modifier
        .size(32.dp)
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    imageBitmap?.let {
        Image(
            bitmap = it,
            contentDescription = appInfo.appName,
            modifier = modifier,
            colorFilter = ColorFilter.colorMatrix(
                ColorMatrix().apply { setToSaturation(0f) }
            )
        )
    } ?: Box(modifier)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppListItem(appInfo: AppInfo, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val imageBitmap = remember(appInfo.icon) {
            try {
                appInfo.icon.toBitmap().asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }

        imageBitmap?.let {
            Image(
                bitmap = it,
                contentDescription = "${appInfo.appName} icon",
                modifier = Modifier.size(40.dp),
                colorFilter = ColorFilter.colorMatrix(
                    ColorMatrix().apply { setToSaturation(0f) }
                )
            )
        } ?: Box(Modifier.size(40.dp))

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = appInfo.appName,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White
        )
    }
}

@Composable
fun SettingsScreen(viewModel: AppLauncherViewModel) {
    val leftSwipeApp by viewModel.leftSwipeApp.collectAsState()
    val rightSwipeApp by viewModel.rightSwipeApp.collectAsState()
    val upSwipeApp by viewModel.upSwipeApp.collectAsState()
    val downSwipeApp by viewModel.downSwipeApp.collectAsState()
    val longPressApp by viewModel.longPressApp.collectAsState()
    val autoLaunchEnabled by viewModel.autoLaunchEnabled.collectAsState()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.systemBars)
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Back button
        Button(
            onClick = { viewModel.hideSettings() },
            modifier = Modifier.align(Alignment.Start)
        ) {
            Text("← Back")
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Text(
            "Search Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // Auto-launch toggle
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.Black.copy(alpha = 0.7f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Auto Launch",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Automatically launch apps when search results show only one match",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                Switch(
                    checked = autoLaunchEnabled,
                    onCheckedChange = { viewModel.setAutoLaunchEnabled(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color.White.copy(alpha = 0.5f),
                        uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                        uncheckedTrackColor = Color.White.copy(alpha = 0.3f)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Frequent apps toggle
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.Black.copy(alpha = 0.7f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val frequentAppsEnabled by viewModel.frequentAppsEnabled.collectAsState()
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Frequent Apps",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Show your most launched apps as icons in the search bar",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                Switch(
                    checked = frequentAppsEnabled,
                    onCheckedChange = { viewModel.setFrequentAppsEnabled(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color.White.copy(alpha = 0.5f),
                        uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                        uncheckedTrackColor = Color.White.copy(alpha = 0.3f)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Launch counts behind Frequent Apps, so the tracking can be checked
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                val launchStats by viewModel.launchStats.collectAsState()
                Text(
                    "Launch Counts",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Launches counted from search and the Frequent Apps row while Frequent Apps is on. Opens from notifications, the app switcher, or gestures aren't counted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (launchStats.isEmpty()) {
                    Text(
                        "No launches counted yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                } else {
                    val now = System.currentTimeMillis()
                    launchStats.forEach { stat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stat.label + if (stat.isWorkApp) " (Work)" else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = if (stat.available) 1f else 0.5f)
                                )
                                val lastLaunched = stat.lastLaunched?.let {
                                    "last counted " + android.text.format.DateUtils.getRelativeTimeSpanString(
                                        it, now, android.text.format.DateUtils.MINUTE_IN_MILLIS
                                    )
                                }
                                val detail = listOfNotNull(
                                    lastLaunched,
                                    if (!stat.available) "not found on this device right now" else null
                                ).joinToString(" · ")
                                if (detail.isNotEmpty()) {
                                    Text(
                                        text = detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.5f)
                                    )
                                }
                            }
                            Text(
                                text = "${stat.count}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { viewModel.resetLaunchCounts() }) {
                        Text("Reset Counts")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Keyboard behavior toggle
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.Black.copy(alpha = 0.7f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val autoShowKeyboard by viewModel.autoShowKeyboard.collectAsState()
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Show Keyboard on Launch",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Automatically open the keyboard when the launcher appears",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                Switch(
                    checked = autoShowKeyboard,
                    onCheckedChange = { viewModel.setAutoShowKeyboard(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color.White.copy(alpha = 0.5f),
                        uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                        uncheckedTrackColor = Color.White.copy(alpha = 0.3f)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Search bar position picker
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                val searchBarPosition by viewModel.searchBarPosition.collectAsState()
                Text(
                    "Search Bar Position",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Where the search bar sits on the home screen. Bottom floats above the keyboard.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("top" to "Top", "middle" to "Middle", "bottom" to "Bottom").forEach { (value, label) ->
                        val selected = searchBarPosition == value
                        Box(
                            modifier = Modifier
                                .background(
                                    if (selected) Color.White.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.5f),
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable { viewModel.setSearchBarPosition(value) }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) Color.Black else Color.White,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            "Delayed Apps",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            "These apps will show a timer before launching to help reduce usage.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        
        Spacer(modifier = Modifier.height(16.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                val delayDuration by viewModel.delayDurationSeconds.collectAsState()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Delay Duration",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "${delayDuration / 60}m ${delayDuration % 60}s",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Slider(
                    value = delayDuration.toFloat(),
                    onValueChange = { viewModel.setDelayDuration(it.toInt()) },
                    valueRange = 5f..120f,
                    steps = 22,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        
        val delayedApps by viewModel.delayedApps.collectAsState()
        
        delayedApps.forEach { app ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (app.isWorkApp) "${app.appName} (Work)" else app.appName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    Button(onClick = { viewModel.removeDelayedApp(app) }) {
                        Text("Remove")
                    }
                }
            }
        }
        
        Button(
            onClick = { viewModel.showAppPickerForDelayed() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add Delayed App")
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Text(
            "Swipe Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White
        )
        
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            "Swipe in any direction on the main screen to launch your selected apps",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))
        
        // Left swipe setting
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.Black.copy(alpha = 0.7f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Left Swipe App",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    leftSwipeApp?.let { app ->
                        if (app.isWorkApp) "${app.appName} (Work)" else app.appName
                    } ?: "Not set",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.showAppPickerForLeft() }
                ) {
                    Text("Change")
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Right swipe setting
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.Black.copy(alpha = 0.7f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Right Swipe App",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    rightSwipeApp?.let { app ->
                        if (app.isWorkApp) "${app.appName} (Work)" else app.appName
                    } ?: "Not set",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.showAppPickerForRight() }
                ) {
                    Text("Change")
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Up swipe setting
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.Black.copy(alpha = 0.7f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Up Swipe App",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    upSwipeApp?.let { app ->
                        if (app.isWorkApp) "${app.appName} (Work)" else app.appName
                    } ?: "Not set",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.showAppPickerForUp() }
                ) {
                    Text("Change")
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Down swipe setting
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.Black.copy(alpha = 0.7f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Down Swipe App",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    downSwipeApp?.let { app ->
                        if (app.isWorkApp) "${app.appName} (Work)" else app.appName
                    } ?: "Not set",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.showAppPickerForDown() }
                ) {
                    Text("Change")
                }
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Text(
            "Long Press Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White
        )
        
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            "Long press anywhere on the main screen to launch your selected app",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))
        
        // Long press setting
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.Black.copy(alpha = 0.7f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Long Press App",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    longPressApp?.let { app ->
                        if (app.isWorkApp) "${app.appName} (Work)" else app.appName
                    } ?: "Not set",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.showAppPickerForLongPress() }
                ) {
                    Text("Change")
                }
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))

        Text(
            "Set as Default Launcher",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Set as default launcher button
        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.Black.copy(alpha = 0.7f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Make this your default launcher app",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.openDefaultLauncherSettings(context) }
                ) {
                    Text("Open Settings")
                }
            }
        }

    }
}

@Composable
fun AppPickerDialog(viewModel: AppLauncherViewModel) {
    val allApps by viewModel.allApps.collectAsState()
    val pickingDirection by viewModel.pickingDirection.collectAsState()
    var pickerQuery by remember { mutableStateOf("") }

    // The list keeps its alphabetical order; the query just narrows it
    val shownApps = remember(allApps, pickerQuery) {
        val query = pickerQuery.trim().lowercase()
        if (query.isEmpty()) allApps
        else allApps.filter { it.appName.lowercase().contains(query) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.8f))
            .clickable { viewModel.hideAppPicker() }
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .fillMaxHeight(0.8f)
                .align(Alignment.Center)
                .clickable { /* Prevent closing when clicking on card */ },
            colors = CardDefaults.cardColors(
                containerColor = Color.Black.copy(alpha = 0.9f)
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = when(pickingDirection) {
                         "longpress" -> "Select app for long press"
                         "delayed" -> "Select app to delay"
                         else -> "Select app for $pickingDirection swipe"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                BasicTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                    cursorBrush = SolidColor(Color.White),
                    decorationBox = { innerTextField ->
                        Box {
                            if (pickerQuery.isEmpty()) {
                                Text(
                                    "Search apps...",
                                    color = Color.White.copy(alpha = 0.6f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(shownApps, key = { "${it.packageName}_${it.userHandle?.hashCode() ?: 0}" }) { app ->
                        AppPickerItem(
                            app = app,
                            onClick = { viewModel.selectAppFromPicker(app) }
                        )
                    }
                    if (shownApps.isEmpty()) {
                        item {
                            Text(
                                "No apps found",
                                color = Color.White.copy(alpha = 0.6f),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { viewModel.hideAppPicker() },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}

@Composable
fun AppPickerItem(app: AppInfo, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val imageBitmap = remember(app.icon) {
            try {
                app.icon.toBitmap().asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }

        imageBitmap?.let {
            Image(
                bitmap = it,
                contentDescription = "${app.appName} icon",
                modifier = Modifier.size(32.dp),
                colorFilter = ColorFilter.colorMatrix(
                    ColorMatrix().apply { setToSaturation(0f) }
                )
            )
        } ?: Box(Modifier.size(32.dp))

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = if (app.isWorkApp) "${app.appName} (Work)" else app.appName,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
        )
    }
}

@Composable
fun DelayTimerScreen(viewModel: AppLauncherViewModel) {
    val remainingSeconds by viewModel.delayTimerSeconds.collectAsState()
    val pendingApp by viewModel.pendingLaunchApp.collectAsState()
    val context = LocalContext.current
    
    // Auto-complete when timer hits 0
    LaunchedEffect(remainingSeconds) {
        if (remainingSeconds == 0) {
            viewModel.completeDelayedLaunch(context)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.95f))
            .pointerInput(Unit) {
                detectTapGestures { /* Block touches */ }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            pendingApp?.let { app ->
                val imageBitmap = remember(app.icon) {
                    try {
                        app.icon.toBitmap().asImageBitmap()
                    } catch (e: Exception) {
                        null
                    }
                }

                imageBitmap?.let {
                    Image(
                        bitmap = it,
                        contentDescription = null,
                        modifier = Modifier.size(80.dp),
                         colorFilter = ColorFilter.colorMatrix(
                            ColorMatrix().apply { setToSaturation(0f) }
                        )
                    )
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Text(
                    text = "Opening ${app.appName} in...",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Text(
                text = "$remainingSeconds",
                style = MaterialTheme.typography.displayLarge,
                color = Color.White
            )
            
            Spacer(modifier = Modifier.height(48.dp))
            
            Button(
                onClick = { viewModel.cancelLaunchDelay() },
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = Color.White.copy(alpha = 0.2f)
                )
            ) {
                Text("Cancel", color = Color.White)
            }
        }
    }
}