package com.messmate.ai.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.messmate.ai.data.auth.AuthRepository
import com.messmate.ai.data.local.dao.MemberDao
import com.messmate.ai.data.local.dao.MessDao
import com.messmate.ai.data.local.dao.NotificationAndAuditDao
import com.messmate.ai.data.local.entity.toDomain
import com.messmate.ai.data.local.entity.toEntity
import com.messmate.ai.data.remote.FirestoreCollections
import com.messmate.ai.data.remote.FirestoreDataSource
import com.messmate.ai.data.sync.SyncManager
import com.messmate.ai.domain.engine.RoleManager
import com.messmate.ai.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MessRepository @Inject constructor(
    private val messDao: MessDao,
    private val memberDao: MemberDao,
    private val auditDao: NotificationAndAuditDao,
    private val firestoreDataSource: FirestoreDataSource,
    private val syncManager: SyncManager,
    private val authRepository: AuthRepository,
    private val roleManager: RoleManager
) {
    fun observeAllMesses(): Flow<List<Mess>> = messDao.observeAllMesses().map { it.map { e -> e.toDomain() } }

    fun observeMess(messId: String): Flow<Mess?> = messDao.observeMess(messId).map { it?.toDomain() }

    fun observeAllMembers(messId: String): Flow<List<Member>> =
        memberDao.observeAllMembers(messId).map { list -> list.map { it.toDomain() } }

    fun observeActiveMembers(messId: String): Flow<List<Member>> =
        memberDao.observeActiveMembers(messId).map { list -> list.map { it.toDomain() } }

    fun observeMember(messId: String, uid: String): Flow<Member?> =
        memberDao.observeMember(messId, uid).map { it?.toDomain() }

    fun pagedMembers(
        messId: String,
        query: String,
        statusFilter: MembershipStatus?,
        roleFilter: MemberRole?,
        sortBy: String
    ): Flow<PagingData<Member>> {
        return Pager(
            config = PagingConfig(pageSize = 20, enablePlaceholders = false),
            pagingSourceFactory = {
                memberDao.pagingMembers(
                    messId = messId,
                    query = query.trim(),
                    statusFilter = statusFilter?.name,
                    roleFilter = roleFilter?.name,
                    sortBy = sortBy
                )
            }
        ).flow.map { pagingData -> pagingData.map { it.toDomain() } }
    }

    suspend fun createMessWorkspace(
        messName: String,
        creatorProfile: UserProfile
    ): Result<Mess> = withContext(Dispatchers.IO) {
        runCatching {
            require(messName.isNotBlank()) { "Mess name is required." }
            val now = System.currentTimeMillis()
            val messId = UUID.randomUUID().toString()
            val inviteCode = UUID.randomUUID().toString().take(6).uppercase()

            val mess = Mess(
                id = messId,
                name = messName.trim(),
                currentAdminUid = creatorProfile.uid,
                inviteCode = inviteCode,
                createdAt = now,
                updatedAt = now,
                version = 1L
            )
            val adminMember = Member(
                uid = creatorProfile.uid,
                messId = messId,
                fullName = creatorProfile.fullName,
                email = creatorProfile.email,
                phoneNumber = creatorProfile.phoneNumber,
                photoUrl = creatorProfile.photoUrl,
                role = MemberRole.ADMIN,
                status = MembershipStatus.ACTIVE,
                joiningDate = now,
                updatedAt = now,
                version = 1L,
                syncState = SyncState.PENDING
            )

            messDao.upsertMess(mess.toEntity())
            memberDao.upsertMember(adminMember.toEntity())
            authRepository.updateActiveMess(creatorProfile.uid, messId)

            syncManager.enqueueUpsert(
                messId = messId,
                collectionName = FirestoreCollections.MESSES,
                documentId = messId,
                payload = mapOf(
                    "id" to mess.id,
                    "name" to mess.name,
                    "currentAdminUid" to mess.currentAdminUid,
                    "inviteCode" to mess.inviteCode,
                    "createdAt" to mess.createdAt,
                    "updatedAt" to mess.updatedAt,
                    "version" to mess.version
                ),
                expectedVersion = 0L
            )
            enqueueMemberSync(adminMember)
            logAudit(messId, creatorProfile.uid, creatorProfile.fullName, "CREATE", "MESS", messId, "Created mess '${mess.name}' as initial Admin")
            mess
        }
    }

    suspend fun joinMessByInviteCode(
        inviteCode: String,
        userProfile: UserProfile
    ): Result<Mess> = withContext(Dispatchers.IO) {
        runCatching {
            val map = firestoreDataSource.queryMessByInviteCode(inviteCode)
                ?: error("No mess found with invite code '$inviteCode'.")
            val mess = Mess(
                id = map["id"] as String,
                name = map["name"] as String,
                currentAdminUid = map["currentAdminUid"] as String,
                inviteCode = map["inviteCode"] as String,
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                updatedAt = (map["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                version = (map["version"] as? Number)?.toLong() ?: 1L
            )
            val now = System.currentTimeMillis()
            val role = if (mess.currentAdminUid == userProfile.uid) MemberRole.ADMIN else MemberRole.MEMBER
            val member = Member(
                uid = userProfile.uid,
                messId = mess.id,
                fullName = userProfile.fullName,
                email = userProfile.email,
                phoneNumber = userProfile.phoneNumber,
                photoUrl = userProfile.photoUrl,
                role = role,
                status = MembershipStatus.ACTIVE,
                joiningDate = now,
                updatedAt = now,
                version = 1L,
                syncState = SyncState.PENDING
            )
            messDao.upsertMess(mess.toEntity())
            memberDao.upsertMember(member.toEntity())
            authRepository.updateActiveMess(userProfile.uid, mess.id)
            enqueueMemberSync(member)
            logAudit(mess.id, userProfile.uid, userProfile.fullName, "JOIN", "MEMBER", userProfile.uid, "${userProfile.fullName} joined the mess")
            mess
        }
    }

    suspend fun addOrUpdateMember(
        messId: String,
        actorUid: String,
        actorName: String,
        uid: String?,
        fullName: String,
        email: String,
        phoneNumber: String,
        status: MembershipStatus = MembershipStatus.ACTIVE
    ): Result<Member> = withContext(Dispatchers.IO) {
        runCatching {
            require(fullName.isNotBlank()) { "Member name is required." }
            require(phoneNumber.isNotBlank()) { "Phone number is required." }

            val now = System.currentTimeMillis()
            val resolvedUid = uid?.takeIf { it.isNotBlank() } ?: "local_${UUID.randomUUID()}"
            val existing = memberDao.getMember(messId, resolvedUid)?.toDomain()
            val member = Member(
                uid = resolvedUid,
                messId = messId,
                fullName = fullName.trim(),
                email = email.trim(),
                phoneNumber = phoneNumber.trim(),
                photoUrl = existing?.photoUrl,
                role = existing?.role ?: MemberRole.MEMBER,
                status = status,
                joiningDate = existing?.joiningDate ?: now,
                updatedAt = now,
                version = (existing?.version ?: 0L) + 1L,
                syncState = SyncState.PENDING
            )
            memberDao.upsertMember(member.toEntity())
            enqueueMemberSync(member)
            logAudit(
                messId, actorUid, actorName,
                if (existing == null) "ADD_MEMBER" else "UPDATE_MEMBER",
                "MEMBER", member.uid,
                "${if (existing == null) "Added" else "Updated"} member ${member.fullName}"
            )
            member
        }
    }

    suspend fun toggleMemberStatus(
        messId: String,
        actorUid: String,
        actorName: String,
        targetUid: String,
        newStatus: MembershipStatus
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val mess = messDao.getMess(messId)?.toDomain() ?: error("Mess not found.")
            require(mess.currentAdminUid == actorUid) { "Only Admin can change member status." }
            require(targetUid != mess.currentAdminUid || newStatus == MembershipStatus.ACTIVE) {
                "Transfer Admin responsibility before deactivating the current Admin."
            }
            val member = memberDao.getMember(messId, targetUid)?.toDomain() ?: error("Member not found.")
            val updated = member.copy(
                status = newStatus,
                updatedAt = System.currentTimeMillis(),
                version = member.version + 1,
                syncState = SyncState.PENDING
            )
            memberDao.upsertMember(updated.toEntity())
            enqueueMemberSync(updated)
            logAudit(messId, actorUid, actorName, "STATUS_CHANGE", "MEMBER", targetUid, "Set ${member.fullName} status to $newStatus")
        }
    }

    suspend fun transferAdminResponsibility(
        messId: String,
        currentAdminUid: String,
        targetMemberUid: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val mess = messDao.getMess(messId)?.toDomain() ?: error("Mess not found.")
            val currentAdmin = memberDao.getMember(messId, currentAdminUid)?.toDomain() ?: error("Current Admin not found.")
            val targetMember = memberDao.getMember(messId, targetMemberUid)?.toDomain() ?: error("Target member not found.")

            val now = System.currentTimeMillis()
            val result = roleManager.transferAdmin(mess, currentAdmin, targetMember, now)

            messDao.upsertMess(result.updatedMess.toEntity())
            memberDao.upsertMember(result.updatedPreviousAdmin.copy(syncState = SyncState.PENDING).toEntity())
            memberDao.upsertMember(result.updatedNewAdmin.copy(syncState = SyncState.PENDING).toEntity())

            runCatching {
                firestoreDataSource.transferAdminTransaction(messId, currentAdminUid, targetMemberUid, now)
            }.onFailure {
                // Keep queued in offline sync if remote unavailable
                syncManager.enqueueUpsert(
                    messId, FirestoreCollections.MESSES, messId,
                    mapOf("currentAdminUid" to targetMemberUid, "updatedAt" to now, "version" to result.updatedMess.version),
                    mess.version
                )
                enqueueMemberSync(result.updatedPreviousAdmin)
                enqueueMemberSync(result.updatedNewAdmin)
            }

            logAudit(
                messId, currentAdminUid, currentAdmin.fullName,
                "ADMIN_TRANSFER", "MESS", messId,
                "Transferred Admin role from ${currentAdmin.fullName} to ${targetMember.fullName}"
            )
        }
    }


    suspend fun switchActiveMess(uid: String, messId: String) = withContext(Dispatchers.IO) {
        authRepository.updateActiveMess(uid, messId)
    }

    suspend fun renameMess(messId: String, actorUid: String, actorName: String, newName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(newName.isNotBlank()) { "Mess name cannot be empty." }
                val mess = messDao.getMess(messId)?.toDomain() ?: error("Mess not found.")
                require(mess.currentAdminUid == actorUid) { "Only Admin can rename the mess." }
                val now = System.currentTimeMillis()
                val updated = mess.copy(name = newName.trim(), updatedAt = now, version = mess.version + 1)
                messDao.upsertMess(updated.toEntity())
                syncManager.enqueueUpsert(
                    messId, FirestoreCollections.MESSES, messId,
                    mapOf("name" to updated.name, "updatedAt" to now, "version" to updated.version),
                    mess.version
                )
                logAudit(messId, actorUid, actorName, "RENAME_MESS", "MESS", messId, "Renamed mess to '${updated.name}'")
            }
        }

    suspend fun removeMemberPermanently(
        messId: String,
        actorUid: String,
        actorName: String,
        targetUid: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val mess = messDao.getMess(messId)?.toDomain() ?: error("Mess not found.")
            require(mess.currentAdminUid == actorUid) { "Only Admin can remove members." }
            require(targetUid != mess.currentAdminUid) { "Cannot remove the current Admin." }
            val member = memberDao.getMember(messId, targetUid)?.toDomain()
            memberDao.deleteMember(messId, targetUid)
            syncManager.enqueueDelete(messId, FirestoreCollections.MEMBERS, "${messId}_$targetUid")
            logAudit(messId, actorUid, actorName, "REMOVE_MEMBER", "MEMBER", targetUid, "Removed member ${member?.fullName ?: targetUid}")
        }
    }

    suspend fun leaveMess(messId: String, uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val mess = messDao.getMess(messId)?.toDomain() ?: error("Mess not found.")
            require(mess.currentAdminUid != uid) { "Transfer Admin role or delete the mess before leaving." }
            memberDao.deleteMember(messId, uid)
            syncManager.enqueueDelete(messId, FirestoreCollections.MEMBERS, "${messId}_$uid")
            messDao.deleteMessById(messId)
            authRepository.updateActiveMess(uid, null)
            Unit
        }
    }

    suspend fun deleteMessWorkspace(messId: String, adminUid: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val mess = messDao.getMess(messId)?.toDomain() ?: error("Mess not found.")
            require(mess.currentAdminUid == adminUid) { "Only the current Admin can delete this mess." }
            memberDao.deleteMembersByMess(messId)
            messDao.deleteMessById(messId)
            syncManager.enqueueDelete(messId, FirestoreCollections.MESSES, messId)
            authRepository.updateActiveMess(adminUid, null)
            Unit
        }
    }

    private suspend fun enqueueMemberSync(member: Member) {
        syncManager.enqueueUpsert(
            messId = member.messId,
            collectionName = FirestoreCollections.MEMBERS,
            documentId = "${member.messId}_${member.uid}",
            payload = mapOf(
                "uid" to member.uid,
                "messId" to member.messId,
                "fullName" to member.fullName,
                "email" to member.email,
                "phoneNumber" to member.phoneNumber,
                "photoUrl" to member.photoUrl,
                "role" to member.role.name,
                "status" to member.status.name,
                "joiningDate" to member.joiningDate,
                "updatedAt" to member.updatedAt,
                "version" to member.version
            ),
            expectedVersion = member.version - 1
        )
    }

    private suspend fun logAudit(
        messId: String,
        actorUid: String,
        actorName: String,
        actionType: String,
        entityType: String,
        entityId: String,
        summary: String
    ) {
        val log = AuditLog(
            id = UUID.randomUUID().toString(),
            messId = messId,
            actorUid = actorUid,
            actorName = actorName,
            actionType = actionType,
            entityType = entityType,
            entityId = entityId,
            summary = summary
        )
        auditDao.upsertAuditLog(log.toEntity())
        syncManager.enqueueUpsert(
            messId = messId,
            collectionName = FirestoreCollections.AUDIT_LOGS,
            documentId = log.id,
            payload = mapOf(
                "id" to log.id,
                "messId" to log.messId,
                "actorUid" to log.actorUid,
                "actorName" to log.actorName,
                "actionType" to log.actionType,
                "entityType" to log.entityType,
                "entityId" to log.entityId,
                "summary" to log.summary,
                "timestamp" to log.timestamp
            ),
            expectedVersion = 0L
        )
    }
}
