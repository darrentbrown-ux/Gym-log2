package com.gymlog2.app.wear

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Paths exchanged with the phone app over the Wearable Data Layer. */
object WearPaths {
    const val WORKOUT = "/gymlog2/workout"
    const val SET_DONE = "/gymlog2/set-done"
    const val REQUEST_WORKOUT = "/gymlog2/request-workout"
    const val CAPABILITY = "gymlog2"
}

/**
 * In-memory + SharedPreferences store for the last workout snapshot pushed
 * by the phone, plus which sets the user has marked done on the watch.
 * Read-only: the watch never edits exercise/set values.
 */
object WearWorkoutStore {
    private const val PREFS = "gymlog2_wear"
    private const val KEY_SNAPSHOT = "snapshot_json"
    private const val KEY_DONE = "done_keys"

    private val _workout = MutableStateFlow<WearWorkout?>(null)
    val workout: StateFlow<WearWorkout?> = _workout.asStateFlow()

    private val _done = MutableStateFlow<Set<String>>(emptySet())
    val done: StateFlow<Set<String>> = _done.asStateFlow()

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs?.getString(KEY_SNAPSHOT, null)?.let { WorkoutSnapshotCodec.decode(it) }
            ?.let { _workout.value = it }
        _done.value = prefs?.getString(KEY_DONE, "")
            ?.takeIf { it.isNotBlank() }
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.toSet() ?: emptySet()
    }

    fun updateSnapshot(json: String) {
        val decoded = WorkoutSnapshotCodec.decode(json) ?: return
        // A new session (or a re-push) starts with a clean completion state.
        if (_workout.value?.sessionId != decoded.sessionId) _done.value = emptySet()
        _workout.value = decoded
        prefs?.edit()?.putString(KEY_SNAPSHOT, json)?.apply()
    }

    fun setDone(key: String, completed: Boolean) {
        _done.value = if (completed) _done.value + key else _done.value - key
        prefs?.edit()?.putString(KEY_DONE, _done.value.joinToString(","))?.apply()
    }

    fun key(sessionId: Long, exerciseIndex: Int, setNumber: Int) =
        "$sessionId:$exerciseIndex:$setNumber"

    fun isDone(sessionId: Long, exerciseIndex: Int, setNumber: Int) =
        key(sessionId, exerciseIndex, setNumber) in _done.value
}
