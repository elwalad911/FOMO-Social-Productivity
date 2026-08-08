package com.fomo.app.data.model

data class ProgressStats(
    val totalPosts: Int,
    val weeklyPosts: Int,
    val categoryCount: Int,
    val streakDays: Int,
    val weeklyGoal: Int = DEFAULT_WEEKLY_GOAL,
) {
    val weeklyProgressPercent: Int
        get() = ((weeklyPosts.coerceAtMost(weeklyGoal) * 100f) / weeklyGoal)
            .toInt()

    companion object {
        const val DEFAULT_WEEKLY_GOAL = 5
    }
}
