package io.github.pierorivera1.dinogym.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.pierorivera1.dinogym.timer.DeviceRestAlert
import io.github.pierorivera1.dinogym.timer.RestAlert
import javax.inject.Qualifier
import javax.inject.Singleton

/** The DataStore file that holds the rest in progress (its own file, apart from settings). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class RestTimerStore

/** Provides the rest timer's storage and in-app alert. The other timer classes are injected by their constructors. */
@Module
@InstallIn(SingletonComponent::class)
abstract class TimerModule {

    @Binds
    abstract fun bindRestAlert(alert: DeviceRestAlert): RestAlert

    companion object {

        @Provides
        @Singleton
        @RestTimerStore
        fun provideRestTimerStore(@ApplicationContext context: Context): DataStore<Preferences> =
            PreferenceDataStoreFactory.create(produceFile = { context.preferencesDataStoreFile("rest_timer") })
    }
}
