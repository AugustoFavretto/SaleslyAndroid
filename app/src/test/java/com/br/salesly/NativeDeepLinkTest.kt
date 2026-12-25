package com.br.salesly

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NativeDeepLinkTest {
    @Test fun acceptsThePublishedScreenPaths() {
        val paths = listOf(
            "/login", "/cadastro", "/onboarding", "/app/connections", "/app/salete",
            "/app/activities", "/app/new-task", "/app/tasks", "/app/tasks/abc-123"
        )
        for (path in paths) {
            assertEquals(path, NativeDeepLink.path("https://salesly.com.br$path?from=share"))
        }
    }

    @Test fun rejectsOtherOriginsAndUnrecognizedPaths() {
        val links = listOf(
            "http://salesly.com.br/app/salete",
            "https://salesly.com.br.example.com/app/salete",
            "https://user@salesly.com.br/app/salete",
            "https://salesly.com.br:444/app/salete",
            "https://salesly.com.br/app/salete/inbox",
            "https://salesly.com.br/app/tasks/%2Fabc",
            "https://salesly.com.br/app/tasks/../salete",
            "https://salesly.com.br/app/settings"
        )
        for (link in links) assertNull(link, NativeDeepLink.path(link))
    }
}
