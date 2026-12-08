package id.web.dilzx.am.service

/**
 * Lightweight in-process bridge connecting the Android SystemUI Media Panel
 * (Play/Pause/Next/Prev/Stop) directly to MainActivity's WebView audio player.
 */
object MediaControlBus {

    enum class Command {
        PLAY,
        PAUSE,
        TOGGLE_PLAY_PAUSE,
        NEXT,
        PREVIOUS,
        STOP
    }

    @Volatile
    var commandListener: ((Command) -> Unit)? = null

    fun dispatch(command: Command) {
        commandListener?.invoke(command)
    }
}
