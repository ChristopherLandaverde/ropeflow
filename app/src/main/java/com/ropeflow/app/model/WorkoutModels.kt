package com.ropeflow.app.model

import androidx.compose.ui.graphics.Color

enum class MoveType {
    BOXER_STEP,
    CRISS_CROSS,
    HIGH_KNEES,
    DOUBLE_UNDER,
    SIDE_SWING,
    BASIC_BOUNCE
}

enum class SkillFocus(val label: String) {
    FOOTWORK("Footwork"),
    FREESTYLE("Freestyle"),
    POWER("Power")
}

data class JumpMove(
    val type: MoveType,
    val name: String,
    val focus: SkillFocus,
    val cue: String,
    val ropeMultiplier: Int = 1
)

data class WorkoutPreset(
    val id: String,
    val name: String,
    val splitLabel: String,
    val workSeconds: Int,
    val restSeconds: Int,
    val rounds: Int,
    val totalLabel: String
)

enum class AccentOption(val label: String, val color: Color) {
    ELECTRIC_LIME("Electric Lime", Color(0xFFC8FF00)),
    SAFETY_ORANGE("Safety Orange", Color(0xFFFF5500))
}

enum class SessionScreen {
    LAUNCH,
    WORK,
    REST
}

object WorkoutCatalog {
    val presets = listOf(
        WorkoutPreset("hiit", "HIIT BURN", "40s / 20s", 40, 20, 8, "8 MIN"),
        WorkoutPreset("flow", "FREESTYLE", "60s / 15s", 60, 15, 6, "7.5 MIN"),
        WorkoutPreset("drill", "FOOTWORK", "30s / 15s", 30, 15, 10, "7.5 MIN")
    )

    val moves = listOf(
        JumpMove(
            type = MoveType.BOXER_STEP,
            name = "Boxer Step",
            focus = SkillFocus.FOOTWORK,
            cue = "Shift weight L → R, soft heel tap"
        ),
        JumpMove(
            type = MoveType.CRISS_CROSS,
            name = "Criss-Cross",
            focus = SkillFocus.FREESTYLE,
            cue = "Cross wrists past opposite hips on beat 2"
        ),
        JumpMove(
            type = MoveType.HIGH_KNEES,
            name = "High Knees",
            focus = SkillFocus.POWER,
            cue = "Drive knees to hip height on every turn"
        ),
        JumpMove(
            type = MoveType.DOUBLE_UNDER,
            name = "Double Under",
            focus = SkillFocus.POWER,
            cue = "Explosive jump — two fast wrist flicks",
            ropeMultiplier = 2
        ),
        JumpMove(
            type = MoveType.SIDE_SWING,
            name = "Side Swing",
            focus = SkillFocus.FREESTYLE,
            cue = "Hands together, figure-8 beside each hip"
        ),
        JumpMove(
            type = MoveType.BASIC_BOUNCE,
            name = "Basic Bounce",
            focus = SkillFocus.FOOTWORK,
            cue = "Soft knees, ankles spring, wrists drive"
        )
    )
}
