package com.example.data

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions

/**
 * Real-time Cloud Firestore sync between Admin App and User App.
 * Collection: study_data
 *  - document "meta"               -> profilesJson, updatedAt
 *  - document "profile_<profileId>" -> subjectsJson, updatedAt
 */
object FirestoreSyncManager {
    private const val TAG = "FirestoreSync"
    private const val COLLECTION = "study_data"
    private const val DOC_META = "meta"
    private const val FIELD_PROFILES_JSON = "profilesJson"
    private const val FIELD_SUBJECTS_JSON = "subjectsJson"
    private const val FIELD_UPDATED_AT = "updatedAt"

    private val db: FirebaseFirestore? by lazy {
        try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            Log.e(TAG, "Firestore init failed: ${e.message}")
            null
        }
    }

    private var profilesListener: ListenerRegistration? = null
    private var subjectsListener: ListenerRegistration? = null

    fun pushProfiles(profilesJson: String) {
        val firestore = db ?: return
        val data = hashMapOf<String, Any>(
            FIELD_PROFILES_JSON to profilesJson,
            FIELD_UPDATED_AT to System.currentTimeMillis()
        )
        firestore.collection(COLLECTION).document(DOC_META)
            .set(data, SetOptions.merge())
            .addOnFailureListener { e ->
                Log.e(TAG, "pushProfiles failed: ${e.message}")
            }
    }

    fun pushSubjects(profileId: String, subjectsJson: String) {
        val firestore = db ?: return
        val data = hashMapOf<String, Any>(
            FIELD_SUBJECTS_JSON to subjectsJson,
            FIELD_UPDATED_AT to System.currentTimeMillis()
        )
        firestore.collection(COLLECTION).document("profile_$profileId")
            .set(data, SetOptions.merge())
            .addOnFailureListener { e ->
                Log.e(TAG, "pushSubjects($profileId) failed: ${e.message}")
            }
    }

    fun deleteProfileData(profileId: String) {
        val firestore = db ?: return
        firestore.collection(COLLECTION).document("profile_$profileId")
            .delete()
            .addOnFailureListener { e ->
                Log.e(TAG, "deleteProfileData($profileId) failed: ${e.message}")
            }
    }

    fun listenProfiles(onProfilesJson: (String) -> Unit) {
        profilesListener?.remove()
        val firestore = db ?: return
        profilesListener = firestore.collection(COLLECTION).document(DOC_META)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "listenProfiles error: ${error.message}")
                    return@addSnapshotListener
                }
                val json = snapshot?.getString(FIELD_PROFILES_JSON)
                if (!json.isNullOrBlank()) {
                    onProfilesJson(json)
                }
            }
    }

    fun listenSubjects(profileId: String, onSubjectsJson: (String) -> Unit) {
        subjectsListener?.remove()
        val firestore = db ?: return
        subjectsListener = firestore.collection(COLLECTION).document("profile_$profileId")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "listenSubjects($profileId) error: ${error.message}")
                    return@addSnapshotListener
                }
                val json = snapshot?.getString(FIELD_SUBJECTS_JSON)
                if (!json.isNullOrBlank()) {
                    onSubjectsJson(json)
                }
            }
    }

    fun stopAll() {
        profilesListener?.remove()
        profilesListener = null
        subjectsListener?.remove()
        subjectsListener = null
    }
}
