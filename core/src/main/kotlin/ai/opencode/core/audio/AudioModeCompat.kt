package ai.opencode.core.audio

import android.media.AudioManager
import android.os.Build
import java.util.concurrent.Executor

/**
 * [AudioManager.addOnModeChangedListener] arrived in Android 12 (API 31). On Android 11 and
 * older there is no mode-change callback to mirror, so the listener is not registered and null
 * is returned; callers still read [AudioManager.getMode] where they decide whether to play.
 */
fun AudioManager.addOnModeChangedListenerCompat(executor: Executor, listener: (Int) -> Unit): AutoCloseable? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val native = AudioManager.OnModeChangedListener { mode -> listener(mode) }
        addOnModeChangedListener(executor, native)
        return AutoCloseable { removeOnModeChangedListener(native) }
    }
    return null
}
