package io.github.aedev.flow.ui

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.collectLatest

/**
 * Width breakpoints used for layout decisions. These are based on the available
 * app window rather than the physical display so split-screen and fold changes
 * are handled by recomposition.
 */
enum class FlowWindowWidthSizeClass {
    Compact,
    Medium,
    Expanded
}

fun flowWindowWidthSizeClass(width: Dp): FlowWindowWidthSizeClass = when {
    width < 600.dp -> FlowWindowWidthSizeClass.Compact
    width < 840.dp -> FlowWindowWidthSizeClass.Medium
    else -> FlowWindowWidthSizeClass.Expanded
}

fun shouldAutoFullscreenOnRotation(
    smallestScreenWidthDp: Int,
    isAdaptiveLargeScreen: Boolean
): Boolean = smallestScreenWidthDp < 600 && !isAdaptiveLargeScreen

/**
 * Reports whether WindowManager currently exposes a fold or hinge for this app window.
 * The feature is intentionally independent of the current posture: a foldable should
 * keep adaptive rotation behavior even when it is fully flat.
 */
@Composable
fun rememberIsFoldableWindow(activity: Activity?): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasFoldableFeature by remember(activity) { mutableStateOf(false) }

    LaunchedEffect(activity, lifecycleOwner) {
        val currentActivity = activity ?: run {
            hasFoldableFeature = false
            return@LaunchedEffect
        }

        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            WindowInfoTracker.getOrCreate(currentActivity)
                .windowLayoutInfo(currentActivity)
                .collectLatest { layoutInfo ->
                    hasFoldableFeature = layoutInfo.displayFeatures
                        .any { it is FoldingFeature }
                }
        }
    }

    return hasFoldableFeature
}
