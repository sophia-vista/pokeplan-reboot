package app.pokeplan

import android.app.Activity
import android.os.Bundle
import android.widget.ScrollView
import android.widget.TextView

class HealthRationaleActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (20 * resources.displayMetrics.density).toInt()
        val text = TextView(this).apply {
            setPadding(pad, pad * 2, pad, pad)
            textSize = 16f
            text = "PokéLife's Heal module can read exercise sessions, sleep sessions, weight, body fat, drinks and daily step totals from Health Connect, only the kinds you choose, and only when you tap " +
                "\"Read now\" in Heal → Connections. It never writes to Health Connect and never reads in the background.\n\n" +
                "What it reads is kept on this phone, inside Heal, marked with the app that wrote it. It is never sent anywhere: PokéLife has no account and no server. " +
                "Reading a new record in can earn a small reward, and today's steps count toward the step reward. What a record says never changes it.\n\n" +
                "You can stop at any time in Heal → Connections (Disconnect) or in Health Connect itself, and delete what was imported from one app or from all of them."
        }
        setContentView(ScrollView(this).apply { addView(text) })
    }
}
