package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Employee
import com.example.data.PaymentType
import com.example.ui.AppViewModel
import com.example.ui.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployesScreen(viewModel: AppViewModel, snackbarHostState: SnackbarHostState) {
    val employees by viewModel.employees.collectAsState()
    var showDialog by remember { mutableStateOf(false) }
    var employeeToEdit by remember { mutableStateOf<Employee?>(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { employeeToEdit = null; showDialog = true }) {
                Icon(Icons.Filled.Add, "Ajouter un employé")
            }
        }
    ) { padding ->
        if (employees.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Aucun employé. Ajoutez-en un pour commencer.", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
                items(employees, key = { it.id }) { employee ->
                    EmployeeCard(
                        employee = employee, 
                        viewModel = viewModel, 
                        snackbarHostState = snackbarHostState,
                        onEdit = { employeeToEdit = employee; showDialog = true }
                    )
                }
            }
        }
    }

    if (showDialog) {
        EmployeeDialog(
            initialEmployee = employeeToEdit,
            onDismiss = { showDialog = false },
            onSave = { employee ->
                if (employee.id == 0L) {
                    viewModel.addEmployee(employee)
                } else {
                    viewModel.updateEmployee(employee)
                }
            }
        )
    }
}

@Composable
fun EmployeeCard(employee: Employee, viewModel: AppViewModel, snackbarHostState: SnackbarHostState, onEdit: () -> Unit) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(employee.name, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Work, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(employee.role, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    val amountFormatted = FormatUtils.formatCurrency(employee.baseSalary)
                    val per = when (employee.paymentType) {
                        PaymentType.HOURLY -> "/ heure"
                        PaymentType.DAILY -> "/ jour"
                        PaymentType.WEEKLY -> "/ sem"
                        PaymentType.MONTHLY -> "/ mois"
                    }
                    Text("$amountFormatted $per", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Modifier", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Supprimer", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Supprimer l'employé") },
            text = { Text("Êtes-vous sûr de vouloir supprimer ${employee.name} ? Cette action est irréversible.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteEmployee(employee)
                    showDeleteConfirm = false
                }) {
                    Text("Oui, supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}

@Composable
fun EmployeeDialog(initialEmployee: Employee?, onDismiss: () -> Unit, onSave: (Employee) -> Unit) {
    var name by remember { mutableStateOf(initialEmployee?.name ?: "") }
    var role by remember { mutableStateOf(initialEmployee?.role ?: "") }
    var salary by remember { mutableStateOf(if (initialEmployee != null) initialEmployee.baseSalary.toLong().toString() else "") }
    var selectedPaymentType by remember { mutableStateOf(initialEmployee?.paymentType ?: PaymentType.MONTHLY) }
    var paymentExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialEmployee == null) "Nouvel Employé" else "Modifier Employé") },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nom complet") },
                    leadingIcon = { Icon(Icons.Filled.Person, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("Rôle (ex: Boulanger, Caisse)") },
                    leadingIcon = { Icon(Icons.Filled.Work, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = salary,
                    onValueChange = { salary = it },
                    label = { Text("Salaire de base") },
                    leadingIcon = { Icon(Icons.Filled.MonetizationOn, null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Type de paiement dropdown
                Box(Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { paymentExpanded = true }
                    ) {
                        Text(
                            when(selectedPaymentType) {
                                PaymentType.HOURLY -> "Payé à l'heure"
                                PaymentType.DAILY -> "Payé au jour"
                                PaymentType.WEEKLY -> "Payé à la semaine"
                                PaymentType.MONTHLY -> "Payé au mois"
                            }
                        )
                    }
                    DropdownMenu(
                        expanded = paymentExpanded,
                        onDismissRequest = { paymentExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Payé à l'heure") },
                            onClick = {
                                selectedPaymentType = PaymentType.HOURLY
                                paymentExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Payé au jour") },
                            onClick = {
                                selectedPaymentType = PaymentType.DAILY
                                paymentExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Payé à la semaine") },
                            onClick = {
                                selectedPaymentType = PaymentType.WEEKLY
                                paymentExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Payé au mois") },
                            onClick = {
                                selectedPaymentType = PaymentType.MONTHLY
                                paymentExpanded = false
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val salaryParsed = FormatUtils.parseCurrency(salary)
                    if (name.isNotBlank() && role.isNotBlank() && salaryParsed > 0.0) {
                        onSave(Employee(
                            id = initialEmployee?.id ?: 0L,
                            name = name, 
                            role = role, 
                            baseSalary = salaryParsed, 
                            paymentType = selectedPaymentType
                        ))
                        onDismiss()
                    }
                }
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}
