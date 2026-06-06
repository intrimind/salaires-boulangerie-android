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

    private fun ensureTimeIntegrity() {
        val lastSeenTime = sharedPrefs.getLong("last_seen_time", 0L)
        val currentTime = System.currentTimeMillis()
        
        // 1 heure de tolérance pour les ajustements de fuseau horaire
        val toleranceMs = 60L * 60L * 1000L 
        
        if (lastSeenTime > 0 && currentTime < (lastSeenTime - toleranceMs)) {
            // L'horloge a été reculée ! (Time tampered)
            sharedPrefs.edit().putBoolean("trial_tampered", true).apply()
        }
        
        // Met à jour la dernière heure vue si elle avance normalement
        if (currentTime > lastSeenTime) {
            sharedPrefs.edit().putLong("last_seen_time", currentTime).apply()
        }
    }

    fun getDaysRemaining(): Long {
        if (isActivated.value) return 7L
        ensureTimeIntegrity()
        
        val isTampered = sharedPrefs.getBoolean("trial_tampered", false)
        if (isTampered) return 0L // Pénalité : période d'essai expirée
        
        val installTime = getInstallDate()
        val elapsedMs = System.currentTimeMillis() - installTime
        val msIn7Days = 7L * 24L * 60L * 60L * 1000L
        val remainingMs = msIn7Days - elapsedMs
        return (remainingMs / (24L * 60L * 60L * 1000L)).coerceAtLeast(0L)
    }

    fun isTrialExpired(): Boolean {
        if (isActivated.value) return false
        ensureTimeIntegrity()
        
        val isTampered = sharedPrefs.getBoolean("trial_tampered", false)
        if (isTampered) return true // Expiré si triche détectée
        
        val installTime = getInstallDate()
        val elapsedMs = System.currentTimeMillis() - installTime
        val msIn7Days = 7L * 24L * 60L * 60L * 1000L
        return elapsedMs > msIn7Days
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
