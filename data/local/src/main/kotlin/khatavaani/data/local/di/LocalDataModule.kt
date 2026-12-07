package khatavaani.data.local.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import javax.inject.Named
import javax.inject.Singleton
import khatavaani.core.domain.AuthSessionRepository
import khatavaani.core.domain.CapabilitiesProvider
import khatavaani.core.domain.CustomerRepository
import khatavaani.core.domain.LocalData
import khatavaani.core.domain.MediaRepository
import khatavaani.core.domain.SettingsRepository
import khatavaani.core.domain.SupplierRepository
import khatavaani.core.domain.TransactionRepository
import khatavaani.core.domain.VoiceRepository
import khatavaani.data.local.KeyCipher
import khatavaani.data.local.LocalAuthSessionRepository
import khatavaani.data.local.LocalCapabilitiesProvider
import khatavaani.data.local.LocalCustomerRepository
import khatavaani.data.local.LocalMediaRepository
import khatavaani.data.local.LocalSettingsRepository
import khatavaani.data.local.LocalSupplierRepository
import khatavaani.data.local.LocalTransactionRepository
import khatavaani.data.local.LocalVoiceRepository
import khatavaani.data.local.TinkKeyCipher
import khatavaani.data.local.db.KhataVaaniDatabase
import khatavaani.data.local.db.PartyDao
import khatavaani.data.local.db.TransactionDao
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

private val Context.localSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "khata_vaani_local_settings",
)

private val Context.localApiKeyDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "khata_vaani_local_api_key",
)

@Module
@InstallIn(SingletonComponent::class)
abstract class LocalDataModule {

  @Binds
  @Singleton
  @LocalData
  abstract fun bindCapabilitiesProvider(
    impl: LocalCapabilitiesProvider,
  ): CapabilitiesProvider

  @Binds
  @Singleton
  @LocalData
  abstract fun bindSettingsRepository(
    impl: LocalSettingsRepository,
  ): SettingsRepository

  @Binds
  @Singleton
  @LocalData
  abstract fun bindAuthSessionRepository(
    impl: LocalAuthSessionRepository,
  ): AuthSessionRepository

  @Binds
  @Singleton
  @LocalData
  abstract fun bindCustomerRepository(
    impl: LocalCustomerRepository,
  ): CustomerRepository

  @Binds
  @Singleton
  @LocalData
  abstract fun bindSupplierRepository(
    impl: LocalSupplierRepository,
  ): SupplierRepository

  @Binds
  @Singleton
  @LocalData
  abstract fun bindMediaRepository(
    impl: LocalMediaRepository,
  ): MediaRepository

  @Binds
  @Singleton
  @LocalData
  abstract fun bindTransactionRepository(
    impl: LocalTransactionRepository,
  ): TransactionRepository

  @Binds
  @Singleton
  @LocalData
  abstract fun bindVoiceRepository(
    impl: LocalVoiceRepository,
  ): VoiceRepository

  @Binds
  @Singleton
  abstract fun bindKeyCipher(
    impl: TinkKeyCipher,
  ): KeyCipher

  companion object {
    @Provides
    @Singleton
    @Named("local_settings_datastore")
    fun provideLocalSettingsDataStore(
      @ApplicationContext context: Context,
    ): DataStore<Preferences> = context.localSettingsDataStore

    @Provides
    @Singleton
    @Named("local_apikey_datastore")
    fun provideLocalApiKeyDataStore(
      @ApplicationContext context: Context,
    ): DataStore<Preferences> = context.localApiKeyDataStore

    @Provides
    @Singleton
    fun provideKhataVaaniDatabase(
      @ApplicationContext context: Context,
    ): KhataVaaniDatabase = Room.databaseBuilder(
      context,
      KhataVaaniDatabase::class.java,
      "khata_vaani.db",
    )
      .fallbackToDestructiveMigration(dropAllTables = true)
      .build()

    @Provides
    fun providePartyDao(database: KhataVaaniDatabase): PartyDao = database.partyDao()

    @Provides
    fun provideTransactionDao(database: KhataVaaniDatabase): TransactionDao =
      database.transactionDao()

    @OptIn(ExperimentalSerializationApi::class)
    @Provides
    @Singleton
    @Named("gemini_http_client")
    fun provideGeminiHttpClient(): HttpClient = HttpClient(OkHttp) {
      install(HttpTimeout) {
        connectTimeoutMillis = 15_000
        requestTimeoutMillis = 30_000
        socketTimeoutMillis = 30_000
      }
      install(ContentNegotiation) {
        json(
          Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = false
          },
        )
      }
    }

    @Provides
    @Singleton
    fun provideTinkAead(
      @ApplicationContext context: Context,
    ): Aead {
      AeadConfig.register()
      val keysetHandle = AndroidKeysetManager.Builder()
        .withSharedPref(context, "khata_vaani_tink_keyset", "khata_vaani_tink_prefs")
        .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
        .withMasterKeyUri("android-keystore://khata_vaani_master_key")
        .build()
        .keysetHandle
      return keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    }
  }
}
