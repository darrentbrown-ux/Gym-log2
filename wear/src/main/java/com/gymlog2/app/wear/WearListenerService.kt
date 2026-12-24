package com.gymlog2.app.wear

import android.util.Log
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService

class WearListenerService : WearableListenerService() {
    override fun onDataChanged(events: com.google.android.gms.wearable.DataEventBuffer) {
        super.onDataChanged(events)
        for (event in events) {
            if (event.type != DataEvent.TYPE_CHANGED) continue
            if (event.dataItem.uri.path != WearPaths.WORKOUT) continue
            val snapshot = DataMapItem.fromDataItem(event.dataItem).dataMap.getString("snapshot")
            if (snapshot != null) {
                WearWorkoutStore.updateSnapshot(snapshot)
                Log.i("GymLog2Wear", "Workout snapshot received via Data Layer")
            } else {
                Log.w("GymLog2Wear", "Workout data item without snapshot")
            }
        }
    }

    // Fallback channel: the phone also sends the snapshot as a message,
    // which wakes the watch app even when Data Layer delivery is delayed.
    override fun onMessageReceived(event: MessageEvent) {
        super.onMessageReceived(event)
        if (event.path != WearPaths.WORKOUT) return
        val snapshot = event.data.toString(Charsets.UTF_8)
        if (snapshot.isNotBlank()) {
            WearWorkoutStore.updateSnapshot(snapshot)
            Log.i("GymLog2Wear", "Workout snapshot received via message")
        }
    }
}
