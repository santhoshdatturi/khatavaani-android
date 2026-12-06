package khatavaani.di

import khatavaani.core.domain.AppModeRepository
import khatavaani.core.domain.CapabilitiesProvider
import khatavaani.data.DataStoreAppModeRepository
import khatavaani.data.RuntimeCapabilitiesProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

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
}
