package app.pokeplan.agent

import android.app.Activity
import android.app.ActivityOptions
import android.app.PendingIntent
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.AppFunctionManager
import androidx.appfunctions.AppFunctionSearchSpec
import androidx.appfunctions.ExecuteAppFunctionRequest
import androidx.appfunctions.ExecuteAppFunctionResponse
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.LocalDate

class AgentSpikeActivity : Activity() {
    private val scope = MainScope()
    private lateinit var log: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        log = TextView(this).apply { textSize = 16f; setTextIsSelectable(true) }
        val run = Button(this).apply {
            text = "Call addToPokeLife"
            setOnClickListener {
                log.text = ""
                if (Build.VERSION.SDK_INT >= 36) scope.launch { call() } else say("This phone is older than Android 16.")
            }
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setPadding(48, 48, 48, 48)
            addView(run)
            addView(log)
        }
        setContentView(ScrollView(this).apply { fitsSystemWindows = true; addView(column) })
        say("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun say(line: String) {
        log.append(line + "\n")
    }

    @RequiresApi(36)
    private suspend fun call() {
        try {
            val manager = AppFunctionManager.getInstance(this)
            if (manager == null) {
                say("This phone does not offer AppFunctions.")
                return
            }
            val found = manager.searchAppFunctions(AppFunctionSearchSpec(setOf(packageName)))
            say("Registered: " + found.joinToString { it.id }.ifEmpty { "none yet. Wait a minute and try again." })
            val function = found.firstOrNull { it.id.endsWith("#addToPokeLife") } ?: return
            val answer = """{"pokelife":1,"items":[{"op":"add","to":"plan.task","fields":{"title":"AppFunctions test","planned":"${LocalDate.now()}"}}]}"""
            val parameters = AppFunctionData.Builder(function.parameters, function.components).setString("answer", answer).build()
            when (val response = manager.executeAppFunction(ExecuteAppFunctionRequest(packageName, function.id, parameters))) {
                is ExecuteAppFunctionResponse.Success -> {
                    val screen = response.returnValue.getParcelable(ExecuteAppFunctionResponse.Success.PROPERTY_RETURN_VALUE, PendingIntent::class.java)
                    if (screen == null) {
                        say("Call succeeded but returned no screen.")
                        return
                    }
                    say("Call succeeded. Opening the Add screen.")
                    val options = ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                    screen.send(this, 0, null, null, null, null, options.toBundle())
                }
                is ExecuteAppFunctionResponse.Error -> say("Call failed: ${response.error}")
            }
        } catch (e: Exception) {
            say("Call failed: $e")
        }
    }
}
