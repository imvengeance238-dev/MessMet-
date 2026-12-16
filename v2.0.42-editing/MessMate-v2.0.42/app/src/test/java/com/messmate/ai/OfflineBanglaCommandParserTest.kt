package com.messmate.ai

import com.google.common.truth.Truth.assertThat
import com.messmate.ai.domain.engine.OfflineBanglaCommandParser
import com.messmate.ai.domain.model.Member
import com.messmate.ai.domain.model.MemberRole
import com.messmate.ai.domain.model.MembershipStatus
import com.messmate.ai.domain.model.ParsedCommandType
import org.junit.Test
import java.time.LocalDate

class OfflineBanglaCommandParserTest {

    private val parser = OfflineBanglaCommandParser()
    private val today = LocalDate.of(2026, 12, 3)
    private val members = listOf(
        Member("u1", "m1", "রহিম উদ্দিন", "r@test.com", "01711111111", role = MemberRole.MEMBER, status = MembershipStatus.ACTIVE),
        Member("u2", "m1", "Karim Hasan", "k@test.com", "01822222222", role = MemberRole.ADMIN, status = MembershipStatus.ACTIVE)
    )

    @Test
    fun `parses Bangla market item with quantity, unit, and price`() {
        val res = parser.parse("আজ ২ কেজি আলু ৮০ টাকা", members, today)
        assertThat(res.isValid).isTrue()
        assertThat(res.commandType).isEqualTo(ParsedCommandType.MARKET_PURCHASE)
        assertThat(res.quantity).isEqualTo(2.0)
        assertThat(res.unit).isEqualTo("kg")
        assertThat(res.totalPrice).isEqualTo(80.0)
        assertThat(res.itemName).contains("আলু")
        assertThat(res.dateIso).isEqualTo("2026-12-03")
    }

    @Test
    fun `parses Bangla general market command`() {
        val res = parser.parse("৫০০ টাকার বাজার যোগ করো", members, today)
        assertThat(res.isValid).isTrue()
        assertThat(res.commandType).isEqualTo(ParsedCommandType.MARKET_PURCHASE)
        assertThat(res.totalPrice).isEqualTo(500.0)
    }

    @Test
    fun `parses Bangla member payment command with possessive suffix`() {
        val res = parser.parse("রহিমের ১০০০ টাকা পেমেন্ট যোগ করো", members, today)
        assertThat(res.isValid).isTrue()
        assertThat(res.commandType).isEqualTo(ParsedCommandType.PAYMENT)
        assertThat(res.matchedMemberUid).isEqualTo("u1")
        assertThat(res.totalPrice).isEqualTo(1000.0)
    }

    @Test
    fun `rejects empty or unrecognizable commands cleanly`() {
        val emptyRes = parser.parse("   ", members, today)
        assertThat(emptyRes.isValid).isFalse()

        val unknownRes = parser.parse("হ্যালো কেমন আছো", members, today)
        assertThat(unknownRes.isValid).isFalse()
        assertThat(unknownRes.commandType).isEqualTo(ParsedCommandType.UNKNOWN)
    }
}
