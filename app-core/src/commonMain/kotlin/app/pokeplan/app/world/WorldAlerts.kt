package app.pokeplan.app.world

import app.pokeplan.world.WorldData
import app.pokeplan.world.WorldLayer
import app.pokeplan.world.WorldSim
import app.pokeplan.app.AppData
import app.pokeplan.app.World

object WorldAlerts {
    fun nextJobDone(data: AppData, nowMillis: Long): Long? {
        if (!data.settings.worldJobAlerts || data.world.teams.isEmpty() || data.world.missions.isEmpty()) return null
        return WorldSim.jobsDoneAt(data.world, data.player.pokemon).values.filter { it > nowMillis }.minOrNull()
    }

    fun news(before: WorldData, after: WorldData): String? {
        val found = after.finds.any { it !in before.finds }
        val guardian = WorldLayer.entries.any { after.layerDone(it) && !before.layerDone(it) }
        val waiting = after.finds.size
        val finds = if (waiting == 1) "A Find is waiting." else "$waiting Finds are waiting."
        return when {
            guardian && found -> "A Guardian has a story for you. $finds"
            guardian -> "A Guardian has a story for you."
            found -> finds
            else -> null
        }
    }

    fun nextFloorAt(data: AppData, nowMillis: Long): Long? =
        WorldSim.nextFloorAt(data.world, data.player.pokemon, nowMillis)
}
