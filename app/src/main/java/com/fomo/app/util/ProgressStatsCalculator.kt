package com.fomo.app.util

import com.fomo.app.data.model.Post
import com.fomo.app.data.model.ProgressStats
import java.util.Calendar
import java.util.Date

object ProgressStatsCalculator {

    fun postsOwnedBy(
        posts: List<Post>,
        userId: String,
        displayName: String?,
    ): List<Post> = posts.filter { post ->
        post.authorId == userId ||
            (
                post.authorId.isNullOrBlank() &&
                    !displayName.isNullOrBlank() &&
                    post.authorName.equals(displayName, ignoreCase = true)
                )
    }

    fun calculate(posts: List<Post>, now: Date = Date()): ProgressStats {
        val startOfWeek = startOfWeek(now)
        return ProgressStats(
            totalPosts = posts.size,
            weeklyPosts = posts.count { post -> post.createdAt.time >= startOfWeek },
            categoryCount = posts
                .map { post -> post.category.trim().lowercase() }
                .filter(String::isNotEmpty)
                .distinct()
                .size,
            streakDays = calculateStreak(posts, now),
        )
    }

    fun topCategory(posts: List<Post>): String? = posts
        .map { post -> post.category.trim() }
        .filter(String::isNotEmpty)
        .groupingBy { category -> category.lowercase() }
        .eachCount()
        .maxByOrNull { (_, count) -> count }
        ?.key
        ?.let { normalized ->
            posts.firstOrNull { post ->
                post.category.trim().equals(normalized, ignoreCase = true)
            }?.category?.trim()
        }

    private fun calculateStreak(posts: List<Post>, now: Date): Int {
        val activeDays = posts
            .map { post -> startOfDay(post.createdAt) }
            .toSet()
        if (activeDays.isEmpty()) return 0

        val today = startOfDay(now)
        val yesterday = previousDay(today)
        var expectedDay = when {
            today in activeDays -> today
            yesterday in activeDays -> yesterday
            else -> return 0
        }
        var streak = 0
        while (expectedDay in activeDays) {
            streak += 1
            expectedDay = previousDay(expectedDay)
        }
        return streak
    }

    private fun startOfWeek(date: Date): Long {
        val calendar = Calendar.getInstance().apply {
            time = date
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offset = (calendar.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
        calendar.add(Calendar.DAY_OF_YEAR, -offset)
        return calendar.timeInMillis
    }

    private fun startOfDay(date: Date): Long = Calendar.getInstance().run {
        time = date
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        timeInMillis
    }

    private fun previousDay(dayStart: Long): Long = Calendar.getInstance().run {
        timeInMillis = dayStart
        add(Calendar.DAY_OF_YEAR, -1)
        timeInMillis
    }
}
