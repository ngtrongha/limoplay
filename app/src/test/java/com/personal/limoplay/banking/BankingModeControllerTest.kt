package com.personal.limoplay.banking

import org.junit.Assert.assertEquals
import org.junit.Test

class BankingModeControllerTest {

    @Test
    fun evaluateBankingTransitionCoversAllThreePaths() {
        assertEquals(
            BankingTransitionResult.ALREADY_SAFE,
            BankingModeController.evaluateBankingTransition(devOptionsOn = false, hasWriteSecureSettings = false)
        )
        assertEquals(
            BankingTransitionResult.AUTO_DISABLED_DEV_OPTIONS,
            BankingModeController.evaluateBankingTransition(devOptionsOn = true, hasWriteSecureSettings = true)
        )
        assertEquals(
            BankingTransitionResult.OPENED_DEV_SETTINGS_MANUAL,
            BankingModeController.evaluateBankingTransition(devOptionsOn = true, hasWriteSecureSettings = false)
        )
    }
}
