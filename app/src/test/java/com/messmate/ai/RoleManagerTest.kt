package com.messmate.ai

import com.google.common.truth.Truth.assertThat
import com.messmate.ai.domain.engine.RoleManager
import com.messmate.ai.domain.model.*
import org.junit.Assert.assertThrows
import org.junit.Test

class RoleManagerTest {

    private val roleManager = RoleManager()
    private val mess = Mess("m1", "GreenView", currentAdminUid = "u1", inviteCode = "ABC123")
    private val admin = Member("u1", "m1", "Admin One", "a@test.com", "0171", role = MemberRole.ADMIN, status = MembershipStatus.ACTIVE)
    private val activeMember = Member("u2", "m1", "Member Two", "b@test.com", "0172", role = MemberRole.MEMBER, status = MembershipStatus.ACTIVE)
    private val inactiveMember = Member("u3", "m1", "Member Three", "c@test.com", "0173", role = MemberRole.MEMBER, status = MembershipStatus.INACTIVE)

    @Test
    fun `transferAdmin revokes previous admin and promotes target member`() {
        val result = roleManager.transferAdmin(mess, admin, activeMember, nowMillis = 9999L)
        assertThat(result.updatedMess.currentAdminUid).isEqualTo("u2")
        assertThat(result.updatedPreviousAdmin.role).isEqualTo(MemberRole.MEMBER)
        assertThat(result.updatedNewAdmin.role).isEqualTo(MemberRole.ADMIN)
    }

    @Test
    fun `transferAdmin rejects inactive target member`() {
        assertThrows(IllegalArgumentException::class.java) {
            roleManager.transferAdmin(mess, admin, inactiveMember)
        }
    }

    @Test
    fun `month-end reminder triggers only in last 3 days for current admin`() {
        assertThat(roleManager.shouldShowMonthEndAdminHandoverReminder(29, 31, true)).isTrue()
        assertThat(roleManager.shouldShowMonthEndAdminHandoverReminder(15, 31, true)).isFalse()
        assertThat(roleManager.shouldShowMonthEndAdminHandoverReminder(30, 31, false)).isFalse()
    }
}
