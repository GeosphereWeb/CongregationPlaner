package de.geosphere.congregationplaner.platform

import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

// Only touched on the main thread (inside withContext(Dispatchers.Main)).
private var requestCount = 0

/**
 * Shows the system dialog of [contract] (file picker, permission request …) and waits for its result; [keyPrefix]
 * names the registration.
 * shortcut: the callback is lost if Android recreates the activity while the dialog is open (e.g. rotation);
 * the user then tries again. Upgrade to a Compose launcher if that becomes a problem.
 */
internal suspend fun <I, O> ComponentActivity.awaitActivityResult(
    keyPrefix: String,
    contract: ActivityResultContract<I, O>,
    input: I,
): O = withContext(Dispatchers.Main) {
    suspendCancellableCoroutine { continuation ->
        var launcher: ActivityResultLauncher<I>? = null
        launcher = activityResultRegistry.register("$keyPrefix-${requestCount++}", contract) { result ->
            launcher?.unregister()
            continuation.resume(result)
        }
        continuation.invokeOnCancellation { launcher.unregister() }
        launcher.launch(input)
    }
}
