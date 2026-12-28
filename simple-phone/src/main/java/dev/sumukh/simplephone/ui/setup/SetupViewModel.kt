package dev.sumukh.simplephone.ui.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.sumukh.simplephone.core.AllowedApp
import dev.sumukh.simplephone.core.AllowedAppRepository
import dev.sumukh.simplephone.core.AppLauncher
import dev.sumukh.simplephone.core.AppPermission
import dev.sumukh.simplephone.core.Contact
import dev.sumukh.simplephone.core.ContactUseCases
import dev.sumukh.simplephone.core.EngineGateway
import dev.sumukh.simplephone.core.Pbkdf2PinHasher
import dev.sumukh.simplephone.core.PermissionGateway
import dev.sumukh.simplephone.core.PinHasher
import dev.sumukh.simplephone.core.RoleGateway
import dev.sumukh.simplephone.core.SettingsRepository
import dev.sumukh.simplephone.core.SetupFlow
import dev.sumukh.simplephone.core.SetupState
import dev.sumukh.simplephone.core.SetupStateRepository
import dev.sumukh.simplephone.core.SetupStep
import dev.sumukh.simplephone.core.SetupValidator
import dev.sumukh.simplephone.di.AppContainer
import dev.sumukh.simplephone.ui.caregiver.PermissionCheckItem
import dev.sumukh.simplephone.ui.home.HomeUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** State for the linear setup wizard. */
data class SetupUiState(
    val step: SetupStep = SetupStep.WELCOME,
    val languageTag: String = "en",
    val contacts: List<Contact> = emptyList(),
    val allowedApps: List<AllowedApp> = emptyList(),
    val launchableApps: List<AllowedApp> = emptyList(),
    val permissions: List<PermissionCheckItem> = emptyList(),
    val isDefaultHome: Boolean = false,
    val pin: String = "",
    val pinConfirm: String = "",
    val emergencyNumber: String = "112",
    val observerUrl: String = "",
    val health: HomeUiState = HomeUiState(),
    val degradedAcknowledged: Boolean = false,
    val errorMessage: String? = null,
    val showExitConfirmation: Boolean = false,
    val completed: Boolean = false,
    val loading: Boolean = true,
)

/** User actions in the setup wizard. */
sealed interface SetupIntent {
    data object Next : SetupIntent

    data object Back : SetupIntent

    data class SelectLanguage(
        val tag: String,
    ) : SetupIntent

    data class AddContact(
        val contact: Contact,
    ) : SetupIntent

    data class RemoveContact(
        val id: String,
    ) : SetupIntent

    data class AddApp(
        val app: AllowedApp,
    ) : SetupIntent

    data class RemoveApp(
        val packageName: String,
    ) : SetupIntent

    data class UpdatePin(
        val pin: String,
    ) : SetupIntent

    data class UpdatePinConfirm(
        val pin: String,
    ) : SetupIntent

    data class UpdateEmergencyNumber(
        val number: String,
    ) : SetupIntent

    data class UpdateObserverUrl(
        val url: String,
    ) : SetupIntent

    data object AcknowledgeDegraded : SetupIntent

    data class FixPermission(
        val permission: AppPermission,
    ) : SetupIntent

    data object RefreshPermissions : SetupIntent

    data object RefreshHealth : SetupIntent

    data object RequestDefaultHome : SetupIntent

    data object ConfirmExit : SetupIntent

    data object CancelExit : SetupIntent
}

