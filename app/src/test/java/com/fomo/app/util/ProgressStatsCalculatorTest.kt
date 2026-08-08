package com.fomo.app.util

import com.fomo.app.data.model.Post
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Date

class ProgressStatsCalculatorTest {

    @Test
    fun calculate_countsConsecutiveDaysAndCategories() {
        val now = date(2026, Calendar.AUGUST, 8)
        val posts = listOf(
            post("1", "Deep work", date(2026, Calendar.AUGUST, 8)),
            post("2", "Deep work", date(2026, Calendar.AUGUST, 7)),
            post("3", "Health", date(2026, Calendar.AUGUST, 6)),
        )

        val stats = ProgressStatsCalculator.calculate(posts, now)

        assertEquals(3, stats.totalPosts)
        assertEquals(2, stats.categoryCount)
        assertEquals(3, stats.streakDays)
        assertEquals("Deep work", ProgressStatsCalculator.topCategory(posts))
    }

    @Test
    fun postsOwnedBy_keepsLegacyPostsMatchingDisplayName() {
        val posts = listOf(
            post("owned", "Learning", Date(), authorId = "user-1"),
            post("legacy", "Health", Date(), authorId = null, authorName = "Ari"),
            post("other", "Health", Date(), authorId = "user-2", authorName = "Ari"),
        )

        val owned = ProgressStatsCalculator.postsOwnedBy(posts, "user-1", "Ari")

        assertEquals(listOf("owned", "legacy"), owned.map(Post::id))
    }

    private fun post(
        id: String,
        category: String,
        createdAt: Date,
        authorId: String? = "user-1",
        authorName: String = "Ari",
    ) = Post(
        id = id,
        authorId = authorId,
        authorName = authorName,
        authorHandle = null,
        avatarUrl = null,
        circleName = null,
        createdAt = createdAt,
        category = category,
        caption = "Made meaningful progress today.",
        imageUrl = null,
        milestoneText = null,
    )

    private fun date(year: Int, month: Int, day: Int): Date = Calendar.getInstance().run {
        clear()
        set(year, month, day, 12, 0, 0)
        time
    }
}
