package khatavaani.data.local.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import khatavaani.core.domain.CapabilitiesProvider
import khatavaani.core.domain.LocalData
import khatavaani.data.local.LocalCapabilitiesProvider

@Module
@InstallIn(SingletonComponent::class)
abstract class LocalDataModule {

  @Binds
  @Singleton
  @LocalData
  abstract fun bindCapabilitiesProvider(
    impl: LocalCapabilitiesProvider,
  ): CapabilitiesProvider
}
