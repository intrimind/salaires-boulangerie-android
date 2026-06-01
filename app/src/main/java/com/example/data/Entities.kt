package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

enum class PaymentType {
    HOURLY, DAILY, WEEKLY, MONTHLY
}

@Entity(tableName = "employees")
data class Employee(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String,
    val baseSalary: Double,
    val paymentType: PaymentType
) : Serializable

@Entity(tableName = "payroll_events")
data class PayrollEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeId: Long,
    val date: Long,
    val title: String,
    val amount: Double
) : Serializable
