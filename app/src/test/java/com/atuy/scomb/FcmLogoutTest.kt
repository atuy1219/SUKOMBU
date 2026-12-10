package com.atuy.scomb

import com.atuy.scomb.data.repository.unregisterBeforeLogout
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class FcmLogoutTest {
    @Test fun unregistersKnownTokenBeforeClearingSession() = runBlocking {
        val events = mutableListOf<String>()
        unregisterBeforeLogout({ "local-token" }, { events += "unregister:$it"; true }, { events += "clear" }, { events += "failure" })
        assertEquals(listOf("unregister:local-token", "clear"), events)
    }

    @Test fun missingTokenDoesNotAttemptUnregistration() = runBlocking {
        unregisterBeforeLogout({ null }, { fail("Unexpected unregistration"); false }, {}, { fail("Unexpected failure") })
    }

    @Test fun networkFailureStillClearsSession() = runBlocking {
        val events = mutableListOf<String>()
        unregisterBeforeLogout({ "local-token" }, { throw IOException() }, { events += "clear" }, { events += "failure" })
        assertEquals(listOf("failure", "clear"), events)
    }

    @Test fun timeoutStillClearsSession() = runBlocking {
        val events = mutableListOf<String>()
        unregisterBeforeLogout({ "local-token" }, { delay(1000); true }, { events += "clear" }, { events += "failure" }, timeoutMillis = 10)
        assertEquals(listOf("failure", "clear"), events)
    }
}
