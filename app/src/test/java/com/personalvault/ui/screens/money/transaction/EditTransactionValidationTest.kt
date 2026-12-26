package com.personalvault.ui.screens.money.transaction

import com.personalvault.data.local.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditTransactionValidationTest {

    @Test
    fun validateTransactionInputs_mandatesNonBlankNameAcrossAllTransactionTypes() {
        listOf(
            TransactionType.EXPENSE,
            TransactionType.INCOME,
            TransactionType.TRANSFER
        ).forEach { type ->
            val blankResult = EditTransactionViewModel.validateTransactionInputs(
                transactionType = type,
                expression = "250",
                name = "",
                accountId = 1L,
                toAccountId = if (type == TransactionType.TRANSFER) 2L else null
            )
            assertFalse("Blank name must fail for $type", blankResult.isValid)
            assertEquals(EditTransactionViewModel.ERROR_MISSING_NAME, blankResult.errorMessage)

            val whitespaceResult = EditTransactionViewModel.validateTransactionInputs(
                transactionType = type,
                expression = "250",
                name = "   ",
                accountId = 1L,
                toAccountId = if (type == TransactionType.TRANSFER) 2L else null
            )
            assertFalse("Whitespace name must fail for $type", whitespaceResult.isValid)
            assertEquals(EditTransactionViewModel.ERROR_MISSING_NAME, whitespaceResult.errorMessage)

            val validResult = EditTransactionViewModel.validateTransactionInputs(
                transactionType = type,
                expression = "250",
                name = "Rent",
                accountId = 1L,
                toAccountId = if (type == TransactionType.TRANSFER) 2L else null
            )
            assertTrue("Non-blank name should succeed for $type", validResult.isValid)
            assertEquals(250.0, validResult.evaluatedAmount, 0.001)
        }
    }
}
