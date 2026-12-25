package com.br.salesly.push

import org.junit.Assert.assertEquals
import org.junit.Test

class PushDestinationTest {
    private fun route(vararg fields: Pair<String, String>) =
        PushDestination.from(mapOf(*fields)) { it.path.takeIf { path -> path == "/app/tasks" } }

    @Test fun preservesLegacyTrialAndNewWebRoutes() {
        val plan = "https://salesly.com.br/app/settings/plan"
        assertEquals(PushDestination.Web(plan), route("type" to "trial_ending_without_card", "url" to plan))
        val customers = "https://salesly.com.br/app/customers?search=Jo%C3%A3o#list"
        assertEquals(PushDestination.Web(customers), route("type" to "new", "destination" to "webview", "url" to customers))
    }

    @Test fun delegatesNativeLinksAndPreservesLegacyTasks() {
        val id = "123e4567-e89b-42d3-a456-426614174000"
        assertEquals(PushDestination.OverdueTask(id), route("type" to "task_overdue", "taskId" to id))
        assertEquals(PushDestination.Native("/app/tasks"),
            route("destination" to "native", "deepLink" to "https://salesly.com.br/app/tasks"))
        assertEquals(PushDestination.Home,
            route("destination" to "native", "deepLink" to "https://salesly.com.br/app/settings/plan"))
    }

    @Test fun rejectsExternalAndInvalidDestinations() {
        val invalidUrls = listOf(
            "http://salesly.com.br/app", "https://salesly.com.br.example.org/app",
            "https://salesly.com.br:444/app", "https://user@salesly.com.br/app",
            "https://salesly.com.br/apple", "https://salesly.com.br/app/%2e%2e/login",
            "https://salesly.com.br/app/%2Flogin", "https://salesly.com.br/app/%5Cfoo"
        )
        invalidUrls.forEach { assertEquals(it, PushDestination.Home, route("url" to it)) }
        assertEquals(PushDestination.Home, route("destination" to "unknown", "url" to "https://salesly.com.br/app"))
    }
}
