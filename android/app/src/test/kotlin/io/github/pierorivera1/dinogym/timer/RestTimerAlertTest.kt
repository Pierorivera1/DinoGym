package io.github.pierorivera1.dinogym.timer

import android.Manifest
import android.app.Activity
import android.app.Application
import android.app.NotificationManager
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.time.Clock

/**
 * The end of a rest (decision 125): with the app on screen, the in-app alert fires and no
 * notification is posted; with the app in the background, the "rest over" notification is
 * posted as before and the in-app alert stays quiet.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class RestTimerAlertTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val context: Application = RuntimeEnvironment.getApplication()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val notifications = shadowOf(context.getSystemService(NotificationManager::class.java))
    private val visibility = AppVisibility()
    private var alerts = 0

    private fun newTimer() = RestTimer(
        store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { File(folder.root, "rest.preferences_pb") }),
        alarm = RestAlarm(context),
        notifier = RestNotifier(context).also { it.createChannels() },
        appVisibility = visibility,
        alert = { alerts++ },
        clock = Clock.systemUTC(),
        scope = scope,
    )

    @Before
    fun setUp() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun `on screen, the rest end alerts in the app and posts no notification`() = runBlocking {
        visibility.onActivityStarted(Robolectric.buildActivity(Activity::class.java).get())

        newTimer().onRestOver("Dips, set 2 of 3")

        assertEquals(1, alerts)
        assertEquals(0, notifications.allNotifications.size)
    }

    @Test
    fun `in the background, the rest end posts the notification and does not alert in the app`() = runBlocking {
        newTimer().onRestOver("Dips, set 2 of 3")

        assertEquals(0, alerts)
        assertEquals(1, notifications.allNotifications.size)
    }
}
