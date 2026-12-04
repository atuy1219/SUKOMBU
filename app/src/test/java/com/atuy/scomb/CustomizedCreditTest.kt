package com.atuy.scomb

import com.atuy.scomb.data.network.ApiClassCell
import com.atuy.scomb.data.network.ApiUpdateClassRequest
import com.squareup.moshi.Moshi
import org.junit.Assert.*
import org.junit.Test

class CustomizedCreditTest {
    private val moshi = Moshi.Builder().build()

    @Test fun decodesAndPreservesCustomCreditSeparately() {
        val model = moshi.adapter(ApiClassCell::class.java).fromJson("""{"classId":"1","name":"授業","teachers":"A","period":1,"dayOfWeek":1,"numberOfCredit":2,"customizedNumberOfCredit":3}""")!!
        val cell = model.toDbClassCell(2026, "2", "2026-2")
        assertEquals(2, cell.numberOfCredit)
        assertEquals(3, cell.customizedNumberOfCredit)
    }

    @Test fun preservesExplicitZeroAndOmitsUnknownWhenUpdating() {
        val adapter = moshi.adapter(ApiUpdateClassRequest::class.java)
        val known = adapter.toJson(ApiUpdateClassRequest("1", 0, note = "memo"))
        assertTrue(known.contains("\"customizedNumberOfCredit\":0"))
        val unknown = adapter.toJson(ApiUpdateClassRequest("1", note = "memo"))
        assertFalse(unknown.contains("customizedNumberOfCredit"))
    }
}
