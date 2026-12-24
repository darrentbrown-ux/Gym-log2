package com.gymlog2.app.data

import android.content.Context
import android.util.Log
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
    const val REQUEST_WORKOUT_PATH = "/gymlog2/request-workout"
    private const val PREFS = "gymlog2_wear_sync"
    private const val KEY_SESSION = "last_session_id"
    private const val KEY_REST = "last_rest_seconds"

    suspend fun sendWorkout(context: Context, sessionId: Long, restSeconds: Int) {
        val json = buildSnapshot(context, sessionId, restSeconds) ?: run {
            Log.w("GymLog2Wear", "No snapshot for session $sessionId")
            return
        }
        // Remember it so the watch can pull it on demand.
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_SESSION, sessionId)
            .putInt(KEY_REST, restSeconds)
            .apply()
        // Channel 1: persistent Data Layer item (survives watch restarts).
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
            Log.i("GymLog2Wear", "Workout $sessionId pushed via Data Layer")
        }.onFailure { Log.w("GymLog2Wear", "Data Layer push failed", it) }
        // Channel 2: message (wakes the watch immediately).
        runCatching {
            Wearable.getNodeClient(context).connectedNodes.await().forEach { node ->
                Wearable.getMessageClient(context)
                    .sendMessage(node.id, WORKOUT_PATH, json.toByteArray(Charsets.UTF_8))
                    .await()
            }
            Log.i("GymLog2Wear", "Workout $sessionId pushed via message")
        }.onFailure { Log.w("GymLog2Wear", "Message push failed", it) }
    }

    /** Re-send the most recently synced workout (watch "Request from phone"). */
    suspend fun resendLastWorkout(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val sessionId = prefs.getLong(KEY_SESSION, -1L)
        if (sessionId < 0) {
            Log.w("GymLog2Wear", "No workout to resend")
            return
        }
        sendWorkout(context, sessionId, prefs.getInt(KEY_REST, 60))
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
