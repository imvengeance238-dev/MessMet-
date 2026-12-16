package com.messmate.ai.domain.engine

import com.messmate.ai.domain.model.Member
import com.messmate.ai.domain.model.MemberRole
import com.messmate.ai.domain.model.MembershipStatus
import com.messmate.ai.domain.model.Mess
import javax.inject.Inject
import javax.inject.Singleton

data class AdminTransferResult(
    val updatedMess: Mess,
    val updatedPreviousAdmin: Member,
    val updatedNewAdmin: Member
)

@Singleton
class RoleManager @Inject constructor() {

    fun isCurrentAdmin(mess: Mess?, userUid: String?): Boolean {
        if (mess == null || userUid.isNullOrBlank()) return false
        return mess.currentAdminUid == userUid
    }

    fun resolveRole(mess: Mess?, member: Member?): MemberRole {
        if (mess != null && member != null && mess.currentAdminUid == member.uid) {
            return MemberRole.ADMIN
        }
        return MemberRole.MEMBER
    }

    /**
     * Explicitly revokes the previous Admin role and assigns the new Admin role,
     * preserving the invariant that exactly one current Admin exists per mess.
     */
    fun transferAdmin(
        mess: Mess,
        currentAdmin: Member,
        targetMember: Member,
        nowMillis: Long = System.currentTimeMillis()
    ): AdminTransferResult {
        require(mess.currentAdminUid == currentAdmin.uid) {
            "Only the current Admin can transfer responsibility."
        }
        require(currentAdmin.uid != targetMember.uid) {
            "Target member is already the current Admin."
        }
        require(targetMember.status == MembershipStatus.ACTIVE) {
            "Cannot transfer Admin responsibility to an inactive member."
        }
        require(targetMember.messId == mess.id) {
            "Target member does not belong to this mess."
        }

        val updatedMess = mess.copy(
            currentAdminUid = targetMember.uid,
            updatedAt = nowMillis,
            version = mess.version + 1
        )
        val revokedAdmin = currentAdmin.copy(
            role = MemberRole.MEMBER,
            updatedAt = nowMillis,
            version = currentAdmin.version + 1
        )
        val promotedAdmin = targetMember.copy(
            role = MemberRole.ADMIN,
            updatedAt = nowMillis,
            version = targetMember.version + 1
        )

        return AdminTransferResult(
            updatedMess = updatedMess,
            updatedPreviousAdmin = revokedAdmin,
            updatedNewAdmin = promotedAdmin
        )
    }

    /**
     * Returns true if it is within the last 3 days of the month and no new Admin
     * has been selected yet (or reminder is warranted).
     */
    fun shouldShowMonthEndAdminHandoverReminder(
        dayOfMonth: Int,
        daysInMonth: Int,
        isCurrentUserAdmin: Boolean
    ): Boolean {
        return isCurrentUserAdmin && dayOfMonth >= (daysInMonth - 2)
    }
}
