package com.br.salesly.tasks.domain

internal object NativeTaskMenu {
    private val subscriptionAdmins = setOf(
        "794ad41b-b03b-40e3-93f8-10defd2501cb",
        "911d6bf3-44be-4a98-a383-16f57db474bb"
    )

    fun items(role: String, consultantId: String): List<NativeMenuItem> {
        if (role !in setOf("admin_global", "master", "owner", "empresa", "gestor", "consultor", "individual")) return emptyList()
        return buildList {
            add(NativeMenuItem("Início", "/app/tasks"))
            if (role == "empresa") add(NativeMenuItem("Minha equipe", "/app/team-home"))
            if (role == "master") add(NativeMenuItem("Minha empresa", "/app/company-home"))
            add(NativeMenuItem("Clientes", "/app/customers"))
            if (role == "consultor") add(NativeMenuItem("Sugestões IA", "/app/suggestions"))
            add(NativeMenuItem("Agendadas", "/app/scheduled-messages"))
            add(NativeMenuItem("Follow-up", "/app/follow-up-cadence"))
            add(NativeMenuItem("Autoatendimento", "/app/auto-attendance"))
            add(NativeMenuItem("Métricas", "/app/metrics"))
            if (consultantId in subscriptionAdmins) add(NativeMenuItem("Assinaturas", "/app/subscriptions-admin"))
            if (role == "gestor") {
                add(NativeMenuItem("Empresa", "/app/company", "equipe"))
                add(NativeMenuItem("Consultores", "/app/consultants", "equipe"))
            }
            add(NativeMenuItem("Configurações", "/app/settings", "configurações"))
        }
    }
}
