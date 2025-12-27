package com.example.service

import com.example.model.*
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import kotlin.system.exitProcess

@Serializable
data class ChatMessage(val role: String, val content: String)

@Serializable
data class ChatRequest(val model: String, val messages: List<ChatMessage>, val temperature: Double = 0.0)

@Serializable
data class AIAnalysisResult(
    val insuranceType: String,
    val icd10Codes: List<ICD10Code>,
    val gebuehCodes: List<String>
)

class MedicalAIService {
    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private val apiKey: String = System.getenv("OPEN_AI_CHATGPT_KEY") ?: run {
        System.err.println("FEHLER: Die Umgebungsvariable 'OPEN_AI_CHATGPT_KEY' wurde nicht gefunden.")
        System.err.println("Bitte setzen Sie den API-Key in Ihrem System oder Ihrer IDE-Konfiguration, damit die Anwendung ordnungsgemäß funktioniert.")
        exitProcess(1)
    }

    suspend fun analyze(text: String, gebuehCatalog: GebuehCatalog): MedicalAnalysisResponse {
        if (text.isBlank()) return MedicalAnalysisResponse("unbekannt", emptyList(), emptyList())

        val catalogEntries = gebuehCatalog.getAllEntries()
        val catalogContext = catalogEntries.joinToString("\n") { "${it.first}: ${it.second}" }

        try {
            val response: HttpResponse = client.post("https://api.openai.com/v1/chat/completions") {
                header(HttpHeaders.Authorization, "Bearer $apiKey")
                contentType(ContentType.Application.Json)
                setBody(ChatRequest(
                    model = "gpt-4o",
                    messages = listOf(
                        ChatMessage("system", """
                            Du bist ein hochpräziser medizinischer Kodier-Assistent für eine Heilpraktiker-Praxis in Deutschland.
                            Deine Aufgabe ist es, Patientennotizen zu analysieren und passende ICD-10 Diagnosen sowie GebüH (Gebührenverzeichnis für Heilpraktiker) Leistungen vorzuschlagen.

                            ### ABSOLUTE UND STRIKTE REGELN FÜR GEBÜH (VERBOT VON HALLUZINATIONEN):
                            1. **NUR LESEN**: Du darfst AUSSCHLIESSLICH Ziffern (Codes) verwenden, die in der unten stehenden Liste "VERFÜGBARE GEBÜH-LISTE" enthalten sind.
                            2. **KEIN ERFINDEN**: Es ist STRENGSTENS VERBOTEN, Leistungen, Ziffern oder Beschreibungen zu erfinden, zu ergänzen oder zu vervollständigen, die nicht EXAKT so in der Liste stehen.
                            3. **KEINE ANALOGIEN**: Wenn eine Behandlung (z.B. "Kiefertherapie" oder "Mikronährstoffe") NICHT in der Liste steht, darfst du sie NICHT kodieren. Erfinde keinen Ersatz.
                            4. **STRIKTE FILTRATION**: Wenn du im Text eine Therapie findest, die nicht in der bereitgestellten Liste steht, ignoriere diese Therapie für die GebüH-Vorschläge komplett.
                            5. **NUR CODES**: Gib für jede gefundene Übereinstimmung NUR den Code (die Ziffer) aus der Liste zurück.

                            ### SCHRITTE:
                            1. Identifiziere den Versicherungstyp: 'Selbstzahler', 'Privatversicherung', 'Beihilfe', 'Zusatzversicherung'. Standard: 'Privatversicherung'.
                            2. Extrahiere ICD-10-GM Codes für die genannten Symptome/Diagnosen.
                            3. Vergleiche die genannten Therapien mit der "VERFÜGBARE GEBÜH-LISTE". Nur exakte oder fachlich eindeutige Entsprechungen auswählen.

                            ### VERFÜGBARE GEBÜH-LISTE (DEINE EINZIGE QUELLE):
                            $catalogContext
                            
                            Antworte ausschließlich im JSON Format:
                            {
                              "insuranceType": "String",
                              "icd10Codes": [{"code": "...", "description": "..."}],
                              "gebuehCodes": ["Code1", "Code2"]
                            }
                        """.trimIndent()),
                        ChatMessage("user", "Text: $text")
                    )
                ))
            }

            val jsonResponse = response.body<JsonObject>()
            var content = jsonResponse["choices"]?.jsonArray?.get(0)?.jsonObject?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.content ?: ""
            content = content.replace("```json", "").replace("```", "").trim()

            val aiResult = Json.decodeFromString<AIAnalysisResult>(content)
            
            // Preise nachschlagen
            val table = when (aiResult.insuranceType) {
                "Selbstzahler" -> GebuehCatalog.Table.SELBSTZAHLER_MAX // Default auf Max, oder Logik für Min/Max
                "Beihilfe" -> GebuehCatalog.Table.BEIHILFE_MAX
                "Zusatzversicherung" -> GebuehCatalog.Table.ZUSATZ_SCHWELLENWERT
                else -> GebuehCatalog.Table.PKV_SCHWELLENWERT
            }
            
            // Wenn der User explizit "Mindestsatz" oder "Höchstsatz" sagt, könnten wir das verfeinern
            val refinedTable = if (aiResult.insuranceType == "Selbstzahler") {
                if (text.contains("Mindestsatz", ignoreCase = true)) GebuehCatalog.Table.SELBSTZAHLER_MIN
                else GebuehCatalog.Table.SELBSTZAHLER_MAX
            } else if (aiResult.insuranceType == "Beihilfe") {
                if (text.contains("Mindestsatz", ignoreCase = true)) GebuehCatalog.Table.BEIHILFE_MIN
                else GebuehCatalog.Table.BEIHILFE_MAX
            } else table

            val gebuehProposals = aiResult.gebuehCodes.distinct().mapNotNull { code ->
                gebuehCatalog.find(refinedTable, code)?.let { entry ->
                    GebuehProposal(entry.code, entry.description, entry.price)
                }
            }

            return MedicalAnalysisResponse(
                insuranceType = aiResult.insuranceType,
                icd10Codes = aiResult.icd10Codes,
                gebuehProposals = gebuehProposals
            )

        } catch (e: Exception) {
            println("Fehler bei der KI-Anfrage: ${e.message}")
            return MedicalAnalysisResponse("Fehler", emptyList(), emptyList())
        }
    }

    suspend fun searchICD10(text: String): List<ICD10Code> {
        // Behalte die alte Methode für Kompatibilität oder leite sie auf analyze um
        return analyze(text, GebuehCatalog()).icd10Codes
    }
}
