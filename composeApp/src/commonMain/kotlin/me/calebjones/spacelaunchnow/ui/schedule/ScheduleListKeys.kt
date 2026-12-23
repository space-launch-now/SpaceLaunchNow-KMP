package me.calebjones.spacelaunchnow.ui.schedule

import me.calebjones.spacelaunchnow.domain.model.Launch

// Content types for the schedule list. A lazy list reuses a slot only for the same type, so a
// launch card is never recomposed into a banner ad or a status row.
internal const val SCHEDULE_CONTENT_TYPE_LAUNCH = "launch"
internal const val SCHEDULE_CONTENT_TYPE_AD = "ad_banner"
internal const val SCHEDULE_CONTENT_TYPE_STATUS = "status"

// Keys for the rows that are not launches. Launch keys start with `launch_` and ad keys with
// `ad_banner_`, so none of these can clash with them.
internal const val SCHEDULE_ERROR_KEY = "status_error"
internal const val SCHEDULE_LOADING_KEY = "status_loading"
internal const val SCHEDULE_LOADING_MORE_KEY = "status_loading_more"
internal const val SCHEDULE_EMPTY_KEY = "status_empty"

private const val LAUNCH_KEY_PREFIX = "launch_"

/**
 * One lazy-list key for each launch, in list order.
 *
 * The key is the launch id, so a row keeps its state when the list changes above it. The schedule
 * pages by offset, and the data can shift between two requests, so one launch can come back on two
 * pages. A repeated key crashes a lazy list, so a repeat gets a numeric suffix and the keys stay
 * unique for any list.
 */
internal fun scheduleRowKeys(launches: List<Launch>): List<String> {
    val used = HashSet<String>(launches.size * 2)
    return launches.map { launch ->
        val base = LAUNCH_KEY_PREFIX + launch.id
        var key = base
        var repeat = 0
        while (!used.add(key)) key = "$base#${++repeat}"
        key
    }
}
