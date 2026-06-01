package com.example.data

import kotlinx.coroutines.flow.Flow

class AppRepository(private val employeeDao: EmployeeDao, private val eventDao: PayrollEventDao) {
    val allEmployees: Flow<List<Employee>> = employeeDao.getAllEmployees()
    val allEvents: Flow<List<PayrollEvent>> = eventDao.getAllEvents()

    suspend fun insertEmployee(employee: Employee) = employeeDao.insertEmployee(employee)
    suspend fun updateEmployee(employee: Employee) = employeeDao.updateEmployee(employee)
    suspend fun deleteEmployee(employee: Employee) = employeeDao.deleteEmployee(employee)

    suspend fun insertEvent(event: PayrollEvent) = eventDao.insertEvent(event)
    suspend fun deleteEvent(event: PayrollEvent) = eventDao.deleteEvent(event)
    suspend fun clearHistory() = eventDao.clearHistory()
}
