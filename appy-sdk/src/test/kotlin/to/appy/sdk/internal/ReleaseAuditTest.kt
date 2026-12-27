package to.appy.sdk.internal

import org.junit.Assert.*
import org.junit.Test

class ReleaseAuditTest {
    @Test fun noBatchRetryAfterOptOut() {
        val h = Harness()
        h.init(Harness.config(collectInstallReferrer = false))
        h.advance(500)
        h.transport.eventsResult = HttpResult(503, "")
        h.engine.setUserId("audit-user")
        h.track("purchase")
        h.engine.flush()
        h.advance()
        assertEquals(1, h.transport.batches().size)
        h.engine.trackingEnabled = false
        h.advance(5000)
        assertEquals(1, h.transport.batches().size)
    }
    @Test fun noTrackedLaunchRetryAfterOptOut() {
        val h = Harness()
        h.transport.openResult = HttpResult(503, "")
        h.init(Harness.config(collectInstallReferrer = false))
        h.advance(500)
        h.engine.trackingEnabled = false
        h.advance(5000)
        assertEquals(1, h.opens().count { it.getBoolean("trackingEnabled") })
    }
    @Test fun disabledLaunchDoesNotReadMetaReferrer() {
        val h = Harness()
        h.engine.trackingEnabled = false
        h.init(Harness.config(metaAppId = "12345678"))
        h.engine.handleUrl(Harness.LINK)
        h.advance()
        assertEquals(0, h.metaQueries.size)
    }
    @Test fun invalidBodyKeepsFirstLaunch() {
        val h = Harness()
        h.transport.openResult = HttpResult(200,"not json")
        h.init(Harness.config(collectInstallReferrer = false))
        h.advance(500)
        val next = Harness(h.store)
        next.init(Harness.config(collectInstallReferrer = false))
        next.advance(500)
        assertTrue(next.singleOpen().getBoolean("firstLaunch"))
    }
    @Test fun quickReenableCannotRestartCancelledBatch() {
        for (status in listOf(429, 0)) {
            val h = Harness()
            h.init(Harness.config(collectInstallReferrer = false))
            h.advance(500)
            h.transport.eventsResult = HttpResult(status, "", "3")
            h.track("old")
            h.engine.flush()
            h.advance()
            h.engine.trackingEnabled = false
            h.engine.trackingEnabled = true
            h.transport.eventsResult = HttpResult(202, "{}")
            h.track("new")
            h.engine.flush()
            h.advance(10000)
            assertEquals(listOf("old", "new"), h.transport.batches().map {
                it.getJSONArray("events").getJSONObject(0).getString("name")
            })
        }
    }

    @Test fun blockedIoDoesNotSendRevokedIdentifier() {
        val h = Harness()
        h.scheduler.latencyMillis = 500
        h.engine.setAdConsent(true, false, "a70e8575-760b-48e2-a92c-a4595871c481")
        h.init(Harness.config(collectInstallReferrer = false))
        h.advance(550)
        h.engine.setAdConsent(false, false, null)
        h.advance(2000)
        assertFalse(h.singleOpen().has("advertisingId"))
        assertFalse(h.singleOpen().getJSONObject("adConsent").getBoolean("userData"))
    }

    @Test fun earlyEventMatchesFirstOpen() {
        val h = Harness()
        h.init(Harness.config(collectInstallReferrer = false))
        h.track("purchase")
        h.advance(3000)
        val event = h.transport.batches().single().getJSONArray("events").getJSONObject(0)
        assertEquals(h.singleOpen().getString("openId"), event.getString("openId"))
    }

    @Test fun localSlug() {
        assertEquals("spring", Links.localLink("https://acme.appy.to/spring%E2%80%8B", listOf("acme.appy.to")).slug)
    }
    @Test fun disabledLinkDoesNotConsumeFirstTrackedLaunch() {
        val h = Harness()
        h.engine.trackingEnabled = false
        h.init(Harness.config(collectInstallReferrer = false))
        h.engine.handleUrl(Harness.LINK)
        h.advance()
        h.engine.trackingEnabled = true
        h.advance(5000)
        assertEquals(1, h.opens().count { it.getBoolean("firstLaunch") && it.getBoolean("trackingEnabled") })
    }
}
