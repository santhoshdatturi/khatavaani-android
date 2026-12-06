package khatavaani

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import khatavaani.data.cloud.CloudClerkInitializer

@HiltAndroidApp
class KhataVaaniApplication : Application() {
  override fun onCreate() {
    super.onCreate()
    CloudClerkInitializer.initialize(
      context = this,
      publishableKey = getString(R.string.clerk_publishable_key),
    )
  }
}
