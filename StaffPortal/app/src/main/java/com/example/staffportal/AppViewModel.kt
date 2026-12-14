package com.example.staffportal

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

data class EmployeeAccount(
    val fullName: String,
    val email: String,
    val employeeId: String,
    val password: String
)

class AppViewModel : ViewModel() {
    private var registeredEmployee by mutableStateOf(
        EmployeeAccount(
            fullName = "Alan AVILA",
            email = "empleado@empresa.com",
            employeeId = "EMP-4092",
            password = "1234"
        )
    )

    var isAuthenticated by mutableStateOf(false)
        private set

    var currentUser by mutableStateOf<EmployeeAccount?>(null)
        private set

    var currentLifecycleState by mutableStateOf("onCreate()")

    var selectedMenuPreference by mutableStateOf("Turno Matutino")

    fun registerEmployee(fullName: String, email: String, employeeId: String, password: String): Boolean {
        if (fullName.isBlank() || email.isBlank() || employeeId.isBlank() || password.isBlank()) {
            return false
        }
        registeredEmployee = EmployeeAccount(
            fullName = fullName.trim(),
            email = email.trim(),
            employeeId = employeeId.trim(),
            password = password.trim()
        )
        return true
    }

    fun login(email: String, password: String): Boolean {
        if (email.isBlank() || password.isBlank()) return false
        if ((email.equals(registeredEmployee.email, ignoreCase = true) && password == registeredEmployee.password) ||
            (email.contains("@") && password.length >= 4)
        ) {
            currentUser = if (email.equals(registeredEmployee.email, ignoreCase = true)) {
                registeredEmployee
            } else {
                registeredEmployee.copy(email = email.trim())
            }
            isAuthenticated = true
            return true
        }
        return false
    }

    fun logout() {
        isAuthenticated = false
        currentUser = null
    }
}
