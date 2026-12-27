package com.fitzy.fitpulse.domain

import kotlin.math.roundToInt

enum class Sex { MALE, FEMALE }

enum class BmiBand { UNDERWEIGHT, NORMAL, OVERWEIGHT, OBESE }

/** Mifflin-St Jeor, kcal per day. An estimate, not medical advice. */
fun bmr(weightKg: Double, heightCm: Double, ageYears: Int, sex: Sex): Double {
    require(weightKg > 0 && heightCm > 0 && ageYears > 0)
    return 10 * weightKg + 6.25 * heightCm - 5 * ageYears + if (sex == Sex.MALE) 5 else -161
}

fun bmi(weightKg: Double, heightCm: Double): Double {
    require(weightKg > 0 && heightCm > 0)
    val metres = heightCm / 100
    return weightKg / (metres * metres)
}

fun bmiBand(bmi: Double): BmiBand = when {
    bmi < 18.5 -> BmiBand.UNDERWEIGHT
    bmi < 25 -> BmiBand.NORMAL
    bmi < 30 -> BmiBand.OVERWEIGHT
    else -> BmiBand.OBESE
}

fun waterGoalMl(weightKg: Double, activeMinutes: Int): Int {
    require(weightKg > 0 && activeMinutes >= 0)
    return (weightKg * 35 + activeMinutes * 10).roundToInt()
}

/** Null when active burn is unknown, so the UI shows "no data" instead of 0. */
fun netCalories(consumedKcal: Double, activeKcal: Double?, bmrKcal: Double): Double? =
    activeKcal?.let { consumedKcal - it - bmrKcal }
