package com.example.util

import com.example.data.model.EducationEntity

enum class EducationStageStatus {
    ONGOING,
    COMPLETED,
    UPCOMING
}

data class EducationStageSpec(
    val level: String,
    val group: String, // "School", "Inter", "BTech", "Degree"
    val status: EducationStageStatus,
    val shortTitle: String,
    val stepOrder: Int
)

object EducationCatalog {

    const val END_DATE_ONGOING = "Ongoing"
    const val END_DATE_UPCOMING = "Upcoming"
    const val START_DATE_UPCOMING = "Upcoming"

    fun stageStatus(edu: EducationEntity): EducationStageStatus = when {
        edu.isOngoing -> EducationStageStatus.ONGOING
        edu.endDate.equals(END_DATE_UPCOMING, ignoreCase = true) -> EducationStageStatus.UPCOMING
        else -> EducationStageStatus.COMPLETED
    }

    fun isInterLevel(level: String): Boolean =
        level.startsWith("Inter", ignoreCase = true)

    fun isBtechLevel(level: String): Boolean =
        level.startsWith("BTech", ignoreCase = true) || level.startsWith("B.Tech", ignoreCase = true)

    fun isSchoolLevel(level: String): Boolean =
        level.startsWith("School", ignoreCase = true)

    fun interYearNumber(level: String): Int? {
        if (!isInterLevel(level)) return null
        return Regex("""Year\s*(\d+)""", RegexOption.IGNORE_CASE)
            .find(level)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
    }

    fun btechSemesterNumber(level: String): Int? {
        if (!isBtechLevel(level)) return null
        return Regex("""Sem(?:ester)?\s*(\d+)""", RegexOption.IGNORE_CASE)
            .find(level)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
    }

    fun interLevelName(year: Int): String = "Inter • Year ${year.coerceIn(1, 2)}"

    fun btechLevelName(semester: Int): String = "BTech • Sem ${semester.coerceIn(1, 8)}"

    fun nextStageLevel(currentLevel: String): String? {
        val interYr = interYearNumber(currentLevel)
        if (interYr != null && interYr < 2) return interLevelName(interYr + 1)
        val sem = btechSemesterNumber(currentLevel)
        if (sem != null && sem < 8) return btechLevelName(sem + 1)
        return null
    }

    fun formatCurrentLevelSummary(
        currentLevel: String,
        schoolClass: String,
        interYear: Int,
        btechSemester: Int
    ): String = when (currentLevel) {
        "School" -> if (schoolClass.isNotBlank()) "School ($schoolClass)" else "School"
        "Inter" -> interLevelName(interYear)
        "BTech" -> btechLevelName(btechSemester)
        else -> currentLevel
    }

    fun buildStageSpecs(
        currentLevel: String,
        schoolClass: String = "",
        interYear: Int = 1,
        btechSemester: Int = 1
    ): List<EducationStageSpec> {
        val cleanInterYear = interYear.coerceIn(1, 2)
        val cleanBtechSem = btechSemester.coerceIn(1, 8)
        val list = mutableListOf<EducationStageSpec>()

        val schoolLabel = if (currentLevel == "School" && schoolClass.isNotBlank()) {
            "School ($schoolClass)"
        } else {
            "School"
        }
        list += EducationStageSpec(
            level = schoolLabel,
            group = "School",
            status = if (currentLevel == "School") EducationStageStatus.ONGOING else EducationStageStatus.COMPLETED,
            shortTitle = if (currentLevel == "School" && schoolClass.isNotBlank()) schoolClass else "10th / School",
            stepOrder = 1
        )

        if (currentLevel == "Inter" || currentLevel == "BTech" || currentLevel == "Degree") {
            val y1Status = when {
                currentLevel != "Inter" -> EducationStageStatus.COMPLETED
                cleanInterYear == 1 -> EducationStageStatus.ONGOING
                else -> EducationStageStatus.COMPLETED
            }
            val y2Status = when {
                currentLevel != "Inter" -> EducationStageStatus.COMPLETED
                cleanInterYear == 2 -> EducationStageStatus.ONGOING
                else -> EducationStageStatus.UPCOMING
            }
            list += EducationStageSpec(
                level = interLevelName(1),
                group = "Inter",
                status = y1Status,
                shortTitle = "Year 1",
                stepOrder = 2
            )
            list += EducationStageSpec(
                level = interLevelName(2),
                group = "Inter",
                status = y2Status,
                shortTitle = "Year 2",
                stepOrder = 3
            )
        }

        if (currentLevel == "BTech") {
            for (sem in 1..8) {
                val status = when {
                    sem < cleanBtechSem -> EducationStageStatus.COMPLETED
                    sem == cleanBtechSem -> EducationStageStatus.ONGOING
                    else -> EducationStageStatus.UPCOMING
                }
                list += EducationStageSpec(
                    level = btechLevelName(sem),
                    group = "BTech",
                    status = status,
                    shortTitle = "Sem $sem",
                    stepOrder = 3 + sem
                )
            }
        } else if (currentLevel == "Degree") {
            list += EducationStageSpec(
                level = "Degree",
                group = "Degree",
                status = EducationStageStatus.ONGOING,
                shortTitle = "Degree",
                stepOrder = 4
            )
        }

        return list
    }

    fun sortEducations(educations: List<EducationEntity>): List<EducationEntity> {
        return educations.sortedWith(
            compareBy<EducationEntity> { edu ->
                when {
                    isSchoolLevel(edu.level) -> 10
                    isInterLevel(edu.level) -> 20 + (interYearNumber(edu.level) ?: 0)
                    isBtechLevel(edu.level) -> 30 + (btechSemesterNumber(edu.level) ?: 0)
                    else -> 50
                }
            }.thenBy { it.startDate }
        )
    }
}
