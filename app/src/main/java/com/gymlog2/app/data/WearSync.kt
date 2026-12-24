package com.gymlog2.app.data

import android.content.Context
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

/**
 * Phone-side Wear OS sync (read-only on the watch).
 *
 * When a workout starts or is opened, a JSON snapshot of the already-configured
 * exercises/sets is pushed via the Wearable Data Layer. The watch displays it
 * and runs the rest timer; completions come back as messages and are applied
 * to the phone's database by [WearListenerService].
 */
object WearSync {
    const val WORKOUT_PATH = "/gymlog2/workout"
    const val SET_DONE_PATH = "/gymlog2/set-done"

    suspend fun sendWorkout(context: Context, sessionId: Long, restSeconds: Int) {
        val json = buildSnapshot(context, sessionId, restSeconds) ?: return
        runCatching {
            val request = com.google.android.gms.wearable.PutDataMapRequest
                .create(WORKOUT_PATH)
                .apply {
                    dataMap.putString("snapshot", json)
                    dataMap.putLong("timestamp", System.currentTimeMillis())
                }
                .asPutDataRequest()
                .setUrgent()
            Wearable.getDataClient(context).putDataItem(request).await()
        }
    }

    private suspend fun buildSnapshot(
        context: Context,
        sessionId: Long,
        restSeconds: Int
    ): String? {
        val repo = Repository(context)
        val session = repo.getSession(sessionId) ?: return null
        val details = repo.sessionExercises(sessionId).first()
        val exercises = JSONArray()
        for (detail in details) {
            val sets = repo.sessionDao.listSets(detail.sessionExerciseId)
            exercises.put(JSONObject().apply {
                put("name", detail.exerciseName)
                put("category", detail.exerciseCategory.name)
                put("sets", JSONArray().also { arr ->
                    sets.forEach { s ->
                        arr.put(JSONObject().apply {
                            put("setNumber", s.setNumber)
                            if (s.reps != null) put("reps", s.reps)
                            if (s.weight != null) put("weight", s.weight)
                            if (s.durationSeconds != null) put("durationMin", s.durationSeconds / 60)
                            if (s.distance != null) put("distance", s.distance)
                            put("settings", parseSettings(s.settingsValues))
                        })
                    }
                })
            })
        }
        return JSONObject().apply {
            put("sessionId", session.id)
            put("sessionName", session.name)
            put("restSeconds", restSeconds.coerceIn(5, 600))
            put("exercises", exercises)
        }.toString()
    }

    private fun parseSettings(json: String): JSONObject {
        val out = JSONObject()
        runCatching {
            val obj = JSONObject(json)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                out.put(k, obj.optString(k, ""))
            }
        }
        return out
    }
}
