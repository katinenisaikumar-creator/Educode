package com.example.util

import kotlin.random.Random

object StudentCodeGenerator {

    private val blockedExactCodes = setOf(
        "0000000", "1111111", "2222222", "3333333", "4444444",
        "5555555", "6666666", "7777777", "8888888", "9999999",
        "1234567", "2345678", "3456789", "7654321", "8765432", "9876543",
        "0123456", "6543210", "1212121", "1231231", "1122334"
    )

    fun generateUniqueCode(existingCodes: Set<String>): String {
        repeat(500) {
            val candidate = Random.nextInt(1_000_000, 10_000_000).toString()
            if (isValidCode(candidate) && candidate !in existingCodes) {
                return candidate
            }
        }
        // Fallback deterministic safe search
        var num = 1047293
        while (num <= 9_999_999) {
            val s = num.toString()
            if (isValidCode(s) && s !in existingCodes) return s
            num += 17
        }
        return "4827193"
    }

    fun isValidCode(code: String): Boolean {
        if (code.length != 7 || !code.all { it.isDigit() }) return false
        if (code in blockedExactCodes) return false

        // Block all identical digits or too few unique digits (<= 2)
        if (code.toSet().size <= 2) return false

        // Block 4+ consecutive identical digits
        var repeatRun = 1
        var ascRun = 1
        var descRun = 1
        for (i in 1 until code.length) {
            val prev = code[i - 1].digitToInt()
            val curr = code[i].digitToInt()
            repeatRun = if (curr == prev) repeatRun + 1 else 1
            ascRun = if (curr == prev + 1) ascRun + 1 else 1
            descRun = if (curr == prev - 1) descRun + 1 else 1
            if (repeatRun >= 4 || ascRun >= 5 || descRun >= 5) return false
        }
        return true
    }

    fun formatCode(code: String): String {
        val clean = code.filter { it.isDigit() }
        return if (clean.length == 7) "${clean.substring(0, 3)} ${clean.substring(3)}" else code
    }
}
