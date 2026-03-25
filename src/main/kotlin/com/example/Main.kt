package com.example

import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.*
import io.ktor.server.request.*
import io.ktor.server.routing.*
import io.ktor.server.response.*
import io.ktor.server.http.content.*
import com.example.model.*
import com.example.service.*

fun main() {
    println("Starte Medical AI Service...")
    val icdService = try {
        MedicalAIService()
    } catch (e: Exception) {
        println("Fehler beim Initialisieren des MedicalAIService: ${e.message}")
        return
    }
    
    println("Initialisiere Gebührenkatalog...")
    val gebuehCatalog = GebuehCatalog()
    
    val port = System.getenv("PORT")?.toInt() ?: 8084
    println("Starte Ktor Server auf Port $port...")
    embeddedServer(Netty, port = port, host = "0.0.0.0") {
        println("Ktor Modul wird geladen...")
        module(icdService, gebuehCatalog)
    }.start(wait = true)
}

fun Application.module(icdService: MedicalAIService, gebuehCatalog: GebuehCatalog) {
    install(ContentNegotiation) {
        json()
    }
    install(CORS) {
        anyHost()
    }
    
    routing {
        staticResources("/", "static", index = "index.html")
        
        get("/api/version") {
            call.respond(mapOf("version" to "1.0.0"))
        }

        route("/api") {
            post("/patient/entry") {
                try {
                    val entry = call.receive<PatientEntry>()
                    val analysis = icdService.analyze(entry.text, gebuehCatalog)
                    call.respond(analysis)
                } catch (e: Exception) {
                    call.respond(HttpStatusCode.InternalServerError, mapOf("status" to "error", "message" to (e.message ?: "Unknown error")))
                }
            }
            
            get("/icd10/search") {
                val query: String = call.parameters["query"] ?: ""
                val results: List<ICD10Code> = icdService.searchICD10(query)
                call.respond(results)
            }

            get("/gebueh/search") {
                val query = call.parameters["query"]
                val results = gebuehCatalog.search(query)
                call.respond(results)
            }
        }
    }
}
