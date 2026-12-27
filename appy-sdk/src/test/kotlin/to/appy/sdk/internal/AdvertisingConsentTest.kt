package to.appy.sdk.internal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdvertisingConsentTest {
    @Test
    fun grantOnFirstOpenAndRevokeWithASeparateRevision() {
        val harness = Harness()
        val id = "11111111-2222-4333-8444-555555555555"
        harness.engine.setAdConsent(true, false, id)
        harness.init(Harness.config(collectInstallReferrer = false))
        harness.advance(500)

        val open = harness.singleOpen()
        assertTrue(open.getBoolean("firstLaunch"))
        assertEquals(id, open.getString("advertisingId"))
        assertEquals(1L, open.getJSONObject("adConsent").getLong("revision"))

        harness.engine.setAdConsent(false, false, id)
        harness.advance()
        val revoke = harness.opens().last()
        assertFalse(revoke.getBoolean("firstLaunch"))
        assertTrue(revoke.getBoolean("consentOnly"))
        assertFalse(revoke.has("advertisingId"))
        val consent = revoke.getJSONObject("adConsent")
        assertFalse(consent.getBoolean("userData"))
        assertEquals(2L, consent.getLong("revision"))
    }
}
