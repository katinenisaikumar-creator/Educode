package com.example

import com.example.util.AttendanceMath
import com.example.util.SimpleDate
import com.example.util.StudentCodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
