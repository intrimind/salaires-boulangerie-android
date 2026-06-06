package com.example.ui

import android.content.Context
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.data.Employee
import com.example.data.PayrollEvent
import com.example.ui.utils.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.util.UUID

private const val SECRET_SALT = "IntriMind_Secret_Salt_Boulangerie_Salaries_2026!"

class AppViewModel(
    private val repository: AppRepository,
    private val preferencesManager: PreferencesManager,
    private val context: Context
) : ViewModel() {

    private val sharedPrefs = context.getSharedPreferences("salaire_boulangerie_prefs", Context.MODE_PRIVATE)

    private val _isActivated = MutableStateFlow(sharedPrefs.getBoolean("is_activated", false))
    val isActivated: StateFlow<Boolean> = _isActivated.asStateFlow()

    private val _daysRemaining = MutableStateFlow(0L)
    val daysRemaining: StateFlow<Long> = _daysRemaining.asStateFlow()

    private val _isTrialExpired = MutableStateFlow(false)
    val isTrialExpiredFlow: StateFlow<Boolean> = _isTrialExpired.asStateFlow()

    init {
        getInstallDate()
        refreshLicenseState()
    }

    val isDarkMode: StateFlow<Boolean?> = preferencesManager.isDarkModeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null // null means system default
        )

    val appPassword: StateFlow<String> = preferencesManager.appPasswordFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val isReminderActive: StateFlow<Boolean> = preferencesManager.isReminderActiveFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val reminderTime: StateFlow<String> = preferencesManager.reminderTimeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "18:00")

    fun setDarkMode(isDark: Boolean) {
        viewModelScope.launch {
            preferencesManager.setDarkMode(isDark)
        }
    }

    fun setAppPassword(password: String) = viewModelScope.launch { preferencesManager.setAppPassword(password) }
    fun setReminderActive(isActive: Boolean) = viewModelScope.launch { preferencesManager.setReminderActive(isActive) }
    fun setReminderTime(time: String) = viewModelScope.launch { preferencesManager.setReminderTime(time) }

    val employees: StateFlow<List<Employee>> = repository.allEmployees
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val events: StateFlow<List<PayrollEvent>> = repository.allEvents
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addEmployee(employee: Employee) {
        viewModelScope.launch {
            repository.insertEmployee(employee)
        }
    }

    fun updateEmployee(employee: Employee) {
        viewModelScope.launch {
            repository.updateEmployee(employee)
        }
    }

    fun deleteEmployee(employee: Employee) {
        viewModelScope.launch {
            repository.deleteEmployee(employee)
        }
    }

    fun addEvent(event: PayrollEvent) {
        viewModelScope.launch {
            repository.insertEvent(event)
        }
    }

    fun deleteEvent(event: PayrollEvent) {
        viewModelScope.launch {
            repository.deleteEvent(event)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun getInstallDate(): Long {
        var date = sharedPrefs.getLong("install_date", 0L)
        if (date == 0L) {
            date = System.currentTimeMillis()
            sharedPrefs.edit().putLong("install_date", date).apply()
        }
        return date
    }

    fun getDaysRemaining(): Long {
        val installDate = getInstallDate()
        val diffMs = System.currentTimeMillis() - installDate
        val diffDays = diffMs / (1000 * 60 * 60 * 24)
        return maxOf(0L, 7L - diffDays)
    }

    fun isTrialExpired(): Boolean {
        val hasActiveTrial = getDaysRemaining() > 0L
        return !hasActiveTrial && !sharedPrefs.getBoolean("is_activated", false)
    }

    fun getDeviceId(): String {
        val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: ""
        val rawId = if (androidId.isNotEmpty()) androidId else {
            var localUuid = sharedPrefs.getString("device_uuid", null)
            if (localUuid == null) {
                localUuid = UUID.randomUUID().toString()
                sharedPrefs.edit().putString("device_uuid", localUuid).apply()
            }
            localUuid
        }
        
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest(rawId.toByteArray(Charsets.UTF_8))
            val hex = digest.joinToString("") { "%02X".format(it) }
            val p1 = hex.substring(0, 4)
            val p2 = hex.substring(4, 8)
            val p3 = hex.substring(8, 12)
            "IM-$p1-$p2-$p3"
        } catch (_: Exception) {
            "IM-0000-0000-0000"
        }
    }

    fun activateApp(key: String): Boolean {
        val cleanKey = key.trim().uppercase().replace("-", "").replace(" ", "")
        val keyPart = if (cleanKey.startsWith("LIC")) cleanKey.substring(3) else cleanKey
        val deviceId = getDeviceId()
        
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest((deviceId + SECRET_SALT).toByteArray(Charsets.UTF_8))
            val hex = digest.joinToString("") { "%02X".format(it) }
            
            val candidate1 = hex.substring(0, 12).uppercase()
            val candidate2 = hex.substring(0, 16).uppercase()
            val candidate3 = hex.uppercase()
            
            val isValid = keyPart == candidate1 || keyPart == candidate2 || keyPart == candidate3
            if (isValid) {
                sharedPrefs.edit().putBoolean("is_activated", true).apply()
                refreshLicenseState()
            }
            isValid
        } catch (_: Exception) {
            false
        }
    }

    fun refreshLicenseState() {
        _isActivated.value = sharedPrefs.getBoolean("is_activated", false)
        _daysRemaining.value = getDaysRemaining()
        _isTrialExpired.value = isTrialExpired()
    }
}
