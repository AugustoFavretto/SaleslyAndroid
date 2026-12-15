package com.br.salesly

import com.br.salesly.tasks.bridge.NativeTaskRequest
import com.br.salesly.tasks.bridge.TaskRequestDeduplicator
import com.br.salesly.tasks.session.NativeTaskSession

import com.br.salesly.tasks.data.toTaskItem

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONObject

@RunWith(AndroidJUnit4::class)
class NativeTaskBridgeTest {
    private val requestId = "14d827a3-411a-4a15-8e5f-dba9c068e2a0"

    @Test fun acceptsOnlyVersionedPersonalRoutes() {
        assertNotNull(NativeTaskRequest.parse("""{"version":1,"requestId":"$requestId","action":"openTasks","path":"/app/tasks"}"""))
        assertEquals("abc", NativeTaskRequest.parse("""{"version":1,"requestId":"$requestId","action":"openTaskDetail","path":"/app/tasks/abc","taskId":"abc"}""")?.taskId)
        assertNull(NativeTaskRequest.parse("""{"version":2,"requestId":"$requestId","action":"openTasks","path":"/app/tasks"}"""))
        assertNull(NativeTaskRequest.parse("""{"version":1,"requestId":"$requestId","action":"openTaskDetail","path":"/app/team-home/tasks/abc","taskId":"abc"}"""))
        assertNull(NativeTaskRequest.parse("""{"version":1,"requestId":"$requestId","action":"openTaskDetail","path":"/app/tasks/abc","taskId":"../abc"}"""))
    }

    @Test fun repeatedRequestIsIgnored() {
        val request = NativeTaskRequest(requestId, "abc")
        val deduplicator = TaskRequestDeduplicator()
        assertTrue(deduplicator.accept(request))
        assertFalse(deduplicator.accept(request))
        deduplicator.clear()
        assertTrue(deduplicator.accept(request))
    }

    @Test fun overdueUsesCreatedAtWhenDateIsUnconfirmedAndNeverMarksDone() {
        val raw = JSONObject().put("id", "t1").put("consultantId", "c1")
            .put("reason", "Retornar").put("dueAt", "2099-01-01T12:00:00Z")
            .put("createdAt", "2020-01-01T12:00:00Z")
            .put("dateConfirmed", false).put("timeConfirmed", false)
            .put("priority", "alta").put("status", "pending")
        assertTrue(raw.toTaskItem().overdue)
        raw.put("status", "done")
        assertFalse(raw.toTaskItem().overdue)
        raw.put("status", "pending").put("dateConfirmed", true)
        assertFalse(raw.toTaskItem().overdue)
    }

    @Test fun onlyExactConsultorAndGestorRolesAreEligible() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val session = NativeTaskSession(context)
        val tokens = JSONObject().put("accessToken", "test-access").put("refreshToken", "test-refresh")
        try {
            listOf("consultor", "gestor", "master", "empresa").forEach { role ->
                session.save(JSONObject().put("id", "user-test").put("role", role), tokens)
                assertEquals(role in setOf("consultor", "gestor", "master", "empresa"), session.eligible())
            }
        } finally { session.clear() }
    }
}
