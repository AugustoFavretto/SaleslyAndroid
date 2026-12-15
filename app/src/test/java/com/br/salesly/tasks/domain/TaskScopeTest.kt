package com.br.salesly.tasks.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TaskScopeTest {
    @Test fun companyScopeMatchesTeamContract() {
        assertEquals("&scope=mine", TaskScope("empresa").query)
        assertEquals("&scope=team", TaskScope("empresa", "team").query)
        assertEquals("&scope=team&consultantId=c1", TaskScope("empresa", "c1").query)
    }

    @Test fun masterTeamOmitsScopeAndConsultant() {
        assertEquals("&scope=mine", TaskScope("master").query)
        assertEquals("", TaskScope("master", "team").query)
        assertEquals("&consultantId=c1", TaskScope("master", "c1").query)
    }
}
