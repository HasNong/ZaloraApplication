package com.example.zaloraapplication

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

class ZaloraApp : Application() {
    override fun onCreate() {
        super.onCreate()

        // Initialize Firebase standardly using google-services.json configurations
        if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseApp.initializeApp(this)
        }
    }
}
