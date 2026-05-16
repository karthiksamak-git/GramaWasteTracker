package com.gramawaste.tracker

import android.app.Application
import com.google.firebase.FirebaseApp

class GramaWasteApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
    }
}
