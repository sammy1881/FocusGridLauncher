package io.github.sammy1881.trellis.notesassistant

import android.app.Application

class NotesAssistantApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotesAssistantEngine.init(this)
    }
}
