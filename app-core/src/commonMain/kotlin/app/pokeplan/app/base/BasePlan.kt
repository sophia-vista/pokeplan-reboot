package app.pokeplan.app.base

import app.pokeplan.app.GameStore
import app.pokeplan.plan.Task
import app.pokeplan.app.plan.addTask

fun GameStore.addBuyTask(name: String): Task? {
    val title = "Buy ${name.trim()}"
    if (data.tasks.any { it.isOpen && it.title.equals(title, ignoreCase = true) }) return null
    return addTask(title, planned = today)
}
