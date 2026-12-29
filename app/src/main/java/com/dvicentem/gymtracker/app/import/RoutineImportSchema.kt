package com.dvicentem.gymtracker.app.import

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/**
 * Format accepted by routine import, modeled on a flexible JSON/CSV reader (same approach other
 * gym-tracking apps use for pasted/exported plans): field names are matched against alias lists
 * in Spanish and English rather than a single fixed key, so a hand-written, LLM-generated or
 * another-app's export can be imported without the user reshaping it first.
 *
 * JSON shapes accepted (checked in this order):
 * - `{ "name": "...", "exercises": [ {...}, ... ] }` — one routine.
 * - `{ "routines": [ { "name": "...", "exercises": [...] }, ... ] }` — several routines.
 * - `[ { "name": "...", "exercises": [...] }, ... ]` — a bare array of routines.
 * - `[ {exercise}, {exercise}, ... ]` or `["Squat", "Bench press", ...]` — a bare array of
 *   exercises with no routine name, imported as a single unnamed routine.
 *
 * Each exercise object is matched for a name plus `sets`/`reps`/`weight` (any alias, see the key
 * lists below). `weight` is assumed to be kg unless the value or the exercise/routine carries a
 * `unit`/`unidad` field saying `lb`/`lbs`/`libras`, in which case it is converted to kg.
 *
 * If the input isn't valid JSON (or none of the above shapes match), it falls back to CSV: the
 * separator (`,`, `;` or tab) is picked by whichever splits the header line into the most
 * columns, and columns are matched against the same alias lists by header name.
 */
data class ImportedExercise(
    val name: String,
    val targetWeightKg: Double,
    val targetReps: Int,
    val targetSets: Int
)

data class ImportedRoutine(val name: String, val exercises: List<ImportedExercise>)

data class RoutineImportResult(
    val routines: List<ImportedRoutine>,
    /** Exercise rows that had a name but were dropped for missing/invalid reps or sets. */
    val skippedExerciseNames: List<String>
)

private val ROUTINE_NAME_KEYS = listOf("name", "routine", "title", "nombre", "rutina", "workout")
private val ROUTINE_LIST_KEYS = listOf("routines", "rutinas", "plan", "workouts", "days", "dias")
private val EXERCISE_LIST_KEYS = listOf("exercises", "items", "ejercicios", "movements")
private val EXERCISE_NAME_KEYS = listOf("name", "exercise", "ejercicio", "movement", "title", "nombre")
private val SETS_KEYS = listOf("sets", "series", "setcount")
private val REPS_KEYS = listOf("reps", "repetitions", "repeticiones", "rep")
private val WEIGHT_KEYS = listOf("weight", "weightkg", "kg", "peso", "carga")
private val WEIGHT_LB_KEYS = listOf("weightlb", "weightlbs", "lb", "lbs", "libras")
private val UNIT_KEYS = listOf("unit", "units", "unidad")
private const val UNNAMED_ROUTINE = "Rutina importada"
private const val LB_PER_KG = 2.20462

fun parseRoutineImport(raw: String): RoutineImportResult {
    for (candidate in jsonCandidates(raw)) {
        val element = runCatching { Json.parseToJsonElement(candidate) }.getOrNull() ?: continue
        val fromJson = parseJson(element) ?: continue
        return fromJson
    }
    return parseCsv(raw)
}

private fun jsonCandidates(raw: String): List<String> {
    val text = raw.trim()
    val candidates = mutableListOf(text)
    val fenced = Regex("```(?:json)?\\s*([\\s\\S]*?)```").find(text)
    if (fenced != null) candidates.add(fenced.groupValues[1].trim())
    for ((open, close) in listOf('{' to '}', '[' to ']')) {
        val start = text.indexOf(open)
        val end = text.lastIndexOf(close)
        if (start in 0 until end) candidates.add(text.substring(start, end + 1))
    }
    return candidates
}

