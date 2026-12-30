package com.dvicentem.gymtracker.app.import

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineImportSchemaTest {

    @Test
    fun `single routine with spanish keys`() {
        val raw = """
            {
              "nombre": "Empuje",
              "ejercicios": [
                { "nombre": "Press banca", "series": 4, "repeticiones": 8, "peso": 60 },
                { "nombre": "Press militar", "series": 3, "repeticiones": 10, "peso": 30.5 }
              ]
            }
        """.trimIndent()

        val result = parseRoutineImport(raw)

        assertEquals(1, result.routines.size)
        val routine = result.routines.single()
        assertEquals("Empuje", routine.name)
        assertEquals(
            listOf(
                ImportedExercise("Press banca", 60.0, 8, 4),
                ImportedExercise("Press militar", 30.5, 10, 3)
            ),
            routine.exercises
        )
    }

    @Test
    fun `multiple routines with english keys and lb weight`() {
        val raw = """
            {
              "routines": [
                {
                  "name": "Push day",
                  "unit": "lb",
                  "exercises": [
                    { "exercise": "Bench press", "sets": 4, "reps": 8, "weight": 220 }
                  ]
                },
                {
                  "name": "Pull day",
                  "exercises": [
                    { "exercise": "Pull-up", "sets": 3, "reps": 10, "weight": 0 }
                  ]
                }
              ]
            }
        """.trimIndent()

        val result = parseRoutineImport(raw)

        assertEquals(2, result.routines.size)
        val pushDay = result.routines[0]
        assertEquals("Push day", pushDay.name)
        // 220 lb -> ~99.79 kg
        assertEquals(99.8, pushDay.exercises.single().targetWeightKg, 0.01)
        assertEquals("Pull day", result.routines[1].name)
    }

    @Test
    fun `bare array of exercises becomes one unnamed routine and skips invalid rows`() {
        val raw = """
            [
              { "name": "Squat", "sets": 5, "reps": 5, "weight": 100 },
              { "name": "Incomplete exercise", "sets": 3 }
            ]
        """.trimIndent()

        val result = parseRoutineImport(raw)

        assertEquals(1, result.routines.size)
        assertEquals("Rutina importada", result.routines.single().name)
        assertEquals(1, result.routines.single().exercises.size)
        assertEquals("Squat", result.routines.single().exercises.single().name)
        assertEquals(listOf("Incomplete exercise"), result.skippedExerciseNames)
    }

    @Test
    fun `bare array of exercise names uses defaults`() {
        val result = parseRoutineImport(""" ["Squat", "Deadlift"] """)

        val exercises = result.routines.single().exercises
        assertEquals(listOf("Squat", "Deadlift"), exercises.map { it.name })
        assertTrue(exercises.all { it.targetReps == 10 && it.targetSets == 3 && it.targetWeightKg == 0.0 })
    }

    @Test
    fun `json fenced inside a chat response is extracted`() {
        val raw = """
            Here is your plan:
            ```json
            { "name": "Legs", "exercises": [ { "name": "Squat", "sets": 4, "reps": 6, "weight": 80 } ] }
            ```
            Let me know if you want changes.
        """.trimIndent()

        val result = parseRoutineImport(raw)

        assertEquals("Legs", result.routines.single().name)
        assertEquals("Squat", result.routines.single().exercises.single().name)
    }

    @Test
    fun `csv fallback with spanish headers and semicolon separator`() {
        val raw = """
            rutina;ejercicio;series;repeticiones;peso
            Empuje;Press banca;4;8;60
            Empuje;Press militar;3;10;30,5
            Tiron;Dominadas;3;8;0
        """.trimIndent()

        val result = parseRoutineImport(raw)

        assertEquals(2, result.routines.size)
        val empuje = result.routines.first { it.name == "Empuje" }
        assertEquals(2, empuje.exercises.size)
        assertEquals(30.5, empuje.exercises[1].targetWeightKg, 0.01)
        assertEquals("Tiron", result.routines[1].name)
    }

    @Test
    fun `unparseable input yields an empty result instead of throwing`() {
        val result = parseRoutineImport("not a plan, just some random text")

        assertEquals(emptyList<ImportedRoutine>(), result.routines)
        assertEquals(emptyList<String>(), result.skippedExerciseNames)
    }

    @Test
    fun `weight written as text keeps its own unit`() {
        val raw = """
            {
              "name": "Push",
              "unit": "lb",
              "exercises": [
                { "name": "Bench press", "sets": 3, "reps": 8, "weight": "100 lb" },
                { "name": "Dip", "sets": 3, "reps": 8, "weight": "20 kg" }
              ]
            }
        """.trimIndent()

        val weights = parseRoutineImport(raw).routines.single().exercises.map { it.targetWeightKg }
        val withoutRoutineUnit = parseRoutineImport(raw.replace("\"unit\": \"lb\",", ""))
            .routines.single().exercises.map { it.targetWeightKg }

        assertEquals(listOf(45.4, 20.0), weights)
        assertEquals(listOf(45.4, 20.0), withoutRoutineUnit)
    }

    @Test
    fun `named routine reports the exercises it drops`() {
        val raw = """
            {
              "routines": [
                {
                  "name": "Pierna",
                  "exercises": [
                    { "name": "Sentadilla", "sets": 5, "reps": 5 },
                    { "name": "Prensa", "sets": 3 }
                  ]
                },
                { "name": "Gemelo", "exercises": [ { "name": "Elevaciones", "reps": 15 } ] }
              ]
            }
        """.trimIndent()

        val result = parseRoutineImport(raw)

        assertEquals(listOf("Pierna"), result.routines.map { it.name })
        assertEquals(listOf("Prensa", "Elevaciones"), result.skippedExerciseNames)
    }

    @Test
    fun `named routine with bare exercise names uses defaults`() {
        val routine = parseRoutineImport(""" { "name": "Pierna", "exercises": ["Sentadilla", "Prensa"] } """)
            .routines.single()

        assertEquals("Pierna", routine.name)
        assertEquals(
            listOf(ImportedExercise("Sentadilla", 0.0, 10, 3), ImportedExercise("Prensa", 0.0, 10, 3)),
            routine.exercises
        )
    }

    @Test
    fun `csv with a name column and no routine column is a single routine`() {
        val result = parseRoutineImport("nombre,series,reps,peso\nPress banca,3,8,50\nFondos,3,10,0")

        val routine = result.routines.single()
        assertEquals("Rutina importada", routine.name)
        assertEquals(listOf("Press banca", "Fondos"), routine.exercises.map { it.name })
    }

    @Test
    fun `csv tells the routine from the exercise whatever the column order`() {
        val exerciseFirst = parseRoutineImport("nombre,rutina,series,reps\nPress banca,Empuje,3,8\nFondos,Empuje,3,10")
        val nameIsRoutine = parseRoutineImport("nombre,ejercicio,series,reps\nEmpuje,Press banca,3,8\nEmpuje,Fondos,3,10")

        for (result in listOf(exerciseFirst, nameIsRoutine)) {
            val routine = result.routines.single()
            assertEquals("Empuje", routine.name)
            assertEquals(listOf("Press banca", "Fondos"), routine.exercises.map { it.name })
        }
    }

    @Test
    fun `csv weight headers can carry the unit`() {
        fun weightOf(csv: String) = parseRoutineImport(csv).routines.single().exercises.single().targetWeightKg

        assertEquals(50.0, weightOf("ejercicio,series,reps,Peso (kg)\nFondos,3,8,50"), 0.01)
        assertEquals(45.4, weightOf("ejercicio,series,reps,Peso (lb)\nFondos,3,8,100"), 0.01)
        assertEquals(45.4, weightOf("ejercicio,series,reps,lb\nFondos,3,8,100"), 0.01)
    }

    @Test
    fun `csv unit column applies to its own row`() {
        val raw = "ejercicio,series,reps,peso,unidad\nPress banca,3,8,100,lb\nFondos,3,8,20,kg"

        val exercises = parseRoutineImport(raw).routines.single().exercises

        assertEquals(listOf(45.4, 20.0), exercises.map { it.targetWeightKg })
    }

    @Test
    fun `weights over 100 kg are kept and capped at the editor maximum`() {
        val raw = "ejercicio,series,reps,peso\nSentadilla,5,5,100\nPeso muerto,3,5,142.5\nPrensa,3,8,1500"

        val exercises = parseRoutineImport(raw).routines.single().exercises

        assertEquals(listOf(100.0, 142.5, 999.9), exercises.map { it.targetWeightKg })
    }
}
