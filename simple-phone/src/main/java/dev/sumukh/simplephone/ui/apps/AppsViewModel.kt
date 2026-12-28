package dev.sumukh.simplephone.ui.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.sumukh.simplephone.core.AllowedApp
import dev.sumukh.simplephone.core.AllowedAppRepository
import dev.sumukh.simplephone.core.AppLauncher
import dev.sumukh.simplephone.core.SetupValidator
import dev.sumukh.simplephone.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** State for the caregiver-approved Apps grid and allowlist editor. */
data class AppsUiState(
    val allowedApps: List<AllowedApp> = emptyList(),
    val launchableApps: List<AllowedApp> = emptyList(),
    val errorMessage: String? = null,
    val loading: Boolean = true,
)

/** User actions on the Apps screen. */
sealed interface AppsIntent {
    data class Launch(
        val app: AllowedApp,
    ) : AppsIntent

    data class Add(
        val app: AllowedApp,
    ) : AppsIntent

    data class Remove(
        val packageName: String,
    ) : AppsIntent

    data object DismissError : AppsIntent
}

/** Loads allowed and launchable apps, launches approved apps and edits the allowlist. */
class AppsViewModel(
    private val appLauncher: AppLauncher,
    private val allowedAppRepository: AllowedAppRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AppsUiState())
    val uiState: StateFlow<AppsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val launchable = appLauncher.launchableApps()
            _uiState.value = _uiState.value.copy(launchableApps = launchable)
        }
        viewModelScope.launch {
            allowedAppRepository.allowedApps.collect { apps ->
                _uiState.value =
                    _uiState.value.copy(
                        allowedApps = apps.sortedBy { it.order },
                        loading = false,
                    )
            }
        }
    }

    fun onIntent(intent: AppsIntent) {
        when (intent) {
            is AppsIntent.Launch -> launch(intent.app)
            is AppsIntent.Add -> add(intent.app)
            is AppsIntent.Remove -> remove(intent.packageName)
            AppsIntent.DismissError -> _uiState.value = _uiState.value.copy(errorMessage = null)
        }
    }

    private fun launch(app: AllowedApp) {
        val allowed = _uiState.value.allowedApps.any { it.packageName == app.packageName }
        if (!allowed) {
            _uiState.value = _uiState.value.copy(errorMessage = "App is not approved")
            return
        }
        if (!appLauncher.launch(app.packageName)) {
            _uiState.value = _uiState.value.copy(errorMessage = "Unable to open ${app.label}")
        }
    }

    private fun add(app: AllowedApp) {
        val current = _uiState.value.allowedApps
        val proposed = current + app.copy(order = current.size)
        val validation = SetupValidator.validateAllowedApps(proposed)
        if (!validation.isValid) {
            _uiState.value = _uiState.value.copy(errorMessage = validation.errors.joinToString("\n"))
            return
        }
        viewModelScope.launch {
            allowedAppRepository.replaceAll(proposed)
            _uiState.value = _uiState.value.copy(errorMessage = null)
        }
    }

    private fun remove(packageName: String) {
        val proposed = _uiState.value.allowedApps.filterNot { it.packageName == packageName }
        viewModelScope.launch {
            allowedAppRepository.replaceAll(proposed)
            _uiState.value = _uiState.value.copy(errorMessage = null)
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    AppsViewModel(
                        appLauncher = container.appLauncher,
                        allowedAppRepository = container.allowedAppRepository,
                    )
                }
            }
    }
}
