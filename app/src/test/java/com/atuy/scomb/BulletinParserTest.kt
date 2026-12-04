package com.atuy.scomb

import com.atuy.scomb.data.network.BulletinParser
import com.squareup.moshi.Moshi
import org.junit.Assert.*
import org.junit.Test

class BulletinParserTest {
    private val json = Moshi.Builder().build().adapter(Any::class.java)

    @Test fun decodesListAndLinks() {
        val payload = json.fromJson("""[{"identifier":"b1","title":"案内","description":"説明","date":"2026-12-05","image":"img1","linklist":[{"linkname":"詳細","url":"https://example.com/a"}]}]""")!!
        val bulletin = BulletinParser.parse(payload).single()
        assertEquals("b1", bulletin.id)
        assertEquals("img1", bulletin.imageIdentifier)
        assertEquals("詳細", bulletin.links.single().title)
        assertEquals("説明", bulletin.description)
    }

    @Test fun rejectsUnexpectedListRatherThanReturningEmpty() {
        assertThrows(IllegalArgumentException::class.java) { BulletinParser.parse(mapOf("status" to "OK")) }
        assertThrows(IllegalArgumentException::class.java) { BulletinParser.parse(listOf(mapOf("title" to "missing id"))) }
    }

    @Test fun ignoresUnsupportedLinkSchemesAndDuplicates() {
        val entries = listOf(mapOf("id" to "1", "linklist" to listOf("javascript:alert(1)", "file:///sdcard/test", "https://example.com", "https://example.com")))
        assertEquals(listOf("https://example.com"), BulletinParser.parse(entries).single().links.map { it.url })
    }

    @Test fun supportsEmptyListAndWrappedList() {
        assertTrue(BulletinParser.parse(emptyList<Any>()).isEmpty())
        assertEquals("1", BulletinParser.parse(mapOf("bulletins" to listOf(mapOf("id" to 1)))).single().id)
    }

    @Test fun imageMustBeAnIdentifierRatherThanAnArbitraryUrlOrPath() {
        for (image in listOf("https://example.com/a", "../other", "..")) {
            assertNull(BulletinParser.parse(listOf(mapOf("id" to "1", "image" to image))).single().imageIdentifier)
        }
    }
}
