package id.web.dilzx.am.service

/**
 * In-process bridge connecting the Android SystemUI Media Panel
 * (Play/Pause/Next/Prev/Seek/Stop) directly to MainActivity's WebView player.
 */
object MediaControlBus {

    sealed class Command {
        data object Play : Command()
        data object Pause : Command()
        data object TogglePlayPause : Command()
        data object Next : Command()
        data object Previous : Command()
        data object Stop : Command()
        data class SeekTo(val positionMs: Long) : Command()
    }

    @Volatile
    var commandListener: ((Command) -> Unit)? = null

    fun dispatch(command: Command) {
        commandListener?.invoke(command)
    }
}
