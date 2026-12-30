package com.dvicentem.gymtracker.app.import

import com.dvicentem.gymtracker.app.ui.editor.MAX_WEIGHT_KG
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray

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
 * lists below). A bare string in the list is an exercise name with default sets/reps. `weight` is
 * assumed to be kg unless something says pounds, in which case it is converted: the text of the
 * value itself ("100 lb"), then the field name (`peso_lb`), then the `unit`/`unidad` field of the
 * exercise, then that of the routine.
 *
 * If the input isn't valid JSON (or none of the above shapes match), it falls back to CSV: the
 * separator (`,`, `;` or tab) is picked by whichever splits the header line into the most
 * columns, and columns are matched against the same alias lists by header name. A generic header
 * such as `nombre` is the exercise, unless another column already names the exercise.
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
    /** Exercises that had a name but were dropped for missing/invalid reps or sets. */
    val skippedExerciseNames: List<String>
)

private val ROUTINE_NAME_KEYS = listOf("name", "routine", "title", "nombre", "rutina", "workout")
private val ROUTINE_LIST_KEYS = listOf("routines", "rutinas", "plan", "workouts", "days", "dias")
private val EXERCISE_LIST_KEYS = listOf("exercises", "items", "ejercicios", "movements")
private val EXERCISE_NAME_KEYS = listOf("name", "exercise", "ejercicio", "movement", "title", "nombre")
private val SETS_KEYS = listOf("sets", "series", "setcount")
private val REPS_KEYS = listOf("reps", "repetitions", "repeticiones", "rep")
private val WEIGHT_KEYS = listOf("weight", "peso", "carga")
private val WEIGHT_KG_KEYS = listOf("weightkg", "pesokg", "cargakg", "kg", "kgs", "kilos")
private val WEIGHT_LB_KEYS =
    listOf("weightlb", "weightlbs", "pesolb", "pesolbs", "pesolibras", "cargalb", "cargalbs", "lb", "lbs", "libras")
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

            objects.size == element.size || element.all { it is JsonPrimitive && it.contentOrNull != null } ->
                buildResult(listOf(readExercises(UNNAMED_ROUTINE, element, isLb = false)))

            else -> null
        }
    }

    else -> null
}

private class RoutineWithSkips(val routine: ImportedRoutine, val skipped: List<String>)

private fun buildResult(routines: List<RoutineWithSkips>) = RoutineImportResult(
    routines = routines.map { it.routine }.filter { it.exercises.isNotEmpty() },
    skippedExerciseNames = routines.flatMap { it.skipped }
)

private fun readRoutine(obj: JsonObject): RoutineWithSkips? {
    val list = value(obj, EXERCISE_LIST_KEYS)?.jsonArrayOrNull() ?: return null
    val name = stringValue(obj, ROUTINE_NAME_KEYS).ifBlank { UNNAMED_ROUTINE }
    return readExercises(name, list, isLb = isLbUnit(stringValue(obj, UNIT_KEYS)) ?: false)
}

private fun readExercises(routineName: String, array: JsonArray, isLb: Boolean): RoutineWithSkips {
    val skipped = mutableListOf<String>()
    val exercises = array.mapNotNull { element ->
        val obj = element.jsonObjectOrNull()
        val name = if (obj != null) {
            stringValue(obj, EXERCISE_NAME_KEYS)
        } else {
            (element as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
        }
        when {
            name.isBlank() -> null
            obj == null -> fallbackExercise(name)
            else -> readExercise(name, obj, isLb).also { if (it == null) skipped.add(name) }
        }
    }
    return RoutineWithSkips(ImportedRoutine(routineName, exercises), skipped)
}

private fun readExercise(name: String, obj: JsonObject, isLb: Boolean): ImportedExercise? {
    val reps = intValue(obj, REPS_KEYS)?.coerceIn(1, 99) ?: return null
    val sets = intValue(obj, SETS_KEYS)?.coerceIn(1, 99) ?: return null
    val weightKg = readWeightKg(isLbUnit(stringValue(obj, UNIT_KEYS)) ?: isLb) { stringValue(obj, it) }
    return ImportedExercise(name, weightKg, reps, sets)
}

private fun fallbackExercise(name: String) = ImportedExercise(name, 0.0, 10, 3)

/** Shared by JSON and CSV: [text] returns the text under the first of the given keys, or "". */
private fun readWeightKg(isLb: Boolean, text: (List<String>) -> String): Double =
    parseWeightKg(text(WEIGHT_KEYS), isLb)
        ?: parseWeightKg(text(WEIGHT_KG_KEYS), isLb = false)
        ?: parseWeightKg(text(WEIGHT_LB_KEYS), isLb = true)
        ?: 0.0

private fun parseWeightKg(text: String, isLb: Boolean): Double? {
    val match = Regex("(-?\\d+(?:[.,]\\d+)?)\\s*(\\p{L}*)").find(text) ?: return null
    val number = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
    val kg = if (isLbUnit(match.groupValues[2]) ?: isLb) number / LB_PER_KG else number
    return kg.coerceIn(0.0, MAX_WEIGHT_KG).round1()
}

/** Null when the text isn't a known unit, so the caller can fall back to a less specific one. */
private fun isLbUnit(text: String): Boolean? = when (text.trim().lowercase()) {
    "lb", "lbs", "libra", "libras" -> true
    "kg", "kgs", "kilo", "kilos" -> false
    else -> null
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

    // "name", "title" and "nombre" are in both lists, so look for the unambiguous headers first.
    val genericCol = col(ROUTINE_NAME_KEYS.filter { it in EXERCISE_NAME_KEYS })
    val exerciseCol = col(EXERCISE_NAME_KEYS - ROUTINE_NAME_KEYS)
    val nameCol = if (exerciseCol >= 0) exerciseCol else genericCol
    val routineCol = col(ROUTINE_NAME_KEYS - EXERCISE_NAME_KEYS)
        .let { if (it < 0 && exerciseCol >= 0) genericCol else it }
    val setsCol = col(SETS_KEYS)
    val repsCol = col(REPS_KEYS)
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
        val weightKg = readWeightKg(isLbUnit(cell(row, col(UNIT_KEYS))) ?: false) { cell(row, col(it)) }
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