/** Drives the linear setup wizard with validation, persistence and a final health check. */
class SetupViewModel(
    private val settingsRepository: SettingsRepository,
    private val contactUseCases: ContactUseCases,
    private val allowedAppRepository: AllowedAppRepository,
    private val setupStateRepository: SetupStateRepository,
    private val pinHasher: PinHasher,
    private val engine: EngineGateway,
    private val permissionGateway: PermissionGateway,
    private val roleGateway: RoleGateway,
    private val appLauncher: AppLauncher,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SetupUiState())
    val uiState: StateFlow<SetupUiState> = _uiState.asStateFlow()
    private val validator =
        SetupStepValidator(
            settingsRepository = settingsRepository,
            contactUseCases = contactUseCases,
            allowedAppRepository = allowedAppRepository,
            pinHasher = pinHasher,
            engine = engine,
        )

    init {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            val saved = setupStateRepository.state.first()
            val startStep = if (settings.setupCompleted) SetupStep.DONE else saved?.step ?: SetupStep.WELCOME
            _uiState.value =
                _uiState.value.copy(
                    step = startStep,
                    languageTag = settings.languageTag,
                    contacts = contactUseCases.contacts.first(),
                    allowedApps = allowedAppRepository.allowedApps.first(),
                    launchableApps = appLauncher.launchableApps(),
                    permissions = currentPermissions(),
                    isDefaultHome = roleGateway.isDefaultHome(),
                    emergencyNumber = settings.emergencyNumber,
                    observerUrl = settings.observerUrl.orEmpty(),
                    completed = settings.setupCompleted,
                    loading = false,
                )
            if (startStep == SetupStep.VERIFY) {
                refreshHealth()
            }
        }
    }

    fun onIntent(intent: SetupIntent) {
        when (intent) {
            SetupIntent.Next -> next()
            SetupIntent.Back -> back()
            else -> handleEditIntent(intent)
        }
    }

    private fun handleEditIntent(intent: SetupIntent) {
        when (intent) {
            is SetupIntent.SelectLanguage,
            is SetupIntent.UpdatePin,
            is SetupIntent.UpdatePinConfirm,
            is SetupIntent.UpdateEmergencyNumber,
            is SetupIntent.UpdateObserverUrl,
            -> handleFieldIntent(intent)
            else -> handleActionIntent(intent)
        }
    }

    private fun handleFieldIntent(intent: SetupIntent) {
        when (intent) {
            is SetupIntent.SelectLanguage -> _uiState.value = _uiState.value.copy(languageTag = intent.tag, errorMessage = null)
            is SetupIntent.UpdatePin -> _uiState.value = _uiState.value.copy(pin = digitsOnly(intent.pin), errorMessage = null)
            is SetupIntent.UpdatePinConfirm ->
                _uiState.value = _uiState.value.copy(pinConfirm = digitsOnly(intent.pin), errorMessage = null)
            is SetupIntent.UpdateEmergencyNumber ->
                _uiState.value = _uiState.value.copy(emergencyNumber = intent.number, errorMessage = null)
            is SetupIntent.UpdateObserverUrl ->
                _uiState.value = _uiState.value.copy(observerUrl = intent.url, errorMessage = null)
            else -> Unit
        }
    }

    private fun handleActionIntent(intent: SetupIntent) {
        when (intent) {
            is SetupIntent.AddContact -> addContact(intent.contact)
            is SetupIntent.RemoveContact -> removeContact(intent.id)
            is SetupIntent.AddApp -> addApp(intent.app)
            is SetupIntent.RemoveApp -> removeApp(intent.packageName)
            SetupIntent.AcknowledgeDegraded ->
                _uiState.value = _uiState.value.copy(degradedAcknowledged = !_uiState.value.degradedAcknowledged)
            is SetupIntent.FixPermission -> {
                permissionGateway.openSettings(intent.permission)
                _uiState.value = _uiState.value.copy(permissions = currentPermissions())
            }
            SetupIntent.RefreshPermissions -> _uiState.value = _uiState.value.copy(permissions = currentPermissions())
            SetupIntent.RefreshHealth -> viewModelScope.launch { refreshHealth() }
            SetupIntent.RequestDefaultHome -> {
                roleGateway.requestDefaultHome()
                _uiState.value = _uiState.value.copy(isDefaultHome = roleGateway.isDefaultHome())
            }
            SetupIntent.ConfirmExit -> _uiState.value = _uiState.value.copy(showExitConfirmation = false, completed = true)
            SetupIntent.CancelExit -> _uiState.value = _uiState.value.copy(showExitConfirmation = false)
            else -> Unit
        }
    }

    private fun next() {
        val state = _uiState.value
        viewModelScope.launch {
            val error =
                validator.validateAndPersist(state) { health ->
                    _uiState.value = _uiState.value.copy(health = health)
                }
            if (error != null) {
                _uiState.value = _uiState.value.copy(errorMessage = error)
            } else {
                val nextStep = SetupFlow.next(state.step) ?: state.step
                _uiState.value = _uiState.value.copy(step = nextStep, errorMessage = null, degradedAcknowledged = false)
                setupStateRepository.set(
                    SetupState(
                        step = nextStep,
                        completedSteps = SetupStep.entries.take(nextStep.ordinal).toSet(),
                    ),
                )
                if (nextStep == SetupStep.VERIFY) {
                    refreshHealth()
                }
                if (nextStep == SetupStep.DONE) {
                    finish()
                }
            }
        }
    }

    private fun back() {
        val state = _uiState.value
        val previous = SetupFlow.previous(state.step)
        if (previous == null) {
            _uiState.value = state.copy(showExitConfirmation = true)
        } else {
            _uiState.value = state.copy(step = previous, errorMessage = null, degradedAcknowledged = false)
            viewModelScope.launch {
                setupStateRepository.set(
                    SetupState(
                        step = previous,
                        completedSteps = SetupStep.entries.take(previous.ordinal).toSet(),
                    ),
                )
            }
        }
    }

    private suspend fun refreshHealth() {
        val snapshot = validator.refreshHealth()
        _uiState.value = _uiState.value.copy(health = validator.toHomeUiState(snapshot))
    }

    private fun finish() {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(setupCompleted = true) }
            setupStateRepository.set(null)
            _uiState.value = _uiState.value.copy(completed = true)
        }
    }

    private fun addContact(contact: Contact) {
        val current = _uiState.value.contacts
        val others = current.filterNot { it.id == contact.id }
        val errors =
            buildList {
                if (others.size >= SetupValidator.MAX_FAVOURITES) {
                    add("At most ${SetupValidator.MAX_FAVOURITES} favourite contacts are allowed")
                }
                if (contact.isEmergency && others.any { it.isEmergency }) {
                    add("Only one emergency contact is allowed")
                }
                addAll(SetupValidator.validateContact(contact).errors)
            }
        _uiState.value =
            if (errors.isEmpty()) {
                _uiState.value.copy(contacts = others + contact, errorMessage = null)
            } else {
                _uiState.value.copy(errorMessage = errors.joinToString("\n"))
            }
    }

    private fun removeContact(id: String) {
        _uiState.value =
            _uiState.value.copy(
                contacts = _uiState.value.contacts.filterNot { it.id == id },
                errorMessage = null,
            )
    }

    private fun addApp(app: AllowedApp) {
        val current = _uiState.value.allowedApps
        val proposed = current + app.copy(order = current.size)
        val validation = SetupValidator.validateAllowedApps(proposed)
        _uiState.value =
            if (validation.isValid) {
                _uiState.value.copy(allowedApps = proposed, errorMessage = null)
            } else {
                _uiState.value.copy(errorMessage = validation.errors.joinToString("\n"))
            }
    }

    private fun removeApp(packageName: String) {
        _uiState.value =
            _uiState.value.copy(
                allowedApps = _uiState.value.allowedApps.filterNot { it.packageName == packageName },
                errorMessage = null,
            )
    }

    private fun currentPermissions(): List<PermissionCheckItem> =
        AppPermission.entries.map { permission ->
            PermissionCheckItem(permission = permission, granted = permissionGateway.isGranted(permission))
        }

    private fun digitsOnly(value: String): String = value.filter { it.isDigit() }.take(6)

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    SetupViewModel(
                        settingsRepository = container.settingsRepository,
                        contactUseCases = container.contactUseCases,
                        allowedAppRepository = container.allowedAppRepository,
                        setupStateRepository = container.setupStateRepository,
                        pinHasher = Pbkdf2PinHasher(),
                        engine = container.engineGateway,
                        permissionGateway = container.permissionGateway,
                        roleGateway = container.roleGateway,
                        appLauncher = container.appLauncher,
                    )
                }
            }
    }
}
