package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Employee
import com.example.data.PaymentType
import com.example.data.PayrollEvent
import com.example.ui.AppViewModel
import com.example.ui.utils.FormatUtils
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaieScreen(viewModel: AppViewModel, snackbarHostState: SnackbarHostState) {
    val employees by viewModel.employees.collectAsState()
    val events by viewModel.events.collectAsState()
    var showClearConfirm by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        if (employees.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Aucun employé.", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                val totalPayroll = employees.sumOf { emp ->
                    val base = when (emp.paymentType) {
                        PaymentType.MONTHLY -> emp.baseSalary
                        PaymentType.WEEKLY -> emp.baseSalary
                        else -> 0.0
                    }
                    val evts = events.filter { it.employeeId == emp.id }.sumOf { it.amount }
                    base + evts
                }
                
                Card(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Total des salaires à payer", style = MaterialTheme.typography.labelLarge)
                        Text(FormatUtils.formatCurrency(totalPayroll), style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onTertiaryContainer, fontWeight = FontWeight.Bold)
                        
                        if (events.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = { showClearConfirm = true }) {
                                Text("Clôturer le mois et Réinitialiser", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    items(employees, key = { it.id }) { employee ->
                        val employeeEvents = events.filter { it.employeeId == employee.id }
                        PaieCard(employee, employeeEvents)
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            icon = { Icon(Icons.Filled.Warning, "Attention") },
            title = { Text("Réinitialiser") },
            text = { Text("Voulez-vous clôturer et effacer toutes les les données saisies (absences, avances, etc.) ? Cette action est irréversible.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearHistory()
                    showClearConfirm = false
                }) {
                    Text("Oui, Réinitialiser", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}

@Composable
fun PaieCard(employee: Employee, events: List<PayrollEvent>) {
    var expanded by remember { mutableStateOf(false) }
    
    val baseAmount = when (employee.paymentType) {
        PaymentType.MONTHLY -> employee.baseSalary
        PaymentType.WEEKLY -> employee.baseSalary
        else -> 0.0
    }
    val eventsTotal = events.sumOf { it.amount }
    val netToPay = baseAmount + eventsTotal

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(employee.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(employee.role, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text("Net à payer", style = MaterialTheme.typography.labelSmall)
                    Text(FormatUtils.formatCurrency(netToPay), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                
                Spacer(modifier = Modifier.width(8.dp))
                Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
            }
            
            // Details
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    HorizontalDivider(modifier = Modifier.padding(bottom = 8.dp))
                    
                    if (employee.paymentType == PaymentType.MONTHLY || employee.paymentType == PaymentType.WEEKLY) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = if (employee.paymentType == PaymentType.MONTHLY) "Salaire de base mensuel:" else "Salaire de base hebdomadaire:",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(FormatUtils.formatCurrency(baseAmount))
                        }
                    } else {
                        Text("Employé payé à l'heure/au jour.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (events.isEmpty()) {
                        Text("Aucune action enregistrée.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        events.forEach { event ->
                            val dateStr = SimpleDateFormat("dd MMM", Locale.FRENCH).format(Date(event.date))
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("$dateStr - ${event.title}", style = MaterialTheme.typography.bodySmall)
                                
                                val amountColor = if (event.amount >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                val sign = if (event.amount >= 0) "+" else ""
                                Text("$sign${FormatUtils.formatCurrency(event.amount)}", style = MaterialTheme.typography.bodySmall, color = amountColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}
