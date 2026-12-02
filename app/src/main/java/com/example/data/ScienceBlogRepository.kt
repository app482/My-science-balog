package com.example.data

import android.content.Context
import com.example.R
import com.example.model.BlogCategory
import com.example.model.BlogPost
import com.example.model.FactBookmark
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ScienceBlogRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserPosts(userId: String): Flow<List<BlogPost>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/posts"
        emitAll(
            db.collection("users").document(uid).collection("posts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BlogPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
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
        )
    }

    fun observeBookmarkedFactIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FactBookmark::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).mapNotNull { bookmark -> bookmark.factId.takeIf { it.isNotBlank() } }.toSet()
                }
                .catch { error ->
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
        )
    }

    suspend fun publishPost(
        userId: String,
        title: String,
        content: String,
        category: BlogCategory,
    ): Result<Unit> {
        var docPath = "users/$userId/posts"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val trimmedTitle = title.trim()
            val trimmedContent = content.trim()
            require(trimmedTitle.length in 1..120) {
                "ब्लॉग का शीर्षक 1 से 120 अक्षरों के बीच होना चाहिए।"
            }
            require(trimmedContent.length in 1..5000) {
                "ब्लॉग का विवरण 1 से 5000 अक्षरों के बीच होना चाहिए।"
            }
            val docRef = db.collection("users").document(uid).collection("posts").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to trimmedTitle,
                "content" to trimmedContent,
                "category" to category.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePost(
        userId: String,
        postId: String,
        title: String,
        content: String,
        category: BlogCategory,
    ): Result<Unit> {
        var docPath = "users/$userId/posts/$postId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user update." }
            require(postId.isNotBlank()) { "Post ID must not be blank for update." }
            val trimmedTitle = title.trim()
            val trimmedContent = content.trim()
            require(trimmedTitle.length in 1..120) {
                "ब्लॉग का शीर्षक 1 से 120 अक्षरों के बीच होना चाहिए।"
            }
            require(trimmedContent.length in 1..5000) {
                "ब्लॉग का विवरण 1 से 5000 अक्षरों के बीच होना चाहिए।"
            }
            val docRef = db.collection("users").document(uid).collection("posts").document(postId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to trimmedTitle,
                    "content" to trimmedContent,
                    "category" to category.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePost(userId: String, postId: String): Result<Unit> {
        var docPath = "users/$userId/posts/$postId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(postId.isNotBlank()) { "Post ID must not be blank for delete." }
            val docRef = db.collection("users").document(uid).collection("posts").document(postId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFactBookmark(
        userId: String,
        factId: String,
        shouldBookmark: Boolean,
    ): Result<Unit> {
        var docPath = "users/$userId/bookmarks/$factId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(factId.isNotBlank() && factId.length <= 64) { "Invalid factId." }
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(factId)
            docPath = docRef.path
            if (shouldBookmark) {
                val payload = mapOf(
                    "userId" to uid,
                    "factId" to factId,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                Result.success(Unit)
            } else {
                docRef.delete().await()
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (shouldBookmark) OperationType.CREATE else OperationType.DELETE,
                docPath,
            )
            Result.failure(e)
        }
    }
}
