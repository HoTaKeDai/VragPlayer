package com.example

import android.content.Context
import com.example.data.MediaRepository

interface AppContainer {
    val mediaRepository: MediaRepository
    val context: Context
}

class DefaultAppContainer(override val context: Context) : AppContainer {
    override val mediaRepository: MediaRepository by lazy {
        MediaRepository(context)
    }
}
