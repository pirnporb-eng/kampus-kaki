package com.joe.week14.sync

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import com.google.firebase.firestore.MetadataChanges

/** The student's online copy. SyncManager only knows these functions, so the tests can use a pretend one. */
interface OnlineCopy {
    /** Reads the online text (null when there is none yet) and saves what [merge] makes of it, in one safe step. */
    fun update(merge: (String?) -> String, onDone: (String) -> Unit, onError: (Exception) -> Unit)

    /** Calls [onChange] when the online copy may have changed, and when the internet comes back. */
    fun watch(onChange: () -> Unit, onError: (Exception) -> Unit)

    fun stopWatching()
}

/** There is no internet now. Syncing starts again by itself when it is back. */
class NoInternetException : Exception()

/** The online copy was saved by a newer version of the app, so this version must not touch it. */
class AppTooOldException : Exception()

/** Bump this when AppDataJson.kt gets a new field, so that an old app cannot throw the new field away. */
private const val DATA_FORMAT = 3L // 2: check-ins, 3: missed work and the overdue reminder

/** Keeps the copy in Firebase, in the document users/<the student's id>. */
class FirestoreCopy(userId: String) : OnlineCopy {

    private val document = database.collection("users").document(userId)
    private var stopListening: (() -> Unit)? = null

    override fun update(merge: (String?) -> String, onDone: (String) -> Unit, onError: (Exception) -> Unit) {
        // In a transaction, Firebase starts again if another phone saves at the same moment
        database.runTransaction { transaction ->
            val saved = transaction.get(document)
            if ((saved.getLong("format") ?: 0) > DATA_FORMAT) throw AppTooOldException()

            val onlineText = saved.getString("data")
            val newText = merge(onlineText)
            if (newText != onlineText) {
                transaction.set(
                    document,
                    mapOf("data" to newText, "format" to DATA_FORMAT, "savedAt" to FieldValue.serverTimestamp()),
                )
            }
            newText
        }.addOnSuccessListener(onDone).addOnFailureListener { onError(translate(it)) }
    }

    override fun watch(onChange: () -> Unit, onError: (Exception) -> Unit) {
        if (stopListening != null) return // already watching
        val listener = document.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            when {
                error != null -> {
                    stopListening = null // Firebase stops by itself after an error
                    onError(translate(error))
                }
                snapshot != null && !snapshot.metadata.isFromCache -> onChange()
            }
        }
        stopListening = listener::remove
    }

    override fun stopWatching() {
        stopListening?.invoke()
        stopListening = null
    }
}

/** Firebase, without its own copy on the phone. The app already saves everything by itself (data/AppStorage.kt). */
private val database: FirebaseFirestore by lazy {
    FirebaseFirestore.getInstance().apply {
        firestoreSettings = FirebaseFirestoreSettings.Builder(firestoreSettings)
            .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
            .build()
    }
}

/** Firebase has many kinds of errors. SyncManager only needs to know if it was the internet. */
private fun translate(error: Exception): Exception {
    val code = (error as? FirebaseFirestoreException)?.code
    val isInternet = code == FirebaseFirestoreException.Code.UNAVAILABLE ||
        code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
    return if (isInternet) NoInternetException() else error
}
