package app.pokeplan.app.storage

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal fun <T> unwound(serializer: KSerializer<T>, json: Json, before: T, after: T, now: T): T {
    val merged = unwind(
        json.encodeToJsonElement(serializer, before),
        json.encodeToJsonElement(serializer, after),
        json.encodeToJsonElement(serializer, now),
    ) ?: return now
    return json.decodeFromJsonElement(serializer, merged)
}

private fun unwind(before: JsonElement?, after: JsonElement?, now: JsonElement?): JsonElement? = when {
    before == after -> now
    after == now -> before
    before is JsonObject && after is JsonObject && now is JsonObject ->
        JsonObject((now.keys + before.keys).mapNotNull { key -> unwind(before[key], after[key], now[key])?.let { key to it } }.toMap())
    before is JsonArray && after is JsonArray && now is JsonArray -> unwindRows(before, after, now)
    else -> now
}

private fun id(row: JsonElement): String? = ((row as? JsonObject)?.get("id") as? JsonPrimitive)?.content

private fun unwindRows(before: JsonArray, after: JsonArray, now: JsonArray): JsonArray {
    if (listOf(before, after, now).all { list -> list.all { id(it) != null } }) {
        val was = before.associateBy { id(it)!! }
        val did = after.associateBy { id(it)!! }
        val kept = now.mapNotNull { row -> id(row)!!.let { key -> unwind(was[key], did[key], row) } }.toMutableList()
        val present = now.mapTo(mutableSetOf()) { id(it)!! }
        before.forEachIndexed { index, row ->
            val key = id(row)!!
            if (key !in present && key !in did) {
                val previous = before.take(index).asReversed().firstNotNullOfOrNull { earlier -> kept.indexOfFirst { id(it) == id(earlier) }.takeIf { it >= 0 } }
                kept.add(if (previous == null) 0 else previous + 1, row)
            }
        }
        return JsonArray(kept)
    }
    val removed = before.toMutableList().apply { after.forEach { remove(it) } }
    val added = after.toMutableList().apply { before.forEach { remove(it) } }
    val kept = now.toMutableList().apply { added.forEach { remove(it) } }
    removed.forEach { kept.add(before.indexOf(it).coerceAtMost(kept.size), it) }
    return JsonArray(kept)
}
