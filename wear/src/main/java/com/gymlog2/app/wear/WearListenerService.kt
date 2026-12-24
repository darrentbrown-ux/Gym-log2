package com.gymlog2.app.wear

import android.content.Intent
import android.util.Log
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataMapItem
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
                Log.i("GymLog2Wear", "Workout snapshot received")
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        return START_STICKY
    }
}
