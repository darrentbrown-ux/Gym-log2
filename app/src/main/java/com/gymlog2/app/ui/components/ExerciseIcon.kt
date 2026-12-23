package com.gymlog2.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.ArrowCircleDown
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Expand
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.MoveUp
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PedalBike
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.Rowing
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SportsGymnastics
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.gymlog2.app.data.ExerciseCategory

/**
 * Per-exercise icon, matched by name first (each machine / movement gets its
 * own silhouette) and by category only as a fallback. The generic
 * [Icons.Filled.FitnessCenter] dumbbell is reserved for free-weight barbell
 * work — seated weight machines get machine-specific icons instead.
 */
fun exerciseIcon(name: String, category: ExerciseCategory): ImageVector {
    val n = name.lowercase()
    return when (category) {
        ExerciseCategory.CARDIO -> when {
            "treadmill" in n -> Icons.AutoMirrored.Filled.DirectionsRun
            "row" in n -> Icons.Filled.Rowing
            "bike" in n || "cycle" in n -> Icons.Filled.PedalBike
            "stair" in n -> Icons.AutoMirrored.Filled.DirectionsWalk
            "elliptical" in n -> Icons.Filled.SportsGymnastics
            "arc trainer" in n -> Icons.Filled.MonitorHeart
            "pool" in n || "swim" in n -> Icons.Filled.Pool
            else -> Icons.AutoMirrored.Filled.DirectionsRun
        }
        ExerciseCategory.WEIGHT_MACHINE -> when {
            "chest press" in n -> Icons.Filled.FitnessCenter
            "pec deck" in n || "fly" in n -> Icons.Filled.OpenWith
            "hip abduct" in n -> Icons.Filled.Expand
            "hip adduct" in n -> Icons.Filled.Compress
            "lat pulldown" in n || "pull down" in n || "pulldown" in n -> Icons.Filled.ArrowDownward
            "leg curl" in n -> Icons.Filled.Bed
            "leg extension" in n -> Icons.Filled.Chair
            "leg press" in n -> Icons.Filled.OpenInFull
            "rowing" in n -> Icons.Filled.Rowing
            "calf" in n -> Icons.Filled.Height
            "shoulder press" in n -> Icons.Filled.ArrowUpward
            "smith" in n -> Icons.Filled.Straighten
            "tricep" in n || "triceps" in n -> Icons.Filled.FrontHand
            "seated" in n -> Icons.Filled.Chair
            "press" in n -> Icons.Filled.FitnessCenter
            "cable" in n -> Icons.Filled.PanTool
            else -> Icons.Filled.Chair
        }
        ExerciseCategory.CALISTHENICS -> when {
            "plank" in n -> Icons.Filled.Straighten
            "wall sit" in n -> Icons.Filled.AccessibilityNew
            "captain" in n -> Icons.Filled.Chair
            "sit-up" in n || "sit up" in n || "situps" in n -> Icons.Filled.SelfImprovement
            "pull-up" in n || "pull up" in n || "pullup" in n -> Icons.Filled.ArrowUpward
            "dip" in n -> Icons.Filled.ArrowDownward
            "push-up" in n || "push up" in n || "pushups" in n -> Icons.Filled.Gesture
            "burpee" in n -> Icons.Filled.SportsGymnastics
            "jumping jack" in n -> Icons.Filled.Expand
            "mountain climber" in n -> Icons.Filled.MoveUp
            "squat" in n -> Icons.Filled.ArrowCircleDown
            else -> Icons.Filled.SelfImprovement
        }
        ExerciseCategory.FREE_WEIGHTS -> when {
            "romanian" in n -> Icons.Filled.ArrowDownward
            "deadlift" in n -> Icons.Filled.MoveUp
            "squat" in n || "goblet" in n -> Icons.Filled.ArrowCircleDown
            "overhead" in n || "arnold" in n -> Icons.Filled.ArrowUpward
            "bicep" in n || "hammer curl" in n || "curl" in n -> Icons.Filled.FrontHand
            "lateral raise" in n || "front raise" in n -> Icons.Filled.OpenWith
            "tricep" in n || "triceps" in n || "skull" in n -> Icons.Filled.ArrowDownward
            "lunge" in n -> Icons.AutoMirrored.Filled.DirectionsWalk
            "bench" in n || "incline" in n || "press" in n -> Icons.Filled.FitnessCenter
            else -> Icons.Filled.FitnessCenter
        }
    }
}

/** Tinted rounded-square badge holding an exercise's icon. */
@Composable
fun ExerciseIconBadge(
    name: String,
    category: ExerciseCategory,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .background(
                if (highlighted) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.primaryContainer,
                RoundedCornerShape(10.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            exerciseIcon(name, category),
            contentDescription = null,
            tint = if (highlighted) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(24.dp)
        )
    }
}
