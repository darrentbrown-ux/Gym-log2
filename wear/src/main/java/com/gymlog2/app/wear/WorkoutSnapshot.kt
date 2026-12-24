package com.gymlog2.app.wear

import org.json.JSONArray
import org.json.JSONObject

/**
 * Read-only workout snapshot sent from the phone to the watch.
 * The watch displays the configured exercises/sets and tracks completions
 * locally; it never edits routines or set values.
 */
data class WearSet(
    val setNumber: Int,
    val reps: Int? = null,
    val weight: Double? = null,
    val durationMin: Int? = null,
    val distance: Double? = null,
    val settings: Map<String, String> = emptyMap()
)

data class WearExercise(
    val name: String,
    val category: String,
    val sets: List<WearSet>
)

data class WearWorkout(
    val sessionId: Long,
    val sessionName: String,
    val restSeconds: Int,
    val exercises: List<WearExercise>
)

object WorkoutSnapshotCodec {
    fun encode(workout: WearWorkout): String {
        val root = JSONObject().apply {
            put("sessionId", workout.sessionId)
            put("sessionName", workout.sessionName)
            put("restSeconds", workout.restSeconds)
            put("exercises", JSONArray().also { arr ->
                workout.exercises.forEach { ex ->
                    arr.put(JSONObject().apply {
                        put("name", ex.name)
                        put("category", ex.category)
                        put("sets", JSONArray().also { sets ->
                            ex.sets.forEach { s ->
                                sets.put(JSONObject().apply {
                                    put("setNumber", s.setNumber)
                                    if (s.reps != null) put("reps", s.reps)
                                    if (s.weight != null) put("weight", s.weight)
                                    if (s.durationMin != null) put("durationMin", s.durationMin)
                                    if (s.distance != null) put("distance", s.distance)
                                    put("settings", JSONObject().also { sm ->
                                        s.settings.forEach { (k, v) -> sm.put(k, v) }
                                    })
                                })
                            }
                        })
                    })
                }
            })
        }
        return root.toString()
    }

    fun decode(json: String): WearWorkout? = runCatching {
        val root = JSONObject(json)
        WearWorkout(
            sessionId = root.getLong("sessionId"),
            sessionName = root.optString("sessionName", "Workout"),
            restSeconds = root.optInt("restSeconds", 60).coerceIn(5, 600),
            exercises = root.optJSONArray("exercises")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    WearExercise(
                        name = o.getString("name"),
                        category = o.optString("category", ""),
                        sets = o.optJSONArray("sets")?.let { sets ->
                            (0 until sets.length()).mapNotNull { j ->
                                val s = sets.optJSONObject(j) ?: return@mapNotNull null
                                WearSet(
                                    setNumber = s.optInt("setNumber", j + 1),
                                    reps = if (s.isNull("reps")) null else s.optInt("reps"),
                                    weight = if (s.isNull("weight")) null else s.optDouble("weight"),
                                    durationMin = if (s.isNull("durationMin")) null else s.optInt("durationMin"),
                                    distance = if (s.isNull("distance")) null else s.optDouble("distance"),
                                    settings = s.optJSONObject("settings")?.let { sm ->
                                        val out = mutableMapOf<String, String>()
                                        val keys = sm.keys()
                                        while (keys.hasNext()) {
                                            val k = keys.next()
                                            out[k] = sm.optString(k, "")
                                        }
                                        out
                                    } ?: emptyMap()
                                )
                            }
                        } ?: emptyList()
                    )
                }
            } ?: emptyList()
        )
    }.getOrNull()

    fun describeSet(set: WearSet): String = buildList {
        if (set.durationMin != null) add("${set.durationMin} min")
        if (set.weight != null) add("${formatNumber(set.weight)} lb")
        if (set.reps != null) add("${set.reps} reps")
        if (set.distance != null) add("${formatNumber(set.distance)}")
        set.settings["Speed"]?.takeIf { it.isNotBlank() }?.let { add("Speed $it") }
        set.settings["Incline"]?.takeIf { it.isNotBlank() }?.let { add("Incline $it") }
    }.joinToString(" · ").ifEmpty { "—" }

    private fun formatNumber(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
}
