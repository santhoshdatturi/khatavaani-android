package khatavaani.data.cloud.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import khatavaani.core.domain.AuthSessionRepository
import khatavaani.core.domain.CapabilitiesProvider
import khatavaani.core.domain.CloudData
import khatavaani.core.domain.SettingsRepository
import khatavaani.data.cloud.AuthTokenInterceptor
import khatavaani.data.cloud.AuthTokenProvider
import khatavaani.data.cloud.ClerkAuthTokenProvider
import khatavaani.data.cloud.CloudAuthSessionRepository
import khatavaani.data.cloud.CloudCapabilitiesProvider
import khatavaani.data.cloud.CloudSettingsRepository
import khatavaani.data.cloud.KhataVaaniApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

@Module
@InstallIn(SingletonComponent::class)
abstract class CloudDataModule {

  @Binds
  @Singleton
  @CloudData
  abstract fun bindCapabilitiesProvider(
    impl: CloudCapabilitiesProvider,
  ): CapabilitiesProvider

  @Binds
  @Singleton
  @CloudData
  abstract fun bindSettingsRepository(
    impl: CloudSettingsRepository,
  ): SettingsRepository

  @Binds
  @Singleton
  @CloudData
  abstract fun bindAuthSessionRepository(
    impl: CloudAuthSessionRepository,
  ): AuthSessionRepository

  @Binds
  @Singleton
  abstract fun bindAuthTokenProvider(
    impl: ClerkAuthTokenProvider,
  ): AuthTokenProvider

  companion object {
    @Provides
    @Singleton
    fun provideCloudJson(): Json = Json {
      ignoreUnknownKeys = true
      explicitNulls = true
    }

    @Provides
    @Singleton
    fun provideCloudOkHttpClient(
      authTokenInterceptor: AuthTokenInterceptor,
    ): OkHttpClient = OkHttpClient.Builder()
      .addInterceptor(authTokenInterceptor)
      .addInterceptor(
        HttpLoggingInterceptor().apply {
          level = HttpLoggingInterceptor.Level.BASIC
        },
      )
      .build()

    @Provides
    @Singleton
    fun provideCloudRetrofit(
      okHttpClient: OkHttpClient,
      json: Json,
    ): Retrofit = Retrofit.Builder()
      .baseUrl("http://10.0.2.2:8000/")
      .client(okHttpClient)
      .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
      .build()

    @Provides
    @Singleton
    fun provideKhataVaaniApi(retrofit: Retrofit): KhataVaaniApi =
      retrofit.create(KhataVaaniApi::class.java)
  }
}
