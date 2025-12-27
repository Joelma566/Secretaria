package com.example.service

import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

/**
 * Lädt GebüH-Preislisten aus Ressourcen und stellt Lookups nach Ziffer bereit.
 */
class GebuehCatalog {
    enum class Table(val resourcePath: String) {
        SELBSTZAHLER_MIN("/GebüH/selbstzahler_mindestsatz.csv"),
        SELBSTZAHLER_MAX("/GebüH/selbstzahler_hoechstsatz.csv"),
        PKV_SCHWELLENWERT("/GebüH/pkv_schwellenwert.csv"),
        ZUSATZ_SCHWELLENWERT("/GebüH/zusatzversicherung_schwellenwert.csv"),
        BEIHILFE_MIN("/GebüH/beihilfe_min_kotlin.csv"),
        BEIHILFE_MAX("/GebüH/beihilfe_max_kotlin.csv")
    }

    data class Entry(val code: String, val description: String, val price: Double)

    private val caches: MutableMap<Table, Map<String, Entry>> = mutableMapOf()

    fun find(table: Table, codeRaw: String): Entry? {
        val code = codeRaw.trim()
        val map = caches.getOrPut(table) { load(table) }
        return map[code]
    }

    /**
     * Einfache Suche über Code oder Beschreibung in allen Tabellen.
     * Für UI-Listen ist das ausreichend schnell, da die CSVs klein sind.
     */
    fun search(query: String?, limit: Int = 200): List<Entry> {
        val q = (query ?: "").trim()
        val allMaps = Table.values().map { t -> caches.getOrPut(t) { load(t) } }
        val seq = allMaps.asSequence().flatMap { it.values.asSequence() }.distinctBy { it.code }
        if (q.isBlank()) return seq.take(limit).toList()
        val qLower = q.lowercase()
        return seq.filter { e ->
            e.code.lowercase().contains(qLower) || e.description.lowercase().contains(qLower)
        }.take(limit).toList()
    }

    fun getAllEntries(): List<Pair<String, String>> {
        // Wir nehmen eine beliebige Tabelle (z.B. Selbstzahler_Min), um alle Ziffern und Beschreibungen zu bekommen
        val table = Table.SELBSTZAHLER_MIN
        val map = caches.getOrPut(table) { load(table) }
        return map.values.map { it.code to it.description }
    }

    private fun load(table: Table): Map<String, Entry> {
        val isr = GebuehCatalog::class.java.getResourceAsStream(table.resourcePath)
            ?: throw IllegalStateException("Ressource nicht gefunden: ${table.resourcePath}")
        InputStreamReader(isr, StandardCharsets.UTF_8).use { reader ->
            BufferedReader(reader).use { br ->
                val out = mutableMapOf<String, Entry>()
                var lineNo = 0
                br.lineSequence().forEach { line ->
                    lineNo++
                    if (lineNo == 1) return@forEach // Header "nummer,beschreibung,preis"
                    if (line.isBlank()) return@forEach
                    val parts = splitCsv(line)
                    if (parts.size < 3) return@forEach
                    val code = parts[0].trim()
                    val desc = parts[1].trim()
                    val price = parts[2].trim().replace(',', '.').toDoubleOrNull() ?: return@forEach
                    out[code] = Entry(code, desc, price)
                }
                return out
            }
        }
    }

    private fun splitCsv(line: String): List<String> {
        // Erkennt Komma oder Semikolon als Trenner
        return if (line.contains(';')) line.split(';') else line.split(',')
    }
}
