package com.example.ca3_72484

/**
 * Data class representing a Customer document in firebase Firestore.
 * Default values ar required by Firestore for automatic deserialization.
 *  */
data class Customer(
    val id: Int = 0,
    val name: String = "",
    val location: String = "",
    val balance: Double = 0.0
)

/**
 * Validation utility for customer balance input.
 * Ensures the input is both numeric and strictly positive (>0)
 */
object BalanceValidator {
    //Return true if [BalanceInput] parses to a valid Double greater than 0.0.
    fun isValidBalance(balanceInput: String): Boolean{
        val parsed = balanceInput.trim().toDoubleOrNull() ?: return false
        return !parsed.isNaN() && !parsed.isInfinite() && parsed > 0.0
      }
}