private fun parseJson(element: JsonElement): RoutineImportResult? = when (element) {
    is JsonObject -> {
        val routineList = value(element, ROUTINE_LIST_KEYS)?.takeIf { it is JsonArray }?.jsonArray
        if (routineList != null) {
            buildResult(routineList.mapNotNull { it.jsonObjectOrNull()?.let(::readRoutine) })
        } else {
            readRoutine(element)?.let { buildResult(listOf(it)) }
        }
    }

    is JsonArray -> {
        val objects = element.mapNotNull { it.jsonObjectOrNull() }
        when {
            element.isEmpty() -> null
            objects.size == element.size && objects.all { value(it, EXERCISE_LIST_KEYS) != null } ->
                buildResult(objects.mapNotNull(::readRoutine))

            objects.size == element.size -> readExercises(element)?.let {
                buildResult(listOf(ImportedRoutine(UNNAMED_ROUTINE, it.routine)), it.skipped)
            }

            element.all { it is JsonPrimitive && it.contentOrNull != null } ->
                buildResult(
                    listOf(
                        ImportedRoutine(
                            UNNAMED_ROUTINE,
                            element.map { fallbackExercise(it.jsonPrimitive.content) }
                        )
                    )
                )

            else -> null
        }
    }

    else -> null
}

private fun buildResult(routines: List<ImportedRoutine>, skipped: List<String> = emptyList()) =
    RoutineImportResult(routines.filter { it.exercises.isNotEmpty() }, skipped)

private fun readRoutine(obj: JsonObject): ImportedRoutine? {
    val list = value(obj, EXERCISE_LIST_KEYS)?.jsonArrayOrNull() ?: return null
    val name = stringValue(obj, ROUTINE_NAME_KEYS).ifBlank { UNNAMED_ROUTINE }
    val isLb = isLbUnit(value(obj, UNIT_KEYS))
    return ImportedRoutine(name, list.mapNotNull { readExercise(it, isLb) })
}

private class ExercisesWithSkips(val routine: List<ImportedExercise>, val skipped: List<String>)

private fun readExercises(array: JsonArray): ExercisesWithSkips? {
    val skipped = mutableListOf<String>()
    val routine = array.mapNotNull { element ->
        val obj = element.jsonObjectOrNull() ?: return@mapNotNull null
        val exercise = readExercise(obj, isLb = false)
        if (exercise != null) return@mapNotNull exercise
        stringValue(obj, EXERCISE_NAME_KEYS).takeIf { it.isNotBlank() }?.let(skipped::add)
        null
    }
    return if (routine.isEmpty() && skipped.isEmpty()) null else ExercisesWithSkips(routine, skipped)
}

private fun readExercise(element: JsonElement, isLb: Boolean): ImportedExercise? {
    val obj = element.jsonObjectOrNull() ?: return null
    val name = stringValue(obj, EXERCISE_NAME_KEYS)
    if (name.isBlank()) return null
    val reps = intValue(obj, REPS_KEYS)?.coerceIn(1, 99) ?: return null
    val sets = intValue(obj, SETS_KEYS)?.coerceIn(1, 99) ?: return null
    val weightKg = weightValue(obj, isLb || isLbUnit(value(obj, UNIT_KEYS)))
    return ImportedExercise(name, weightKg, reps, sets)
}

private fun fallbackExercise(name: String) = ImportedExercise(name.trim(), 0.0, 10, 3)

private fun weightValue(obj: JsonObject, isLb: Boolean): Double {
    val kg = doubleValue(obj, WEIGHT_KEYS)
    if (kg != null) return (if (isLb) kg / LB_PER_KG else kg).coerceIn(0.0, 99.9).round1()
    val lb = doubleValue(obj, WEIGHT_LB_KEYS) ?: return 0.0
    return (lb / LB_PER_KG).coerceIn(0.0, 99.9).round1()
}

private fun isLbUnit(element: JsonElement?): Boolean {
    val text = (element as? JsonPrimitive)?.contentOrNull ?: return false
    return Regex("^(lb|lbs|libras?)$", RegexOption.IGNORE_CASE).matches(text.trim())
}

private fun value(obj: JsonObject, keys: List<String>): JsonElement? {
    for (key in keys) {
        obj.entries.firstOrNull { normalizeKey(it.key) == key }?.let { return it.value }
    }
    return null
}

