package com.atuy.scomb

import com.atuy.scomb.data.network.BulletinParser
import com.squareup.moshi.Moshi
import org.junit.Assert.*
import org.junit.Test
import java.util.Base64

class BulletinParserTest {
    private val json = Moshi.Builder().build().adapter(Any::class.java)

    private fun b64NoPad(text: String): String =
        Base64.getEncoder().withoutPadding().encodeToString(text.toByteArray(Charsets.UTF_8))

    @Test fun parsesConfirmedBiFieldsAndUnpaddedBase64() {
        val payload = json.fromJson(
            """
            [
              {
                "bi_idx": 422,
                "bi_group": "${b64NoPad("waga")}",
                "bi_title": "${b64NoPad("本の冬期長期貸出のお知らせ")}",
                "bi_desc": "${b64NoPad("図書館の案内本文")}",
                "bi_category": "${b64NoPad("図書館")}",
                "bi_url": "${b64NoPad("https://example.com/library/")}",
                "bi_start_date": "2026-11-20 00:00:00",
                "bi_end_date": "2026-12-20 00:00:00",
                "bi_banner_image_id": "51c7469936b8877b0fc2c94da43d7e14/banner.png",
                "bi_body_image_url": "51c7469936b8877b0fc2c94da43d7e14/body.png"
              }
            ]
            """.trimIndent()
        )!!

        val bulletin = BulletinParser.parse(payload).single()
        assertEquals("422", bulletin.id)
        assertEquals("waga", bulletin.group)
        assertEquals("本の冬期長期貸出のお知らせ", bulletin.title)
        assertEquals("図書館の案内本文", bulletin.description)
        assertEquals("図書館", bulletin.category)
        assertEquals("2026-11-20 00:00:00", bulletin.startDate)
        assertEquals("2026-12-20 00:00:00", bulletin.endDate)
        assertEquals("2026-11-20 00:00:00 〜 2026-12-20 00:00:00", bulletin.date)
        assertEquals("51c7469936b8877b0fc2c94da43d7e14/banner.png", bulletin.bannerImageIdentifier)
        assertEquals("51c7469936b8877b0fc2c94da43d7e14/body.png", bulletin.bodyImageIdentifier)
        assertEquals("51c7469936b8877b0fc2c94da43d7e14/body.png", bulletin.imageIdentifier)
        assertEquals(listOf("https://example.com/library/"), bulletin.links.map { it.url })
    }

    @Test fun decodesLegacyListAndLinks() {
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

    @Test fun imageValidationAllowsRelativeHashPathAndRejectsTraversalOrUrls() {
        assertEquals(
            "51c7469936b8877b0fc2c94da43d7e14/banner.png",
            BulletinParser.sanitizeImageIdentifier("51c7469936b8877b0fc2c94da43d7e14/banner.png")
        )
        assertEquals(
            "img1",
            BulletinParser.sanitizeImageIdentifier("img1")
        )
        for (image in listOf("https://example.com/a", "../other", "..", "/abs/path.png", "a//b.png", "a/./b.png", "a\\b.png")) {
            assertNull(
                "Expected null for $image",
                BulletinParser.parse(listOf(mapOf("bi_idx" to 1, "bi_banner_image_id" to image))).single().bannerImageIdentifier
            )
        }
    }
}
