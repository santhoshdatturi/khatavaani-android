package khatavaani.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import khatavaani.core.domain.AppModeRepository
import khatavaani.core.domain.AuthSessionRepository
import khatavaani.core.domain.CapabilitiesProvider
import khatavaani.core.domain.SettingsRepository
import khatavaani.data.DataStoreAppModeRepository
import khatavaani.data.RuntimeAuthSessionRepository
import khatavaani.data.RuntimeCapabilitiesProvider
import khatavaani.data.RuntimeSettingsRepository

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
}
