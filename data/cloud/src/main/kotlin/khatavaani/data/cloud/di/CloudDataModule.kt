package khatavaani.data.cloud.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton
import khatavaani.core.domain.AuthSessionRepository
import khatavaani.core.domain.CapabilitiesProvider
import khatavaani.core.domain.CloudData
import khatavaani.core.domain.CustomerRepository
import khatavaani.core.domain.MediaRepository
import khatavaani.core.domain.SettingsRepository
import khatavaani.core.domain.SupplierRepository
import khatavaani.core.domain.TransactionRepository
import khatavaani.core.domain.VoiceRepository
import khatavaani.data.cloud.AuthTokenInterceptor
import khatavaani.data.cloud.AuthTokenProvider
import khatavaani.data.cloud.ClerkAuthTokenProvider
import khatavaani.data.cloud.CloudAuthSessionRepository
import khatavaani.data.cloud.CloudCapabilitiesProvider
import khatavaani.data.cloud.CloudConfig
import khatavaani.data.cloud.CloudCustomerRepository
import khatavaani.data.cloud.CloudMediaRepository
import khatavaani.data.cloud.CloudSettingsRepository
import khatavaani.data.cloud.CloudSupplierRepository
import khatavaani.data.cloud.CloudTransactionRepository
import khatavaani.data.cloud.CloudVoiceRepository
import khatavaani.data.cloud.api.CustomersApi
import khatavaani.data.cloud.api.FilesApi
import khatavaani.data.cloud.api.MeApi
import khatavaani.data.cloud.api.SuppliersApi
import khatavaani.data.cloud.api.TransactionsApi
import khatavaani.data.cloud.api.VoiceApi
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
  @CloudData
  abstract fun bindCustomerRepository(
    impl: CloudCustomerRepository,
  ): CustomerRepository

  @Binds
  @Singleton
  @CloudData
  abstract fun bindSupplierRepository(
    impl: CloudSupplierRepository,
  ): SupplierRepository

  @Binds
  @Singleton
  @CloudData
  abstract fun bindMediaRepository(
    impl: CloudMediaRepository,
  ): MediaRepository

  @Binds
  @Singleton
  @CloudData
  abstract fun bindTransactionRepository(
    impl: CloudTransactionRepository,
  ): TransactionRepository

  @Binds
  @Singleton
  @CloudData
  abstract fun bindVoiceRepository(
    impl: CloudVoiceRepository,
  ): VoiceRepository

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
      cloudConfig: CloudConfig,
    ): Retrofit {
      val normalizedBaseUrl = if (cloudConfig.apiBaseUrl.endsWith("/")) {
        cloudConfig.apiBaseUrl
      } else {
        "${cloudConfig.apiBaseUrl}/"
      }
      return Retrofit.Builder()
        .baseUrl(normalizedBaseUrl)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
    }

    @Provides
    @Singleton
    fun provideMeApi(retrofit: Retrofit): MeApi = retrofit.create(MeApi::class.java)

    @Provides
    @Singleton
    fun provideCustomersApi(retrofit: Retrofit): CustomersApi =
      retrofit.create(CustomersApi::class.java)

    @Provides
    @Singleton
    fun provideSuppliersApi(retrofit: Retrofit): SuppliersApi =
      retrofit.create(SuppliersApi::class.java)

    @Provides
    @Singleton
    fun provideFilesApi(retrofit: Retrofit): FilesApi =
      retrofit.create(FilesApi::class.java)

    @Provides
    @Singleton
    fun provideTransactionsApi(retrofit: Retrofit): TransactionsApi =
      retrofit.create(TransactionsApi::class.java)

    @Provides
    @Singleton
    fun provideVoiceApi(retrofit: Retrofit): VoiceApi =
      retrofit.create(VoiceApi::class.java)

    @Provides
    @Singleton
    @Named("presigned_upload_client")
    fun providePresignedUploadClient(): OkHttpClient = OkHttpClient.Builder().build()
  }
}
