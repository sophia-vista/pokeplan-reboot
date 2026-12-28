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

    val fullScreenAlarms: Boolean get() = true

    fun allowFullScreenAlarms() {}

    val alarmVolumeOff: Boolean get() = false

    val alarmRinging: Boolean get() = false

    val snoozedAlarms: Map<String, Long> get() = emptyMap()

    val notificationsAllowed: Boolean get() = true

    fun openNotificationSettings() {}

    val canSilence: Boolean get() = false

    val silenceAllowed: Boolean get() = false

    val quiet: Boolean get() = false

    val silentRinger: Boolean get() = false

    val otherAudio: Boolean get() = false

    val hushed: Boolean get() = quiet || inCall || silentRinger

    fun allowSilence() {}

    val systemReduceMotion: Boolean get() = false

    val canContact: Boolean get() = false

    fun call(number: String) {}

    fun message(number: String) {}

    fun email(address: String) {}

    val canSetAlarm: Boolean get() = false

    fun setAlarm(hour: Int, minute: Int, label: String) {}
}