private fun stringValue(obj: JsonObject, keys: List<String>): String =
    (value(obj, keys) as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

private fun intValue(obj: JsonObject, keys: List<String>): Int? {
    val primitive = value(obj, keys) as? JsonPrimitive ?: return null
    primitive.intOrNull?.let { return it }
    return Regex("\\d+").find(primitive.content)?.value?.toIntOrNull()
}

private fun doubleValue(obj: JsonObject, keys: List<String>): Double? {
    val primitive = value(obj, keys) as? JsonPrimitive ?: return null
    primitive.doubleOrNull?.let { return it }
    return Regex("\\d+(?:[.,]\\d+)?").find(primitive.content)
        ?.value?.replace(',', '.')?.toDoubleOrNull()
}

private fun JsonElement.jsonObjectOrNull(): JsonObject? = this as? JsonObject
private fun JsonElement.jsonArrayOrNull(): JsonArray? = this as? JsonArray

private val ACCENT_FOLD = mapOf(
    'á' to 'a', 'à' to 'a', 'ä' to 'a', 'â' to 'a',
    'é' to 'e', 'è' to 'e', 'ë' to 'e', 'ê' to 'e',
    'í' to 'i', 'ì' to 'i', 'ï' to 'i', 'î' to 'i',
    'ó' to 'o', 'ò' to 'o', 'ö' to 'o', 'ô' to 'o',
    'ú' to 'u', 'ù' to 'u', 'ü' to 'u', 'û' to 'u',
    'ñ' to 'n'
)

private fun normalizeKey(key: String): String =
    key.lowercase().map { ACCENT_FOLD[it] ?: it }.filter { it.isLetterOrDigit() }.joinToString("")

private fun Double.round1(): Double = Math.round(this * 10) / 10.0

// --- CSV fallback: same alias lists as JSON, columns matched by normalized header name. ---

private fun parseCsv(raw: String): RoutineImportResult {
    val rows = csvRows(raw)
    if (rows.size < 2) return RoutineImportResult(emptyList(), emptyList())
    val header = rows.first().map(::normalizeKey)
    fun col(keys: List<String>) = header.indexOfFirst { it in keys }

    val routineCol = col(ROUTINE_NAME_KEYS)
    val nameCol = col(EXERCISE_NAME_KEYS)
    val setsCol = col(SETS_KEYS)
    val repsCol = col(REPS_KEYS)
    val weightCol = col(WEIGHT_KEYS)
    val isLb = header.any { it in WEIGHT_LB_KEYS }
    if (nameCol < 0 || setsCol < 0 || repsCol < 0) return RoutineImportResult(emptyList(), emptyList())

    fun cell(row: List<String>, index: Int) = row.getOrElse(index) { "" }

    val order = mutableListOf<String>()
    val grouped = mutableMapOf<String, MutableList<ImportedExercise>>()
    val skipped = mutableListOf<String>()
    for (row in rows.drop(1)) {
        val name = cell(row, nameCol).trim()
        if (name.isBlank()) continue
        val reps = Regex("\\d+").find(cell(row, repsCol))?.value?.toIntOrNull()?.coerceIn(1, 99)
        val sets = Regex("\\d+").find(cell(row, setsCol))?.value?.toIntOrNull()?.coerceIn(1, 99)
        if (reps == null || sets == null) {
            skipped.add(name)
            continue
        }
        val weightRaw = if (weightCol >= 0) cell(row, weightCol) else ""
        val weightKg = Regex("\\d+(?:[.,]\\d+)?").find(weightRaw)?.value?.replace(',', '.')
            ?.toDoubleOrNull()?.let { if (isLb) it / LB_PER_KG else it }?.coerceIn(0.0, 99.9)?.round1() ?: 0.0
        val routineName = (if (routineCol >= 0) cell(row, routineCol).trim() else "").ifBlank { UNNAMED_ROUTINE }
        val exercises = grouped.getOrPut(routineName) { order.add(routineName); mutableListOf() }
        exercises.add(ImportedExercise(name, weightKg, reps, sets))
    }
    return RoutineImportResult(order.map { ImportedRoutine(it, grouped[it].orEmpty()) }, skipped)
}

private fun csvRows(raw: String): List<List<String>> {
    val lines = raw.split(Regex("\\r?\\n")).map { it.trim() }.filter { it.isNotEmpty() }
    if (lines.isEmpty()) return emptyList()
    val separator = listOf(',', ';', '\t').maxBy { lines.first().count { c -> c == it } }
    return lines.map { splitCsvLine(it, separator) }
}

private fun splitCsvLine(line: String, separator: Char): List<String> {
    val cells = mutableListOf<String>()
    val cell = StringBuilder()
    var quoted = false
    for (c in line) {
        when {
            c == '"' -> quoted = !quoted
            c == separator && !quoted -> {
                cells.add(cell.toString().trim())
                cell.clear()
            }

            else -> cell.append(c)
        }
    }
    cells.add(cell.toString().trim())
    return cells
}
