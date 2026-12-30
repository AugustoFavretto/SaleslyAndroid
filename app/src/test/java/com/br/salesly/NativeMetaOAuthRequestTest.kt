package com.br.salesly

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NativeMetaOAuthRequestTest {
    private val id = "0ae833a4-38b7-47c7-8b37-84a768549ad4"
    private val document = "https://salesly.com.br/app/settings/instagram"
    private fun request(url: String = "https://www.instagram.com/oauth/authorize?state=test-only") = JSONObject()
        .put("version", 1).put("action", "authorize").put("requestId", id)
        .put("provider", "instagram").put("authorizationUrl", url)

    @Test fun acceptsMetaHostsOnlyFromTheMatchingProviderScreen() {
        for (host in listOf("www.instagram.com", "api.instagram.com", "www.facebook.com", "m.facebook.com"))
            assertNotNull(NativeMetaOAuthRequest.parse(request("https://$host/oauth/authorize"), document))
        val parsed = NativeMetaOAuthRequest.parse(request(), document)!!
        assertEquals(id, parsed.requestId)
        assertEquals("/app/settings/instagram", parsed.returnPath)
        assertFalse(parsed.matchesDocument("https://salesly.com.br/app/settings/messenger"))
        assertNull(NativeMetaOAuthRequest.parse(request(), "https://salesly.com.br/app/settings/messenger"))
    }

    @Test fun rejectsUnsafeOriginsAndAuthorizationDestinations() {
        for (url in listOf(
            "http://www.instagram.com/oauth/authorize", "https://evil.example/oauth/authorize",
            "https://instagram.com.evil.example/oauth/authorize", "https://user:secret@www.instagram.com/oauth/authorize",
            "https://www.instagram.com:444/oauth/authorize", "javascript:alert(1)"
        )) assertNull(url, NativeMetaOAuthRequest.parse(request(url), document))
        for (url in listOf(
            "http://salesly.com.br/app/settings/instagram", "https://salesly.com.br.evil.example/app/settings/instagram",
            "https://user@salesly.com.br/app/settings/instagram", "https://salesly.com.br:444/app/settings/instagram"
        )) assertNull(url, NativeMetaOAuthRequest.parse(request(), url))
    }

    @Test fun rejectsMalformedCommandsAndCorrelatesCancellation() {
        assertNull(NativeMetaOAuthRequest.parse(request().put("version", "1"), document))
        assertNull(NativeMetaOAuthRequest.parse(request().put("version", 2), document))
        assertNull(NativeMetaOAuthRequest.parse(request().put("requestId", "not-a-uuid"), document))
        assertNull(NativeMetaOAuthRequest.parse(request().put("provider", "google"), document))
        assertNull(NativeMetaOAuthRequest.parse(request().put("action", "cancel"), document))
        assertEquals(id, NativeMetaOAuthRequest.requestId(request().put("action", "cancel")))
    }
}
