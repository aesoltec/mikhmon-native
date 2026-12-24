package com.aesoltec.mikhmon.domain

import com.aesoltec.mikhmon.ui.screens.users.UserDraft
import java.math.BigDecimal
import org.junit.Assert.*
import org.junit.Test

class ExpiryDataTest {
    @Test fun editingPreservesExpiredLimitAndExactBytes() {
        val draft = UserDraft.fromRow(mapOf(
            ".id" to "*1", "name" to "ticket", "limit-uptime" to "1s",
            "limit-bytes-total" to "12345", "comment" to "2026-12-24 12:00:00"
        ))
        assertEquals("1s", draft.timeLimit)
        assertEquals(12345L, draft.rawDataBytes)
        assertEquals(0, BigDecimal.valueOf(12345).divide(BigDecimal.valueOf(UserDraft.MB))
            .compareTo(draft.dataLimit.toBigDecimal()))
        assertEquals(draft.rawComment, draft.comment)
        assertFalse(draft.passwordKnown)
    }

    @Test fun saleRetainsFractionalPrice() {
        val record = requireNotNull(SaleRecord.fromRow(mapOf(
            ".id" to "*2", "name" to "2026-12-24-|-12:00:00-|-user-|-12.50-|-ip-|-mac-|-1d-|-daily-|-note",
            "owner" to "122026"
        )))
        assertEquals(BigDecimal("12.50"), record.price)
        assertEquals("daily", record.profile)
    }
}
