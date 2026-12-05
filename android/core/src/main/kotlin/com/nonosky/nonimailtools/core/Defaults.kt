package com.nonosky.nonimailtools.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Tunable defaults (regexes, score levels, provider presets, folder names, LLM prompt).
 * They live in `defaults.json` next to this class, not in code, so they can be reviewed
 * and changed without touching the logic.
 */
@Serializable
data class Defaults(
    val heuristics: HeuristicPatterns,
    val scores: ScoreLevels,
    val cleaning: CleaningDefaults,
    val sync: SyncDefaults,
    val llm: LlmDefaults,
    val localAi: com.nonosky.nonimailtools.core.ia.IaLocalDefaults,
    val providers: List<ProviderPreset>,
    val folders: FolderNames,
    val filtro: FiltroDefaults,
    /** Paths of the subscription and the permanent tasks in the web service. */
    val servicio: ServicioDefaults = ServicioDefaults(),
    /** The subscription's AI on the server (`POST /api/ia/v1/clasificar`). */
    val iaNonosky: IaNonoskyDefaults = IaNonoskyDefaults(),
    /** Subscription prices shown in Ajustes → Planes when the service does not send them. */
    val planes: com.nonosky.nonimailtools.core.servicio.Precios = com.nonosky.nonimailtools.core.servicio.Precios("USD", emptyList(), emptyList()),
) {
    fun provider(id: String): ProviderPreset? = providers.firstOrNull { it.id == id }

    /** The preset whose domain list contains the address' domain, if any. */
    fun providerForEmail(email: String): ProviderPreset? {
        val d = com.nonosky.nonimailtools.core.licencias.Dominios.dominioDe(email)
        if (d.isEmpty()) return null
        providers.firstOrNull { d in it.domains }?.let { return it }
        // Country variants of the public families: hotmail.es, outlook.com.mx, yahoo.com.ar…
        if (!com.nonosky.nonimailtools.core.licencias.Dominios.esPersonal(email)) return null
        val family = d.substringBefore('.')
        return providers.firstOrNull { p -> p.domains.any { it.substringBefore('.') == family } }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        val instance: Defaults by lazy { parse(resourceText("defaults.json")) }

        fun parse(text: String): Defaults = json.decodeFromString(serializer(), text)

        internal fun resourceText(name: String): String {
            val stream = Defaults::class.java.getResourceAsStream(name)
                ?: error("Missing bundled resource $name")
            return stream.use { it.readBytes().toString(Charsets.UTF_8) }
        }
    }
}

@Serializable
data class HeuristicPatterns(
    val keepOverride: String,
    val subject: String,
    val from: String,
    val body: String,
)

@Serializable
data class ScoreLevels(
    val contact: Int,
    val protected: Int,
    val promo: Int,
    val automaticBulk: Int,
    val bulk: Int,
    val automatic: Int,
    val person: Int,
)

@Serializable
data class CleaningDefaults(
    val scanMode: String,
    val scanCount: Int,
    val scanDays: Int,
    val hardness: Int,
    val band: Int,
    val maxSamples: Int,
    val sentScanMax: Int,
    val bodyMaxChars: Int,
    val fetchBatch: Int,
)

@Serializable
data class SyncDefaults(
    val fetchBatch: Int,
    val progressEvery: Int,
    val maxErrorSamples: Int,
)

@Serializable
data class LlmDefaults(
    val numCtx: Int,
    val numPredict: Int,
    val prompt: String,
    /** The model answers one category word; the app turns it into a score. */
    val categoryScores: Map<String, Int> = emptyMap(),
)

@Serializable
data class ProviderPreset(
    val id: String,
    val telemetry: String,
    val host: String,
    val port: Int,
    val security: String,
    val domains: List<String>,
    val appPassword: Boolean,
    /** True when the provider offers one-tap Google sign-in (OAuth, XOAUTH2). */
    val googleSignIn: Boolean = false,
    /** Outgoing server, only for unsubscribe e-mails (mailto). Empty host = derived from the IMAP host. */
    val smtpHost: String = "",
    val smtpPort: Int = 465,
    val smtpSecurity: String = "ssl",
)

@Serializable
data class FolderNames(
    val trash: List<String>,
    val sent: List<String>,
)

/** Collective filter (same values as `filtro` in the desktop `defaults.json`). */
@Serializable
data class FiltroDefaults(
    /** Share the decisions taken when cleaning (own switch in Ajustes). */
    val compartir: Boolean,
    /** Use the downloaded sender reputation as a layer of the engine. */
    val reputacion: Boolean,
    val decisionesPath: String,
    val reputacionPath: String,
    val intervalMs: Long,
    val timeoutMs: Int,
    val maxBatch: Int,
    val maxQueue: Int,
    val minN: Int,
    val alto: Int,
    val bajo: Int,
)

/** Subscription and permanent tasks (same paths as the desktop `defaults.json`). */
@Serializable
data class ServicioDefaults(
    val planPath: String = "/api/plan",
    val cubrirPath: String = "/api/suscripcion/cubrir",
    val tareasPath: String = "/api/tareas",
    /** «Mantener funcionando en el servidor»: times a week (Sincronizar also offers 0 = continuous). */
    val vecesSemana: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
    val vecesSemanaDefault: Int = 1,
    /** The automatic cleaning on the server never goes below this hardness. */
    val durezaMin: Int = 30,
    val timeoutMs: Int = 20_000,
)

/** Limits of `POST /api/ia/v1/clasificar`: senders per request, subjects per sender, characters per subject. */
@Serializable
data class IaNonoskyDefaults(
    val path: String = "/api/ia/v1/clasificar",
    val maxItems: Int = 50,
    val maxSubjects: Int = 5,
    val maxChars: Int = 200,
    val timeoutMs: Int = 60_000,
)
