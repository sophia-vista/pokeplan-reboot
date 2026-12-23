package app.pokeplan.reminders

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Build
import android.service.notification.Condition
import app.pokeplan.MainActivity
import app.pokeplan.app.AppData
import app.pokeplan.plan.Phase

object FocusQuiet {
    private const val NAME = "PokéLife Focus"
    private val condition: Uri by lazy { Uri.parse("condition://app.pokeplan/focus") }

    private fun manager(context: Context) = context.getSystemService(NotificationManager::class.java)

    fun allowed(context: Context): Boolean = manager(context)?.isNotificationPolicyAccessGranted == true

    fun phoneQuiet(context: Context): Boolean {
        val filter = manager(context)?.currentInterruptionFilter ?: return false
        return filter != NotificationManager.INTERRUPTION_FILTER_ALL && filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }

    fun wanted(data: AppData, nowMillis: Long): Boolean {
        val session = data.focus?.tick(nowMillis) ?: return false
        return data.settings.focusSilence && !session.isFinished && session.phase !is Phase.Paused
    }

    fun apply(context: Context, on: Boolean) {
        if (Build.VERSION.SDK_INT < 35) return
        val manager = manager(context) ?: return
        if (!manager.isNotificationPolicyAccessGranted) return
        try {
            val id = manager.automaticZenRules.entries.firstOrNull { it.value.conditionId == condition }?.key
                ?: if (!on) return else manager.addAutomaticZenRule(
                    AutomaticZenRule.Builder(NAME, condition)
                        .setConfigurationActivity(ComponentName(context, MainActivity::class.java))
                        .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                        .setType(AutomaticZenRule.TYPE_OTHER)
                        .build(),
                )
            manager.setAutomaticZenRuleState(id, Condition(condition, "Focus session", if (on) Condition.STATE_TRUE else Condition.STATE_FALSE))
        } catch (e: RuntimeException) {
        }
    }
}
