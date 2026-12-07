package app.pokeplan.app.platform

interface MotionSource {
    fun start(onMoved: () -> Unit)
    fun stop()
}

interface PhoneState {
    val screenOff: Boolean

    val inCall: Boolean

    val powerSaving: Boolean get() = false

    val exactAlarms: Boolean get() = true

    fun allowExactAlarms() {}

    val notificationsAllowed: Boolean get() = true

    fun openNotificationSettings() {}

    /** Android's "Remove animations" (animator scale 0); counts as Reduce motion. */
    val systemReduceMotion: Boolean get() = false

    val canContact: Boolean get() = false

    fun call(number: String) {}

    fun message(number: String) {}

    fun email(address: String) {}

    val canSetAlarm: Boolean get() = false

    fun setAlarm(hour: Int, minute: Int, label: String) {}
}
