package com.example.ca3_72484

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JUnit tests ensuring customer balance validation enforces
 * positive and numeric values only
 */
class BalanceValidatorTest {

    @Test
    fun validPositiveNumericBalance_returnsTrue(){
        assertTrue(BalanceValidator.isValidBalance("100.00"))
        assertTrue(BalanceValidator.isValidBalance("0.01"))
        assertTrue(BalanceValidator.isValidBalance("500"))
    }

    @Test
    fun validPositiveOrZeroBalance_returnsFalse(){
        assertFalse(BalanceValidator.isValidBalance("-50.00"))
        assertFalse(BalanceValidator.isValidBalance("-0.01"))
        assertFalse(BalanceValidator.isValidBalance("0"))
        assertFalse(BalanceValidator.isValidBalance("-0.00"))
    }

    @Test
    fun nonNumericBalance_returnsFalse(){
        assertFalse(BalanceValidator.isValidBalance("abs"))
        assertFalse(BalanceValidator.isValidBalance(""))
        assertFalse(BalanceValidator.isValidBalance("12.34.56"))
    }
}

