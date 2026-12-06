package khatavaani.data.cloud

import android.content.Context
import com.clerk.api.Clerk
import com.clerk.api.network.serialization.ClerkResult
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

interface AuthTokenProvider {
  suspend fun getBearerToken(): String?
}

@Singleton
class ClerkAuthTokenProvider @Inject constructor() : AuthTokenProvider {
  override suspend fun getBearerToken(): String? {
    if (!Clerk.isInitialized.value || !Clerk.isSignedIn) return null
    return when (val result = Clerk.auth.getToken()) {
      is ClerkResult.Success -> result.value
      is ClerkResult.Failure -> null
    }
  }
}

@Singleton
class AuthTokenInterceptor @Inject constructor(
  private val tokenProvider: AuthTokenProvider,
) : Interceptor {
  override fun intercept(chain: Interceptor.Chain): Response {
    val token = runBlocking { tokenProvider.getBearerToken() }
    val request = if (!token.isNullOrBlank()) {
      chain.request().newBuilder()
        .header("Authorization", "Bearer $token")
        .build()
    } else {
      chain.request()
    }
    return chain.proceed(request)
  }
}

object CloudClerkInitializer {
  fun initialize(context: Context, publishableKey: String) {
    val trimmed = publishableKey.trim()
    if (trimmed.isNotEmpty() && !Clerk.isInitialized.value) {
      Clerk.initialize(context, trimmed)
    }
  }
}
