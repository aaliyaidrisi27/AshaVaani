package com.example.ashavaani.ui

import androidx.annotation.StringRes
import com.example.ashavaani.R

/**
 * Sign ids from danger_signs.json -> English display name.
 * mr/hi names are still missing on purpose (see STATUS.md, needs native speaker).
 */
@StringRes
fun signNameRes(id: String): Int? = when (id) {
    "heavy_bleeding" -> R.string.sign_heavy_bleeding
    "convulsions" -> R.string.sign_convulsions
    "severe_headache" -> R.string.sign_severe_headache
    "blurred_vision" -> R.string.sign_blurred_vision
    "reduced_fetal_movement" -> R.string.sign_reduced_fetal_movement
    "severe_abdominal_pain" -> R.string.sign_severe_abdominal_pain
    "breathlessness" -> R.string.sign_breathlessness
    "water_leaking" -> R.string.sign_water_leaking
    "fever" -> R.string.sign_fever
    "swelling" -> R.string.sign_swelling
    "headache_mild" -> R.string.sign_headache_mild
    "vomiting" -> R.string.sign_vomiting
    else -> null
}

/**
 * Rules JSON actionKey -> strings.xml key. Unknown keys show nothing invented.
 * GREEN has no actionKey in the rules JSON; the risk screen shows
 * `refer_if_worried` for GREEN (never `risk_green` as the action line).
 */
@StringRes
fun actionTextRes(actionKey: String?): Int? = when (actionKey) {
    "refer_today" -> R.string.refer_today_action
    "visit_phc_soon" -> R.string.visit_phc_soon_action
    "refer_if_worried" -> R.string.refer_if_worried
    else -> null
}
