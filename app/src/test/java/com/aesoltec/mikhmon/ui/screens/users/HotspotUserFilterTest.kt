package com.aesoltec.mikhmon.ui.screens.users

import org.junit.Assert.assertEquals
import org.junit.Test

class HotspotUserFilterTest {
    private val users = listOf(
        mapOf("name" to "Alice", "profile" to "24H", "comment" to "lot A", "limit-uptime" to "1s"),
        mapOf("name" to "Bob", "profile" to "24H", "comment" to "lot B"),
        mapOf("name" to "Chris", "profile" to "2H", "comment" to "lot A"),
        mapOf("name" to "Dan", "profile" to "24H"),
    )

    @Test fun combinesProfileCommentAndSearch() {
        assertEquals(listOf(users[0]), filterHotspotUsers(users, "24H", "lot A", false, "ali"))
        assertEquals(emptyList<Map<String, String>>(), filterHotspotUsers(users, "2H", "lot B", false, ""))
    }

    @Test fun supportsEmptyCommentsAndExpired() {
        assertEquals(listOf(users[3]), filterHotspotUsers(users, "all", "", false, ""))
        assertEquals(listOf(users[0]), filterHotspotUsers(users, "all", null, true, ""))
        assertEquals(users, filterHotspotUsers(users, "all", null, false, "  "))
    }
}
