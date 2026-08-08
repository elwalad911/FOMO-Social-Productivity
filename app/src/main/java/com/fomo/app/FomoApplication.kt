package com.fomo.app

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import com.google.firebase.storage.FirebaseStorage

class FomoApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        val firebaseApp = FirebaseApp.initializeApp(this)
        if (firebaseApp == null) {
            Log.w(TAG, "Firebase configuration is unavailable. Add app/google-services.json.")
            return
        }

        firebaseAuth = FirebaseAuth.getInstance(firebaseApp)

        val database = FirebaseFirestore.getInstance(firebaseApp)
        val settings = FirebaseFirestoreSettings.Builder(database.firestoreSettings)
            .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
            .build()
        database.firestoreSettings = settings
        firestore = database
        firebaseStorage = FirebaseStorage.getInstance(firebaseApp)
    }

    companion object {
        private const val TAG = "FomoApplication"

        @Volatile
        private var firebaseAuth: FirebaseAuth? = null

        @Volatile
        private var firestore: FirebaseFirestore? = null

        @Volatile
        private var firebaseStorage: FirebaseStorage? = null

        fun firebaseAuthOrNull(): FirebaseAuth? = firebaseAuth

        fun firestoreOrNull(): FirebaseFirestore? = firestore

        fun firebaseStorageOrNull(): FirebaseStorage? = firebaseStorage
    }
}
