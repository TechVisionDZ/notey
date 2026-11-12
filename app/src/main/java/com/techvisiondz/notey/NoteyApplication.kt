package com.techvisiondz.notey

import android.app.Application
import com.techvisiondz.notey.di.AppContainer

class NoteyApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
