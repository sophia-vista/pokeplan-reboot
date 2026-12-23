package app.pokeplan.ui.heal

import app.pokeplan.heal.Food
import app.pokeplan.heal.OpenFoodFacts
import app.pokeplan.ui.base.RecipeClient
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlin.coroutines.cancellation.CancellationException

sealed interface FoodLookup {
    data class Found(val food: Food) : FoodLookup

    data object NotFound : FoodLookup

    data object Failed : FoodLookup
}

class FoodLookupClient(private val newHttp: () -> HttpClient = RecipeClient::newHttpClient) {
    suspend fun find(barcode: String): FoodLookup {
        val http = newHttp()
        return try {
            val response = http.get(OpenFoodFacts.address(barcode)) { header(HttpHeaders.UserAgent, USER_AGENT) }
            when {
                response.status == HttpStatusCode.NotFound -> FoodLookup.NotFound
                !response.status.isSuccess() -> FoodLookup.Failed
                else -> OpenFoodFacts.food(response.bodyAsText(), barcode)?.let { FoodLookup.Found(it) } ?: FoodLookup.NotFound
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FoodLookup.Failed
        } finally {
            http.close()
        }
    }

    companion object {
        const val USER_AGENT = "PokeLife/1.0 (food lookup)"
    }
}
