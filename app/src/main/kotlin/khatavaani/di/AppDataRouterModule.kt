package khatavaani.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import khatavaani.BuildConfig
import khatavaani.core.domain.AppModeRepository
import khatavaani.core.domain.AuthSessionRepository
import khatavaani.core.domain.CapabilitiesProvider
import khatavaani.core.domain.CustomerRepository
import khatavaani.core.domain.MediaRepository
import khatavaani.core.domain.SettingsRepository
import khatavaani.core.domain.SupplierRepository
import khatavaani.core.domain.TransactionRepository
import khatavaani.core.domain.VoiceRepository
import khatavaani.data.DataStoreAppModeRepository
import khatavaani.data.RuntimeAuthSessionRepository
import khatavaani.data.RuntimeCapabilitiesProvider
import khatavaani.data.RuntimeCustomerRepository
import khatavaani.data.RuntimeMediaRepository
import khatavaani.data.RuntimeSettingsRepository
import khatavaani.data.RuntimeSupplierRepository
import khatavaani.data.RuntimeTransactionRepository
import khatavaani.data.RuntimeVoiceRepository
import khatavaani.data.cloud.CloudConfig

@Module
@InstallIn(SingletonComponent::class)
abstract class AppDataRouterModule {

  @Binds
  @Singleton
  abstract fun bindAppModeRepository(
    impl: DataStoreAppModeRepository,
  ): AppModeRepository

  @Binds
  @Singleton
  abstract fun bindCapabilitiesProvider(
    impl: RuntimeCapabilitiesProvider,
  ): CapabilitiesProvider

  @Binds
  @Singleton
  abstract fun bindSettingsRepository(
    impl: RuntimeSettingsRepository,
  ): SettingsRepository

  @Binds
  @Singleton
  abstract fun bindAuthSessionRepository(
    impl: RuntimeAuthSessionRepository,
  ): AuthSessionRepository

  @Binds
  @Singleton
  abstract fun bindCustomerRepository(
    impl: RuntimeCustomerRepository,
  ): CustomerRepository

  @Binds
  @Singleton
  abstract fun bindSupplierRepository(
    impl: RuntimeSupplierRepository,
  ): SupplierRepository

  @Binds
  @Singleton
  abstract fun bindMediaRepository(
    impl: RuntimeMediaRepository,
  ): MediaRepository

  @Binds
  @Singleton
  abstract fun bindTransactionRepository(
    impl: RuntimeTransactionRepository,
  ): TransactionRepository

  @Binds
  @Singleton
  abstract fun bindVoiceRepository(
    impl: RuntimeVoiceRepository,
  ): VoiceRepository

  companion object {
    @Provides
    @Singleton
    fun provideCloudConfig(): CloudConfig = CloudConfig(
      apiBaseUrl = BuildConfig.API_BASE_URL,
      clerkPublishableKey = BuildConfig.CLERK_PUBLISHABLE_KEY,
    )
  }
}
