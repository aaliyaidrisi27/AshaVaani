package com.example.ashavaani

import android.app.Application

class ASHAVaaniApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
