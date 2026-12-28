package ru.labs.flightsearch.data

import java.text.Normalizer

class CityDirectory(entries: Array<String>) {
    private val cities = entries.associate { line ->
        val (code, city, aliases) = line.split('|')
        code to (city to normalize("$city $aliases"))
    }

    fun city(code: String): String = cities[code]?.first.orEmpty()

    fun matchingCodes(query: String): List<String> {
        if (query.isBlank()) return emptyList()
        val key = normalize(query)
        return cities.filterValues { key.isNotEmpty() && key in it.second }.keys.toList()
    }

    private fun normalize(value: String) = Normalizer.normalize(value.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
}
