package com.example

import com.example.ui.components.PasswordValidator
import com.example.ui.theme.ClassroomPalette
import com.example.util.AttendanceMath
import com.example.util.OtpVerificationManager
import com.example.util.OtpVerifyResult
import com.example.util.SimpleDate
import com.example.util.StudentCodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentLogicTest {

    @Test
    fun studentCodeGeneratorBlocksEasyAndRepeatedCodes() {
        assertFalse(StudentCodeGenerator.isValidCode("1234567"))
        assertFalse(StudentCodeGenerator.isValidCode("7654321"))
        assertFalse(StudentCodeGenerator.isValidCode("1111111"))
        assertFalse(StudentCodeGenerator.isValidCode("1212121"))

        val existing = setOf("4827193", "9104825")
        val generated = StudentCodeGenerator.generateUniqueCode(existing)
        assertEquals(7, generated.length)
        assertTrue(generated.all { it.isDigit() })
        assertFalse(generated in existing)
        assertTrue(StudentCodeGenerator.isValidCode(generated))
        assertEquals(8, StudentCodeGenerator.formatCode(generated).length)
    }

    @Test
    fun attendance75PercentCalculatorIsAccurate() {
        // 60/100 = 60%, need 60 more => 120/160 = 75%
        assertEquals(60, AttendanceMath.classesNeededFor75(60, 100))
        // 15/20 = 75%, can miss 0
        assertEquals(0, AttendanceMath.classesCanMissSafely(15, 20))
        // 18/20 = 90%, can miss 4 => 18/24 = 75%
        assertEquals(4, AttendanceMath.classesCanMissSafely(18, 20))
    }

    @Test
    fun threeDayEditLockAndAutoHolidaysWork() {
        val today = SimpleDate(2026, 12, 21)
        assertTrue(AttendanceMath.canEditDate("2026-12-18", today)) // 18th editable until 21st
        assertFalse(AttendanceMath.canEditDate("2026-12-17", today)) // 17th locked on 21st
        assertFalse(AttendanceMath.canEditDate("2026-12-22", today)) // future locked

        // Sunday Dec 20, 2026
        assertTrue(SimpleDate(2026, 12, 20).isSunday())
        assertTrue(SimpleDate(2026, 12, 20).isAutoLockedHoliday())

        // 2nd Saturday Dec 12, 2026
        assertTrue(SimpleDate(2026, 12, 12).isSecondSaturday())
        assertTrue(SimpleDate(2026, 12, 12).isAutoLockedHoliday())

        // 1st Saturday Dec 5, 2026 is NOT 2nd Saturday
        assertFalse(SimpleDate(2026, 12, 5).isSecondSaturday())
    }

    @Test
    fun passwordStrengthRulesAreEnforced() {
        val weak = PasswordValidator.evaluate("abc123")
        assertFalse(weak.isStrong)
        assertNotNull(weak.validationError())

        val noSymbol = PasswordValidator.evaluate("Student123")
        assertFalse(noSymbol.isStrong)
        assertNotNull(noSymbol.validationError())

        val strong = PasswordValidator.evaluate("Student@2026")
        assertTrue(strong.isStrong)
        assertEquals("Strong", strong.label)
        assertNull(strong.validationError())
    }

    @Test
    fun classroomPaletteAssignsDistinctColors() {
        val assigned = mutableListOf<Long>()
        repeat(ClassroomPalette.colors.size) {
            val next = ClassroomPalette.pickNextUnused(assigned)
            assertFalse(next in assigned)
            assertNotEquals(next, ClassroomPalette.darkVariant(next))
            assigned.add(next)
        }
        assertEquals(ClassroomPalette.colors.size, assigned.distinct().size)
    }

    @Test
    fun simpleDateUtcRoundtripMatchesExactDay() {
        val samples = listOf(
            SimpleDate(2006, 1, 1),
            SimpleDate(2020, 2, 29),
            SimpleDate(2024, 6, 15),
            SimpleDate(2026, 12, 31)
        )
        samples.forEach { d ->
            val millis = d.toUtcMillis()
            val decoded = SimpleDate.fromUtcMillis(millis)
            assertEquals(d, decoded)
            assertEquals(d.toIso(), decoded.toIso())
        }
    }

    @Test
    fun otpVerificationEnforcesAttemptsExpiryAndSingleUse() {
        val flowKey = "test_otp_flow"
        val t0 = 1_700_000_000_000L
        OtpVerificationManager.issueChallengeInternal(flowKey, "9876543210", "482913", t0)

        assertEquals(OtpVerifyResult.Invalid(4), OtpVerificationManager.verifyOtp(flowKey, "111111", t0 + 1000))
        assertEquals(OtpVerifyResult.Verified, OtpVerificationManager.verifyOtp(flowKey, "482913", t0 + 2000))
        // Single use: second verification fails as expired/consumed
        assertEquals(OtpVerifyResult.Expired, OtpVerificationManager.verifyOtp(flowKey, "482913", t0 + 3000))

        // Expiry check (> 5 min)
        OtpVerificationManager.issueChallengeInternal(flowKey, "9876543210", "902114", t0)
        assertEquals(OtpVerifyResult.Expired, OtpVerificationManager.verifyOtp(flowKey, "902114", t0 + 6 * 60 * 1000L))
    }

    @Test
    fun firebasePhoneFormattingNormalizesNumbersToE164() {
        assertEquals("+919876543210", OtpVerificationManager.formatE164Phone("9876543210"))
        assertEquals("+919876543210", OtpVerificationManager.formatE164Phone("+91 98765 43210"))
        assertEquals("+14155551234", OtpVerificationManager.formatE164Phone("+14155551234"))
        assertNull(OtpVerificationManager.formatE164Phone("12345"))
    }
}
