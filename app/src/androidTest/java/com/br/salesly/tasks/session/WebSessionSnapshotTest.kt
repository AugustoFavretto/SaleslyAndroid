package com.br.salesly.tasks.session

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WebSessionSnapshotTest {
    private fun result(role: String = "consultor", tenant: String = "tenant-a"): String {
        val user = JSONObject().put("id", "user-a").put("role", role)
            .put("tenantId", tenant).put("consultantId", "consultant-a")
        val tokens = JSONObject().put("accessToken", "access").put("refreshToken", "refresh")
        return JSONObject.quote(JSONObject().put("user", user).put("tokens", tokens).toString())
    }

    @Test fun acceptsOnlyEligibleCompleteSessions() {
        assertNotNull(WebSessionSnapshot.fromJavascriptResult(result()))
        assertNotNull(WebSessionSnapshot.fromJavascriptResult(result("master")))
        assertNotNull(WebSessionSnapshot.fromJavascriptResult(result("empresa")))
        assertNull(WebSessionSnapshot.fromJavascriptResult("null"))
        assertNull(WebSessionSnapshot.fromJavascriptResult(JSONObject.quote("{}")))
    }

    @Test fun serverIdentityIncludesTenantAndConsultant() {
        val snapshot = WebSessionSnapshot.fromJavascriptResult(result())!!
        val server = JSONObject().put("id", "user-a").put("role", "consultor")
            .put("tenantId", "tenant-a").put("consultantId", "consultant-a")
        assertTrue(snapshot.matches(server))
        server.put("tenantId", "tenant-b")
        assertFalse(snapshot.matches(server))
        server.put("tenantId", "tenant-a").put("consultantId", "consultant-b")
        assertFalse(snapshot.matches(server))
    }
}
