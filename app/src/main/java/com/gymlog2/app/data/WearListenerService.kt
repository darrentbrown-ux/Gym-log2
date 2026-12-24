package com.gymlog2.app.data

import android.util.Log
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Receives set-completion messages from the watch
 * ("sessionId,exerciseIndex,setNumber,completed") and applies them to the
 * phone's database. The watch never edits values — only completion state.
 */
class WearListenerService : WearableListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(event: MessageEvent) {
        super.onMessageReceived(event)
        if (event.path == WearSync.REQUEST_WORKOUT_PATH) {
            scope.launch { WearSync.resendLastWorkout(applicationContext) }
            return
        }
        if (event.path != WearSync.SET_DONE_PATH) return
        val parts = event.data.toString(Charsets.UTF_8).split(",")
        if (parts.size != 4) return
        val sessionId = parts[0].toLongOrNull() ?: return
        val exerciseIndex = parts[1].toIntOrNull() ?: return
        val setNumber = parts[2].toIntOrNull() ?: return
        val completed = parts[3].toBooleanStrictOrNull() ?: return
        scope.launch {
            runCatching {
                val repo = Repository(applicationContext)
                val details = repo.sessionExercises(sessionId).first()
                val detail = details.getOrNull(exerciseIndex) ?: return@runCatching
                val set = repo.sessionDao.listSets(detail.sessionExerciseId)
                    .firstOrNull { it.setNumber == setNumber } ?: return@runCatching
                if (set.completed != completed) repo.updateSet(set.copy(completed = completed))
                Log.i("GymLog2Wear", "Applied watch completion $sessionId/$exerciseIndex/$setNumber=$completed")
            }
        }
    }
}
