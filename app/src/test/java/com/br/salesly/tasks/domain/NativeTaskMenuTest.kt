package com.br.salesly.tasks.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeTaskMenuTest {
    @Test fun consultantSeesPersonalRoutesOnly() {
        val paths = NativeTaskMenu.items("consultor", "ordinary").map { it.path }
        assertEquals("/app/tasks", paths.first())
        assertTrue("/app/suggestions" in paths)
        assertTrue("/app/customers" in paths)
        assertFalse("/app/company" in paths)
        assertFalse("/app/consultants" in paths)
    }

    @Test fun managerSeesTeamButNotConsultantSuggestions() {
        val paths = NativeTaskMenu.items("gestor", "ordinary").map { it.path }
        assertTrue("/app/company" in paths)
        assertTrue("/app/consultants" in paths)
        assertFalse("/app/suggestions" in paths)
    }

    @Test fun companyRolesKeepTheirPanelsAndTasks() {
        assertTrue(NativeTaskMenu.items("master", "ordinary").any { it.path == "/app/company-home" })
        assertTrue(NativeTaskMenu.items("empresa", "ordinary").any { it.path == "/app/team-home" })
        assertTrue(NativeTaskMenu.items("master", "ordinary").any { it.path == "/app/tasks" })
    }

    @Test fun subscriptionsUsesSameConsultantAllowlistAsWeb() {
        assertFalse(NativeTaskMenu.items("consultor", "ordinary").any { it.path == "/app/subscriptions-admin" })
        assertTrue(NativeTaskMenu.items("consultor", "794ad41b-b03b-40e3-93f8-10defd2501cb")
            .any { it.path == "/app/subscriptions-admin" })
    }
}
