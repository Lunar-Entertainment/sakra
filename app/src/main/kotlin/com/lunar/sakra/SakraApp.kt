package com.lunar.sakra

import android.app.Application
import com.lunar.sakra.data.PlayGamesManager

class SakraApp : Application() {
  override fun onCreate() {
    super.onCreate()
    PlayGamesManager(this).initializeSdk()
  }
}
