package app.pokeplan.ui.world

import app.pokeplan.core.dex.Dex
import app.pokeplan.ui.Emotion
import app.pokeplan.world.Safari
import app.pokeplan.world.SafariAsk
import app.pokeplan.world.SafariAskKind
import app.pokeplan.world.SafariComforts
import app.pokeplan.world.SafariNeed
import app.pokeplan.world.SafariPark
import app.pokeplan.world.SafariResident
import app.pokeplan.world.SafariThing

internal object SafariVoice {
    const val COOK = "I cook for everyone each day. Something special would really make their day!"

    fun mood(mood: Int): Emotion = when {
        mood >= Safari.MOOD_MOST -> Emotion.JOYOUS
        mood >= Safari.HAPPY -> Emotion.HAPPY
        mood >= Safari.MOOD_MOST / 2 -> Emotion.NORMAL
        else -> Emotion.WORRIED
    }

    private fun friend(resident: SafariResident): String = Dex.species(resident.friend.species).name

    private fun praise(park: SafariPark, plot: Int, resident: SafariResident, need: SafariNeed): String {
        val comfort = SafariComforts.of(park, resident)
        return when (need) {
            SafariNeed.MEALS -> "That ${comfort.meal?.label?.lowercase()} meal was perfect!"
            SafariNeed.PLAY -> "The ${comfort.toy?.label?.lowercase()} is so much fun!"
            SafariNeed.HOME -> "Our home feels just right."
            SafariNeed.FRIENDS -> if (Safari.hasFriend(park, plot)) "It's lovely living next to ${friend(resident)}." else "It's lovely having the whole family here."
        }
    }

    fun hope(park: SafariPark, resident: SafariResident, need: SafariNeed): String {
        val comfort = SafariComforts.of(park, resident)
        return when (need) {
            SafariNeed.MEALS -> when {
                SafariComforts.favourite(park, resident) in comfort.tried -> "I could eat that ${SafariComforts.favourite(park, resident).label.lowercase()} meal again!"
                comfort.mealMillis > 0 -> "That ${comfort.meal?.label?.lowercase()} meal wasn't quite me. Something else next time?"
                else -> "I'd love to try something new to eat."
            }
            SafariNeed.PLAY -> if (comfort.toy == null) "Is there anything to play with?" else "I've had enough of the ${comfort.toy?.label?.lowercase()} for now. What else is there?"
            SafariNeed.HOME -> "The ${SafariThing.decor.filter { SafariComforts.likes(resident, it) }.minBy { it.price }.label.lowercase()} would look lovely here."
            SafariNeed.FRIENDS -> "I miss ${friend(resident)}. Could we be neighbours?"
        }
    }

    fun says(park: SafariPark, plot: Int, resident: SafariResident): String {
        if (Safari.hasFoe(park, plot)) return "It's hard to rest beside ${safariNear(resident.foe)}. Could we move?"
        val great = SafariComforts.great(park, plot)
        val missing = SafariNeed.entries - great
        if (missing.isEmpty()) return "I wouldn't want to live anywhere else!"
        val hope = hope(park, resident, missing[park.day % missing.size])
        return if (great.isEmpty()) hope else "${praise(park, plot, resident, great.elementAt(park.day % great.size))} $hope"
    }

    fun tasted(park: SafariPark, resident: SafariResident): String {
        val meal = SafariComforts.of(park, resident).meal?.label.orEmpty()
        return if (SafariComforts.favourite(park, resident).label == meal) "$meal! That's my favourite!" else "Thank you! $meal isn't really my thing, though."
    }

    fun asks(ask: SafariAsk, name: String): String = if (ask.left != null) "Tap $name's home on the map. ${ask.left} to go!" else when (ask.kind) {
        SafariAskKind.FENCE -> "$name's fence came down. Shall I fix it, or do you want to help?"
        SafariAskKind.LUNCH -> "$name would like company at lunch. Shall I go, or do you want to?"
        SafariAskKind.TOY -> "$name lost a toy in the garden. Shall I find it, or do you want to help?"
    }
}
