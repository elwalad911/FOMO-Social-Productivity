package com.fomo.app.util

import android.content.res.Resources
import com.fomo.app.R
import kotlin.math.max
import kotlin.math.roundToInt

object ResponsiveGrid {

    fun spanCount(resources: Resources, minimumItemWidthDp: Int = 170): Int {
        val gutterDp = (
            resources.getDimension(R.dimen.screen_gutter) / resources.displayMetrics.density
            ).roundToInt()
        val availableWidthDp = resources.configuration.screenWidthDp - (gutterDp * 2)
        return max(MINIMUM_COLUMNS, availableWidthDp / minimumItemWidthDp)
    }

    private const val MINIMUM_COLUMNS = 2
}
