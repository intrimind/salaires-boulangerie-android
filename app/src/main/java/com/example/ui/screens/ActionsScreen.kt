package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Employee
import com.example.data.PaymentType
import com.example.data.PayrollEvent
import com.example.ui.AppViewModel
import com.example.ui.utils.FormatUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionsScreen(viewModel: AppViewModel, snackbarHostState: SnackbarHostState) {
    val employees by viewModel.employees.collectAsState()
    var selectedEmployee by remember { mutableStateOf<Employee?>(null) }
    
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        if (selectedEmployee == null) {
            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                if (employees.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Aucun employé.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        items(employees) { employee ->
                            ListItem(
                                modifier = Modifier.clickable { selectedEmployee = employee },
                                headlineContent = { Text(employee.name) },
                                supportingContent = { Text(employee.role) },
                                trailingContent = { Icon(Icons.Filled.ChevronRight, null) }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        } else {
            selectedEmployee?.let { employee ->
                ActionGeneratorScreen(
                    employee = employee,
                    viewModel = viewModel,
                    onBack = { selectedEmployee = null },
                    snackbarHostState = snackbarHostState,
                    paddingValues = padding
                )
            }
        }
    }
}

@Composable
fun ActionGeneratorScreen(
    employee: Employee,
    viewModel: AppViewModel,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    paddingValues: PaddingValues
) {
    val todayDateStr = SimpleDateFormat("dd MMMM yyyy", Locale.FRENCH).format(Date())
    val scope = rememberCoroutineScope()
    
    val allEvents by viewModel.events.collectAsState()
    val employeeEvents = allEvents.filter { it.employeeId == employee.id }.sortedByDescending { it.date }

    var showAvanceDialog by remember { mutableStateOf(false) }
    var showPrimeDialog by remember { mutableStateOf(false) }
    var eventToDelete by remember { mutableStateOf<PayrollEvent?>(null) }
    
    val dailyRate = when (employee.paymentType) {
        PaymentType.MONTHLY -> employee.baseSalary / 30.0
        PaymentType.WEEKLY -> employee.baseSalary / 6.0 // assuming 6 days a week
        PaymentType.DAILY -> employee.baseSalary
        PaymentType.HOURLY -> employee.baseSalary * 8.0 // assuming 8h/day
    }

    Column(modifier = Modifier.padding(paddingValues).fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Retour") }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(employee.name, style = MaterialTheme.typography.titleLarge)
                Text("Rôle : ${employee.role}", style = MaterialTheme.typography.bodyMedium)
                Text("Date : $todayDateStr", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        Text("Ajouter une action rapide :", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        
        // Actions Buttons
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val event = PayrollEvent(
                        employeeId = employee.id,
                        date = System.currentTimeMillis(),
                        title = "Absence (1 Jour)",
                        amount = -dailyRate
                    )
                    viewModel.addEvent(event)
                    scope.launch { snackbarHostState.showSnackbar("Absence enregistrée") }
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Text("Absence")
            }
            
            Button(
                onClick = { showAvanceDialog = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Text("Avance")
            }
            
            Button(
                onClick = { showPrimeDialog = true },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Text("Prime")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Historique des actions", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))

        if (employeeEvents.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aucune action récente.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(employeeEvents, key = { it.id }) { event ->
                    val dateStr = SimpleDateFormat("dd MMM, HH:mm", Locale.FRENCH).format(Date(event.date))
                    val amountColor = if (event.amount >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    val amountSign = if (event.amount >= 0) "+" else ""
                    
                    ListItem(
                        headlineContent = { Text(event.title) },
                        supportingContent = { Text(dateStr) },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("$amountSign${FormatUtils.formatCurrency(event.amount)}", color = amountColor, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { eventToDelete = event }) {
                                    Icon(Icons.Filled.Delete, "Supprimer", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    if (showAvanceDialog) {
        AmountInputDialog(
            title = "Saisir une Avance",
            onDismiss = { showAvanceDialog = false },
            onConfirm = { amount ->
                val event = PayrollEvent(
                    employeeId = employee.id,
                    date = System.currentTimeMillis(),
                    title = "Avance",
                    amount = -amount
                )
                viewModel.addEvent(event)
                scope.launch { snackbarHostState.showSnackbar("Avance enregistrée") }
            }
        )
    }

    if (eventToDelete != null) {
        AlertDialog(
            onDismissRequest = { eventToDelete = null },
            title = { Text("Supprimer l'action") },
            text = { Text("Êtes-vous sûr de vouloir supprimer cette action ?") },
            confirmButton = {
                TextButton(onClick = {
                    eventToDelete?.let { viewModel.deleteEvent(it) }
                    eventToDelete = null
                }) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { eventToDelete = null }) { Text("Annuler") }
            }
        )
    }

    if (showPrimeDialog) {
        AmountInputDialog(
            title = "Saisir une Prime",
            onDismiss = { showPrimeDialog = false },
            onConfirm = { amount ->
                val event = PayrollEvent(
                    employeeId = employee.id,
                    date = System.currentTimeMillis(),
                    title = "Prime",
                    amount = amount
                )
                viewModel.addEvent(event)
                scope.launch { snackbarHostState.showSnackbar("Prime enregistrée") }
            }
        )
    }
}

@Composable
fun AmountInputDialog(title: String, onDismiss: () -> Unit, onConfirm: (Double) -> Unit) {
    var amountText by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Montant") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amount = amountText.replace(" ", "").replace(",", ".").toDoubleOrNull() ?: 0.0
                    if (amount > 0) {
                        onConfirm(amount)
                        onDismiss()
                    }
                }
            ) {
                Text("Valider")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}
