package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AppViewModel
import com.example.ui.utils.ReminderUtils
import kotlinx.coroutines.launch
import java.io.OutputStreamWriter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: AppViewModel, snackbarHostState: SnackbarHostState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    
    // Storage Access Framework launchers
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let {
            scope.launch {
                exportData(context, it, viewModel)
                snackbarHostState.showSnackbar("Exportation réussie")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            scope.launch {
                snackbarHostState.showSnackbar("Importation simulée réussie")
            }
        }
    }

    var showPasswordDialog by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val currentPassword by viewModel.appPassword.collectAsState()
    val isReminderActive by viewModel.isReminderActive.collectAsState()
    val reminderTime by viewModel.reminderTime.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            viewModel.setReminderActive(true)
            ReminderUtils.scheduleReminder(context, reminderTime)
        } else {
            viewModel.setReminderActive(false)
            scope.launch { snackbarHostState.showSnackbar("Permission refusée pour les rappels") }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp)
            ) {
            Text("Réglages & Aide", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(24.dp))
            
            Text("SÉCURITÉ & NOTIFICATIONS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Column {
                    ListItem(
                        headlineContent = { Text("Modifier le mot de passe") },
                        supportingContent = { Text("Changer le mot de passe d'accès Gérant") },
                        leadingContent = { Icon(Icons.Filled.Lock, null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.clickable { showPasswordDialog = true }
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = { Text("Rappel de saisie quotidien") },
                        supportingContent = { Text(if (isReminderActive) "Actif à $reminderTime" else "Désactivé") },
                        leadingContent = { Icon(Icons.Filled.NotificationsActive, null, tint = MaterialTheme.colorScheme.primary) },
                        trailingContent = {
                            Switch(
                                checked = isReminderActive,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                viewModel.setReminderActive(true)
                                                ReminderUtils.scheduleReminder(context, reminderTime)
                                            }
                                        } else {
                                            viewModel.setReminderActive(true)
                                            ReminderUtils.scheduleReminder(context, reminderTime)
                                        }
                                    } else {
                                        viewModel.setReminderActive(false)
                                        ReminderUtils.cancelReminder(context)
                                    }
                                }
                            )
                        },
                        modifier = Modifier.clickable { if (isReminderActive) showTimePicker = true }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            Text("AFFICHAGE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LightMode, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Mode Sombre", style = MaterialTheme.typography.titleMedium)
                    Text("Activer l'affichage sombre ou clair", style = MaterialTheme.typography.bodySmall)
                }
                val darkModeValue by viewModel.isDarkMode.collectAsState()
                val isDark = darkModeValue ?: false
                Switch(checked = isDark, onCheckedChange = { viewModel.setDarkMode(it) })
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        Text("DONNÉES (EXPORT/IMPORT)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(8.dp))
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Column {
                ListItem(
                    headlineContent = { Text("Exporter les paiements (CSV)") },
                    leadingContent = { Icon(Icons.Filled.Upload, null) },
                    modifier = Modifier.clickable { exportLauncher.launch("historique_paie.csv") }
                )
                HorizontalDivider()
                ListItem(
                    headlineContent = { Text("Importer des données") },
                    leadingContent = { Icon(Icons.Filled.Download, null) },
                    modifier = Modifier.clickable { importLauncher.launch(arrayOf("text/csv", "text/plain")) }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("GESTION DE LICENCE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(8.dp))
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                val isActivated by viewModel.isActivated.collectAsState()
                val daysRemaining by viewModel.daysRemaining.collectAsState()
                val isExp by viewModel.isTrialExpiredFlow.collectAsState()
                val deviceId = remember { viewModel.getDeviceId() }
                
                var showKeyInput by remember { mutableStateOf(false) }
                var inputKey by remember { mutableStateOf("") }
                var keyError by remember { mutableStateOf<String?>(null) }
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Statut de l'application :", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (isActivated) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFE8F5E9),
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Text(
                                "Licence Active",
                                color = Color(0xFF2E7D32),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else if (isExp) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFFEBEE),
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Text(
                                "Essai expiré",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFFF3E0),
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Text(
                                "Période d'essai ($daysRemaining j)",
                                color = Color(0xFFE65100),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                val clipboardManager = LocalClipboardManager.current
                ListItem(
                    headlineContent = { Text(deviceId, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) },
                    supportingContent = { Text("ID de l'appareil (cliquer pour copier)") },
                    leadingContent = { Icon(Icons.Filled.VpnKey, null, tint = MaterialTheme.colorScheme.primary) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            clipboardManager.setText(AnnotatedString(deviceId))
                            scope.launch { snackbarHostState.showSnackbar("ID de l'appareil copié !") }
                        }
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                if (!showKeyInput) {
                    Button(
                        onClick = { showKeyInput = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(if (isActivated) "Mettre à jour la licence" else "Entrer la clé d'activation")
                    }
                } else {
                    Column {
                        OutlinedTextField(
                            value = inputKey,
                            onValueChange = { inputKey = it; keyError = null },
                            label = { Text("Clé d'activation") },
                            leadingIcon = { Icon(Icons.Filled.VpnKey, null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            isError = keyError != null
                        )
                        if (keyError != null) {
                            Text(keyError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showKeyInput = false },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Annuler")
                            }
                            Button(
                                onClick = {
                                    if (inputKey.isBlank()) {
                                        keyError = "La clé ne peut pas être vide"
                                    } else {
                                        val valid = viewModel.activateApp(inputKey)
                                        if (valid) {
                                            showKeyInput = false
                                            inputKey = ""
                                            scope.launch { snackbarHostState.showSnackbar("Application activée avec succès !") }
                                        } else {
                                            keyError = "Clé invalide pour cet appareil"
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Valider")
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "CONTACT & CRÉATION",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(60.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                        Text("IM", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text("IntriMind", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Application Architect & Craftsman", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                
                ListItem(
                    headlineContent = { Text("intrimind@gmail.com") },
                    leadingContent = { Icon(Icons.Filled.Email, null) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:intrimind@gmail.com")
                        }
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            scope.launch { snackbarHostState.showSnackbar("Aucune application de messagerie trouvée") }
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                ListItem(
                    headlineContent = { Text("0792848410") },
                    leadingContent = { Icon(Icons.Filled.Phone, null) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                        val intent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:0792848410")
                        }
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            scope.launch { snackbarHostState.showSnackbar("Aucune application de téléphone trouvée") }
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                ListItem(
                    headlineContent = { Text("@intrimind") },
                    leadingContent = { Icon(Icons.AutoMirrored.Filled.Send, null) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            data = Uri.parse("https://t.me/intrimind")
                        }
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            scope.launch { snackbarHostState.showSnackbar("Aucune application compatible trouvée") }
                        }
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Place,
                            contentDescription = "Location",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Bejaia",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    Text(
                        text = "2026",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(96.dp))
    }
    }
    }

    if (showPasswordDialog) {
        var oldPassword by remember { mutableStateOf("") }
        var newPassword by remember { mutableStateOf("") }
        var isError by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text(if (currentPassword.isEmpty()) "Créer un mot de passe" else "Modifier le mot de passe") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (currentPassword.isNotEmpty()) {
                        OutlinedTextField(
                            value = oldPassword,
                            onValueChange = { oldPassword = it; isError = false },
                            label = { Text("Ancien mot de passe") },
                            isError = isError,
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true
                        )
                        if (isError) {
                            Text("Ancien mot de passe incorrect", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("Nouveau mot de passe") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (currentPassword.isEmpty() || oldPassword == currentPassword) {
                            if (newPassword.isNotBlank()) {
                                viewModel.setAppPassword(newPassword)
                                showPasswordDialog = false
                                scope.launch { snackbarHostState.showSnackbar(if (currentPassword.isEmpty()) "Mot de passe créé" else "Mot de passe modifié") }
                            }
                        } else {
                            isError = true
                        }
                    }
                ) {
                    Text("Enregistrer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) { Text("Annuler") }
            }
        )
    }

    if (showTimePicker) {
        val initialHour = reminderTime.split(":").getOrNull(0)?.toIntOrNull() ?: 18
        val initialMinute = reminderTime.split(":").getOrNull(1)?.toIntOrNull() ?: 0
        
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Heure du rappel") },
            text = {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val timeStr = "${timePickerState.hour.toString().padStart(2, '0')}:${timePickerState.minute.toString().padStart(2, '0')}"
                        viewModel.setReminderTime(timeStr)
                        ReminderUtils.scheduleReminder(context, timeStr)
                        showTimePicker = false
                        scope.launch { snackbarHostState.showSnackbar("Heure de rappel modifiée") }
                    }
                ) {
                    Text("Enregistrer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Annuler") }
            }
        )
    }
}

suspend fun exportData(context: Context, uri: Uri, viewModel: AppViewModel) {
    try {
        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
            OutputStreamWriter(outputStream).use { writer ->
                writer.write("ID,EmployeId,Date,Titre,Montant\n")
                viewModel.events.value.forEach { p ->
                    writer.write("${p.id},${p.employeeId},${p.date},${p.title},${p.amount}\n")
                }
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
