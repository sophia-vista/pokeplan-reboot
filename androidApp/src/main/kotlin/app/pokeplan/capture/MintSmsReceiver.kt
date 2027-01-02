package app.pokeplan.capture

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import app.pokeplan.mint.CaptureChannel

class MintSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val parts = runCatching { Telephony.Sms.Intents.getMessagesFromIntent(intent) }.getOrNull() ?: return
        if (parts.isEmpty()) return
        val sender = parts.firstOrNull()?.originatingAddress.orEmpty()
        val at = parts.firstOrNull()?.timestampMillis?.takeIf { it > 0 } ?: System.currentTimeMillis()
        val pending = goAsync()
        Thread {
            try {
                val source = MintCaptureScopeBox.scope(context).sourceOfSender(sender) ?: return@Thread
                val body = parts.joinToString("") { it.messageBody.orEmpty() }
                AlertReader.readNow(context.applicationContext, source, CaptureChannel.MESSAGE, "", body, at)
            } finally {
                pending.finish()
            }
        }.start()
    }
}
