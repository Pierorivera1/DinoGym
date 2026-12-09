package io.github.pierorivera1.dinogym.crash

import com.google.firebase.crashlytics.FirebaseCrashlytics
import io.github.pierorivera1.dinogym.reminders.FirebaseSetup
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reports a problem the app survived as a Crashlytics non-fatal (decision 126). An interface
 * so the sync engine is tested on the JVM without Firebase.
 *
 * Privacy (decision 120): callers pass a [NonFatal], whose message they write themselves from
 * table names, counts and codes. Never a user id or row contents.
 */
interface ErrorReporter {
    fun report(error: NonFatal)
}

/**
 * A non-fatal report. [cause] lends its stack trace and class name only: its message is
 * dropped, since a parser's or the database's message can quote the data it failed on.
 */
class NonFatal(message: String, cause: Throwable? = null) :
    Exception(if (cause == null) message else "$message: ${cause.javaClass.name}") {
    init {
        if (cause != null) stackTrace = cause.stackTrace
    }
}

@Singleton
class CrashlyticsErrorReporter @Inject constructor(
    private val firebase: FirebaseSetup,
) : ErrorReporter {
    override fun report(error: NonFatal) {
        // A build without the Firebase key (CI) never starts Firebase, so there is no Crashlytics.
        if (firebase.isReady) FirebaseCrashlytics.getInstance().recordException(error)
    }
}
