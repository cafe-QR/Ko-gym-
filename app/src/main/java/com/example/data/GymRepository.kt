package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GymRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google to access your gym data.")
        }
        return uid
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    private inline fun <T> safeSnapshotFlow(
        uid: String,
        path: String,
        source: Flow<T>
    ): Flow<T> = source.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    // --- Real-Time Observations ---

    fun observeProfile(): Flow<GymProfile> = flow {
        val uid = requireUserId()
        val path = "users/$uid/profile/main"
        emitAll(
            safeSnapshotFlow(
                uid = uid,
                path = path,
                source = userRoot(uid).collection("profile").document("main")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObject(
                            GymProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: GymProfile()
                    }
            )
        )
    }

    fun observePlans(): Flow<List<MembershipPlan>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/plans"
        emitAll(
            safeSnapshotFlow(
                uid = uid,
                path = path,
                source = userRoot(uid).collection("plans")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(
                            MembershipPlan::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedBy { it.price }
                    }
            )
        )
    }

    fun observeMembers(): Flow<List<Member>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/members"
        emitAll(
            safeSnapshotFlow(
                uid = uid,
                path = path,
                source = userRoot(uid).collection("members")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(
                            Member::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedBy { it.fullName.lowercase() }
                    }
            )
        )
    }

    fun observePayments(): Flow<List<Payment>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/payments"
        emitAll(
            safeSnapshotFlow(
                uid = uid,
                path = path,
                source = userRoot(uid).collection("payments")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(
                            Payment::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.paidAtMillis }
                    }
            )
        )
    }

    fun observeExpenses(): Flow<List<Expense>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/expenses"
        emitAll(
            safeSnapshotFlow(
                uid = uid,
                path = path,
                source = userRoot(uid).collection("expenses")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(
                            Expense::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.incurredAtMillis }
                    }
            )
        )
    }

    fun observeAttendance(): Flow<List<Attendance>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/attendance"
        emitAll(
            safeSnapshotFlow(
                uid = uid,
                path = path,
                source = userRoot(uid).collection("attendance")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(
                            Attendance::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.checkedInAtMillis }
                    }
            )
        )
    }

    // --- Profile & Website Sync Settings ---

    suspend fun saveProfile(profile: GymProfile, isExisting: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/profile/main"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("profile").document("main")
            path = ref.path

            val gymName = profile.gymName.trim().ifEmpty { "KO-GYM~" }.take(80)
            val currency = profile.currencySymbol.trim().ifEmpty { "$" }.take(6)

            val mutableFields = mutableMapOf<String, Any?>(
                "gymName" to gymName,
                "tagline" to profile.tagline.trim().take(120),
                "phone" to profile.phone.trim().take(30),
                "address" to profile.address.trim().take(160),
                "city" to profile.city.trim().take(60),
                "currencySymbol" to currency,
                "instagramHandle" to profile.instagramHandle.trim().take(120),
                "websiteUrl" to profile.websiteUrl.trim().take(300),
                "webhookUrl" to profile.webhookUrl.trim().take(500),
                "webhookSecret" to profile.webhookSecret.trim().take(200),
                "lastSyncStatus" to profile.lastSyncStatus.trim().take(160),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            profile.lastWebsiteSyncAt?.let { mutableFields["lastWebsiteSyncAt"] = it.coerceAtLeast(0L) }

            val existsNow = if (isExisting) true else ref.get().await().exists()
            if (existsNow) {
                ref.update(mutableFields.filterValues { it != null }).await()
            } else {
                mutableFields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(mutableFields.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordSyncStatus(
        fallbackProfile: GymProfile,
        syncMillis: Long?,
        statusText: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/profile/main"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("profile").document("main")
            path = ref.path
            val snapshot = ref.get().await()
            val cleanStatus = statusText.trim().take(160)
            if (snapshot.exists()) {
                val update = mutableMapOf<String, Any?>(
                    "lastSyncStatus" to cleanStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (syncMillis != null && syncMillis >= 0L) {
                    update["lastWebsiteSyncAt"] = syncMillis
                }
                ref.update(update.filterValues { it != null }).await()
            } else {
                val create = mutableMapOf<String, Any?>(
                    "gymName" to fallbackProfile.gymName.trim().ifEmpty { "KO-GYM~" }.take(80),
                    "currencySymbol" to fallbackProfile.currencySymbol.trim().ifEmpty { "$" }.take(6),
                    "instagramHandle" to fallbackProfile.instagramHandle.trim().take(120),
                    "websiteUrl" to fallbackProfile.websiteUrl.trim().take(300),
                    "webhookUrl" to fallbackProfile.webhookUrl.trim().take(500),
                    "webhookSecret" to fallbackProfile.webhookSecret.trim().take(200),
                    "lastSyncStatus" to cleanStatus,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (syncMillis != null && syncMillis >= 0L) {
                    create["lastWebsiteSyncAt"] = syncMillis
                }
                ref.set(create.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun seedDefaultPlansIfEmpty(existingPlans: List<MembershipPlan>): Result<Unit> {
        if (existingPlans.isNotEmpty()) return Result.success(Unit)
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/plans"
        return try {
            val uid = requireUserId()
            val plansCol = userRoot(uid).collection("plans")
            path = plansCol.path
            val current = plansCol.limit(1).get().await()
            if (!current.isEmpty) return Result.success(Unit)

            val defaults = listOf(
                Triple("Monthly", 49.0, 30) to "Full floor & cardio access",
                Triple("Quarterly", 129.0, 90) to "3 months + 1 free PT session",
                Triple("Annual Pro", 449.0, 365) to "Best value + locker & classes"
            )
            val batch = db.batch()
            defaults.forEach { (meta, desc) ->
                val ref = plansCol.document()
                batch.set(
                    ref,
                    mapOf(
                        "name" to meta.first,
                        "price" to meta.second,
                        "durationDays" to meta.third,
                        "description" to desc,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Membership Plans CRUD ---

    suspend fun savePlan(plan: MembershipPlan): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/plans"
        return try {
            val uid = requireUserId()
            val name = plan.name.trim().take(60)
            require(name.isNotEmpty()) { "Plan name is required." }
            val price = plan.price.coerceIn(0.0, 10_000_000.0)
            val duration = plan.durationDays.coerceIn(1, 3650)

            val col = userRoot(uid).collection("plans")
            if (plan.id.isBlank()) {
                val ref = col.document()
                path = ref.path
                ref.set(
                    mapOf(
                        "name" to name,
                        "price" to price,
                        "durationDays" to duration,
                        "description" to plan.description.trim().take(200),
                        "active" to plan.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val ref = col.document(plan.id)
                path = ref.path
                ref.update(
                    mapOf(
                        "name" to name,
                        "price" to price,
                        "durationDays" to duration,
                        "description" to plan.description.trim().take(200),
                        "active" to plan.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlan(planId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/plans/$planId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("plans").document(planId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Members & Payments ---

    suspend fun addMemberWithPayment(
        member: Member,
        recordPayment: Boolean,
        paymentMethod: PaymentMethod
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/members"
        return try {
            val uid = requireUserId()
            val fullName = member.fullName.trim().take(100)
            require(fullName.isNotEmpty()) { "Member name is required." }

            val memberRef = userRoot(uid).collection("members").document()
            path = memberRef.path
            val batch = db.batch()
            val safeAmount = member.amountPaid.coerceIn(0.0, 100_000_000.0)
            val startMs = member.startDateMillis.coerceAtLeast(0L)
            val expiryMs = member.expiryDateMillis.coerceAtLeast(0L)

            batch.set(
                memberRef,
                mapOf(
                    "fullName" to fullName,
                    "phone" to member.phone.trim().take(30),
                    "email" to member.email.trim().take(120),
                    "planId" to member.planId.trim().take(128),
                    "planName" to member.planName.trim().take(80),
                    "startDateMillis" to startMs,
                    "expiryDateMillis" to expiryMs,
                    "amountPaid" to safeAmount,
                    "notes" to member.notes.trim().take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (recordPayment && safeAmount > 0.0) {
                val paymentRef = userRoot(uid).collection("payments").document()
                batch.set(
                    paymentRef,
                    mapOf(
                        "memberId" to memberRef.id,
                        "memberName" to fullName,
                        "planName" to member.planName.trim().take(80),
                        "amount" to safeAmount,
                        "method" to paymentMethod.name,
                        "note" to "New membership",
                        "paidAtMillis" to System.currentTimeMillis(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(memberRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMember(member: Member): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/members/${member.id}"
        return try {
            val uid = requireUserId()
            require(member.id.isNotBlank()) { "Invalid member ID." }
            val fullName = member.fullName.trim().take(100)
            require(fullName.isNotEmpty()) { "Member name is required." }

            val ref = userRoot(uid).collection("members").document(member.id)
            path = ref.path
            ref.update(
                mapOf(
                    "fullName" to fullName,
                    "phone" to member.phone.trim().take(30),
                    "email" to member.email.trim().take(120),
                    "planId" to member.planId.trim().take(128),
                    "planName" to member.planName.trim().take(80),
                    "startDateMillis" to member.startDateMillis.coerceAtLeast(0L),
                    "expiryDateMillis" to member.expiryDateMillis.coerceAtLeast(0L),
                    "amountPaid" to member.amountPaid.coerceIn(0.0, 100_000_000.0),
                    "notes" to member.notes.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun renewMember(
        member: Member,
        planId: String,
        planName: String,
        durationDays: Int,
        amount: Double,
        method: PaymentMethod,
        note: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/members/${member.id}"
        return try {
            val uid = requireUserId()
            require(member.id.isNotBlank()) { "Invalid member ID." }
            val now = System.currentTimeMillis()
            val baseStart = if (member.expiryDateMillis > now) member.expiryDateMillis else now
            val newExpiry = baseStart + durationDays.coerceIn(1, 3650) * ONE_DAY_MILLIS
            val safeAmount = amount.coerceIn(0.0, 100_000_000.0)
            val newTotal = (member.amountPaid + safeAmount).coerceIn(0.0, 100_000_000.0)

            val memberRef = userRoot(uid).collection("members").document(member.id)
            path = memberRef.path
            val paymentRef = userRoot(uid).collection("payments").document()

            val batch = db.batch()
            batch.update(
                memberRef,
                mapOf(
                    "planId" to planId.trim().take(128),
                    "planName" to planName.trim().take(80),
                    "startDateMillis" to if (member.expiryDateMillis > now) member.startDateMillis else now,
                    "expiryDateMillis" to newExpiry,
                    "amountPaid" to newTotal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (safeAmount > 0.0) {
                batch.set(
                    paymentRef,
                    mapOf(
                        "memberId" to member.id,
                        "memberName" to member.fullName.trim().take(100),
                        "planName" to planName.trim().take(80),
                        "amount" to safeAmount,
                        "method" to method.name,
                        "note" to note.trim().ifEmpty { "Membership renewal" }.take(240),
                        "paidAtMillis" to now,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMember(memberId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/members/$memberId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("members").document(memberId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun importMembersBatch(
        rows: List<CsvMemberRow>,
        createPayments: Boolean
    ): Result<Int> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/members"
        return try {
            val uid = requireUserId()
            val validRows = rows.filter { it.fullName.isNotBlank() && it.error == null }
            if (validRows.isEmpty()) return Result.success(0)

            val membersCol = userRoot(uid).collection("members")
            val paymentsCol = userRoot(uid).collection("payments")
            path = membersCol.path

            val chunkSize = if (createPayments) 200 else 400
            validRows.chunked(chunkSize).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { row ->
                    val memberRef = membersCol.document()
                    val safeName = row.fullName.trim().take(100)
                    val safePlan = row.planName.trim().take(80)
                    val safeAmount = row.amountPaid.coerceIn(0.0, 100_000_000.0)
                    batch.set(
                        memberRef,
                        mapOf(
                            "fullName" to safeName,
                            "phone" to row.phone.trim().take(30),
                            "email" to row.email.trim().take(120),
                            "planId" to "",
                            "planName" to safePlan,
                            "startDateMillis" to row.startDateMillis.coerceAtLeast(0L),
                            "expiryDateMillis" to row.expiryDateMillis.coerceAtLeast(0L),
                            "amountPaid" to safeAmount,
                            "notes" to row.notes.trim().take(400),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (createPayments && safeAmount > 0.0) {
                        val payRef = paymentsCol.document()
                        batch.set(
                            payRef,
                            mapOf(
                                "memberId" to memberRef.id,
                                "memberName" to safeName,
                                "planName" to safePlan,
                                "amount" to safeAmount,
                                "method" to PaymentMethod.OTHER.name,
                                "note" to "Imported CSV record",
                                "paidAtMillis" to row.startDateMillis.coerceAtLeast(0L),
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                batch.commit().await()
            }
            Result.success(validRows.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addPayment(payment: Payment): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payments"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("payments").document()
            path = ref.path
            val safeName = payment.memberName.trim().ifEmpty { "Walk-In" }.take(100)
            ref.set(
                mapOf(
                    "memberId" to payment.memberId.trim().take(128),
                    "memberName" to safeName,
                    "planName" to payment.planName.trim().take(80),
                    "amount" to payment.amount.coerceIn(0.0, 100_000_000.0),
                    "method" to payment.methodEnum().name,
                    "note" to payment.note.trim().take(240),
                    "paidAtMillis" to payment.paidAtMillis.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePayment(paymentId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payments/$paymentId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("payments").document(paymentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Expenses ---

    suspend fun saveExpense(expense: Expense): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses"
        return try {
            val uid = requireUserId()
            val title = expense.title.trim().take(100)
            require(title.isNotEmpty()) { "Expense title is required." }
            val safeAmount = expense.amount.coerceIn(0.0, 100_000_000.0)
            val col = userRoot(uid).collection("expenses")

            if (expense.id.isBlank()) {
                val ref = col.document()
                path = ref.path
                ref.set(
                    mapOf(
                        "title" to title,
                        "category" to expense.categoryEnum().name,
                        "amount" to safeAmount,
                        "incurredAtMillis" to expense.incurredAtMillis.coerceAtLeast(0L),
                        "notes" to expense.notes.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val ref = col.document(expense.id)
                path = ref.path
                ref.update(
                    mapOf(
                        "title" to title,
                        "category" to expense.categoryEnum().name,
                        "amount" to safeAmount,
                        "incurredAtMillis" to expense.incurredAtMillis.coerceAtLeast(0L),
                        "notes" to expense.notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/expenses/$expenseId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("expenses").document(expenseId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Attendance Check-Ins ---

    suspend fun checkInMember(member: Member, dateKey: String): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/attendance"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("attendance").document()
            path = ref.path
            val now = System.currentTimeMillis()
            ref.set(
                mapOf(
                    "memberId" to member.id.trim().take(128),
                    "memberName" to member.fullName.trim().take(100),
                    "dateKey" to dateKey,
                    "checkedInAtMillis" to now,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAttendance(checkInId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/attendance/$checkInId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("attendance").document(checkInId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
