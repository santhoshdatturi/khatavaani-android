package khatavaani.data.cloud.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import khatavaani.core.domain.CapabilitiesProvider
import khatavaani.core.domain.CloudData
import khatavaani.data.cloud.CloudCapabilitiesProvider

@Module
@InstallIn(SingletonComponent::class)
abstract class CloudDataModule {

  @Binds
  @Singleton
  @CloudData
  abstract fun bindCapabilitiesProvider(
    impl: CloudCapabilitiesProvider,
  ): CapabilitiesProvider
}
