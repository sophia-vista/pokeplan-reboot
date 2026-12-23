package app.pokeplan.agent

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import app.pokeplan.MainActivity
import app.pokeplan.app.ai.AiAnswers

@RequiresApi(36)
@AppFunctionServiceEntryPoint(serviceName = "PokeLifeAppFunctionService", appFunctionXmlFileName = "pokelife_functions")
abstract class BasePokeLifeAppFunctionService : AppFunctionService() {
    @AppFunctionDeclaration(isDescribedByKDoc = false)
    suspend fun addToPokeLife(answer: String): PendingIntent = addScreen(this, answer)
}

internal fun addScreen(context: Context, answer: String): PendingIntent {
    if (answer.length > AiAnswers.MAX_CHARS || !AiAnswers.looksLike(answer)) {
        throw AppFunctionInvalidArgumentException("answer must be a PokéLife answer file.")
    }
    val share = Intent(context, MainActivity::class.java)
        .setAction(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, answer)
    return PendingIntent.getActivity(context, answer.hashCode(), share, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}
