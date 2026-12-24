package com.gymlog2.app.wear

import android.content.Context
import android.os.Bundle
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WearWorkoutStore.init(this)
        setContent { GymLogWearApp(context = this) }
    }
}

private sealed interface Screen {
    data object Exercises : Screen
    data class Sets(val exerciseIndex: Int) : Screen
    data object Rest : Screen
    data object Done : Screen
}

@Composable
private fun GymLogWearApp(context: Context) {
    val workout by WearWorkoutStore.workout.collectAsState()
    val done by WearWorkoutStore.done.collectAsState()
    var screen by remember { mutableStateOf<Screen>(Screen.Exercises) }
    val scope = rememberCoroutineScope()

    MaterialTheme {
        AppScaffold {
            when (val s = screen) {
                is Screen.Exercises -> ExerciseList(context, workout, done, onOpen = { screen = Screen.Sets(it) })
                is Screen.Sets -> {
                    val exercise = workout?.exercises?.getOrNull(s.exerciseIndex)
                    if (exercise == null || workout == null) {
                        EmptyState(context)
                    } else {
                        SetList(
                            workout = workout!!,
                            exerciseIndex = s.exerciseIndex,
                            exercise = exercise,
                            done = done,
                            onBack = { screen = Screen.Exercises },
                            onSetCompleted = { setNumber, isLastSet ->
                                WearWorkoutStore.setDone(
                                    WearWorkoutStore.key(workout!!.sessionId, s.exerciseIndex, setNumber),
                                    true
                                )
                                sendSetDone(context, workout!!.sessionId, s.exerciseIndex, setNumber, true)
                                screen = if (isLastSet) Screen.Done else Screen.Rest
                            },
                            onSetUnmarked = { setNumber ->
                                WearWorkoutStore.setDone(
                                    WearWorkoutStore.key(workout!!.sessionId, s.exerciseIndex, setNumber),
                                    false
                                )
                                sendSetDone(context, workout!!.sessionId, s.exerciseIndex, setNumber, false)
                            }
                        )
                    }
                }
                is Screen.Rest -> RestTimer(
                    context = context,
                    restSeconds = workout?.restSeconds ?: 60,
                    onSkip = { screen = Screen.Exercises },
                    onFinish = { screen = Screen.Exercises }
                )
                is Screen.Done -> WorkoutDone(onBack = { screen = Screen.Exercises })
            }
        }
    }
}

@Composable
private fun ExerciseList(
    context: Context,
    workout: WearWorkout?,
    done: Set<String>,
    onOpen: (Int) -> Unit
) {
    if (workout == null || workout.exercises.isEmpty()) {
        EmptyState(context)
        return
    }
    val state = rememberScalingLazyListState()
    ScreenScaffold(scrollState = state) {
            ScalingLazyColumn(state = state, modifier = Modifier.fillMaxSize()) {
            itemsIndexed(workout.exercises) { index, exercise ->
                val doneCount = exercise.sets.count {
                    WearWorkoutStore.key(workout.sessionId, index, it.setNumber) in done
                }
                Card(
                    onClick = { onOpen(index) },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Text(
                        exercise.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                    Text(
                        if (doneCount == exercise.sets.size) "Done · ${exercise.sets.size} sets"
                        else "$doneCount of ${exercise.sets.size} sets done",
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SetList(
    workout: WearWorkout,
    exerciseIndex: Int,
    exercise: WearExercise,
    done: Set<String>,
    onBack: () -> Unit,
    onSetCompleted: (Int, Boolean) -> Unit,
    onSetUnmarked: (Int) -> Unit
) {
    val state = rememberScalingLazyListState()
    // Only the next pending set can be completed (configured order, no editing).
    val nextPending = exercise.sets.firstOrNull {
        WearWorkoutStore.key(workout.sessionId, exerciseIndex, it.setNumber) !in done
    }
    val isLastSetOverall = nextPending != null &&
        exerciseIndex == workout.exercises.lastIndex &&
        nextPending == exercise.sets.lastOrNull()
    ScreenScaffold(scrollState = state) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(onClick = onBack) { Text("Exercises") }
            Text(exercise.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
            ScalingLazyColumn(state = state, modifier = Modifier.fillMaxSize()) {
            itemsIndexed(exercise.sets) { _, set ->
                val key = WearWorkoutStore.key(workout.sessionId, exerciseIndex, set.setNumber)
                val isDone = key in done
                val isNext = nextPending?.setNumber == set.setNumber
                Card(
                    onClick = {
                        when {
                            isDone -> onSetUnmarked(set.setNumber)
                            isNext -> onSetCompleted(set.setNumber, isLastSetOverall)
                            else -> Unit
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Text(
                        if (isDone) "✓ Set ${set.setNumber}" else "Set ${set.setNumber}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(WorkoutSnapshotCodec.describeSet(set), fontSize = 12.sp)
                    if (!isDone && !isNext) {
                        Text("Complete the previous set first", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun RestTimer(
    context: Context,
    restSeconds: Int,
    onSkip: () -> Unit,
    onFinish: () -> Unit
) {
    var remaining by remember(restSeconds) { mutableStateOf(restSeconds) }
    LaunchedEffect(restSeconds) {
        while (remaining > 0) {
            delay(1000)
            remaining -= 1
        }
        vibrate(context)
        onFinish()
    }
    ScreenScaffold {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("REST", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(
                "%d:%02d".format(remaining / 60, remaining % 60),
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text("${remaining}s remaining", fontSize = 12.sp)
            Button(onClick = onSkip, modifier = Modifier.padding(top = 12.dp)) {
                Text("Skip rest")
            }
        }
    }
}

@Composable
private fun WorkoutDone(onBack: () -> Unit) {
    ScreenScaffold {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Workout complete", fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Button(onClick = onBack, modifier = Modifier.padding(top = 12.dp)) {
                Text("Done")
            }
        }
    }
}

@Composable
private fun EmptyState(context: Context) {
    var requested by remember { mutableStateOf(false) }
    ScreenScaffold {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "No workout yet. Start a workout on your phone and it will appear here.",
                textAlign = TextAlign.Center,
                fontSize = 13.sp
            )
            Button(
                onClick = {
                    requested = true
                    requestWorkoutFromPhone(context)
                },
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Text(if (requested) "Requested…" else "Request from phone")
            }
        }
    }
}

private fun requestWorkoutFromPhone(context: Context) {
    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
        runCatching {
            Wearable.getNodeClient(context).connectedNodes.await().forEach { node ->
                Wearable.getMessageClient(context)
                    .sendMessage(node.id, WearPaths.REQUEST_WORKOUT, ByteArray(0))
                    .await()
            }
        }
    }
}

private fun vibrate(context: Context) {
    runCatching {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator?.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 120, 80, 120), -1)
        )
    }
}

private fun sendSetDone(
    context: Context,
    sessionId: Long,
    exerciseIndex: Int,
    setNumber: Int,
    completed: Boolean
) {
    val payload = "$sessionId,$exerciseIndex,$setNumber,$completed".toByteArray()
    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
        runCatching {
            Wearable.getNodeClient(context).connectedNodes.await().forEach { node ->
                Wearable.getMessageClient(context).sendMessage(node.id, WearPaths.SET_DONE, payload).await()
            }
        }
    }
}
