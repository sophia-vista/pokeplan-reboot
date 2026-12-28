package app.pokeplan.ui.base

import androidx.compose.runtime.produceState
import app.pokeplan.ui.Sfx
import app.pokeplan.ui.orNull
import org.jetbrains.compose.resources.decodeToImageBitmap
import res.Res
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.pokeplan.base.Plot
import app.pokeplan.base.PlotStage
import app.pokeplan.base.Plots
import app.pokeplan.core.pokemon.Items
import app.pokeplan.ui.AppModel
import app.pokeplan.ui.theme.Pixel
import app.pokeplan.ui.theme.Spacing
import app.pokeplan.ui.theme.TextBox

private val bitmaps = mutableMapOf<String, ImageBitmap?>()

@Composable
internal fun rememberHoenn(path: String): ImageBitmap? {
    val image by produceState(bitmaps[path], path) {
        value = bitmaps[path]
        if (value == null) {
            value = orNull { Res.readBytes(path).decodeToImageBitmap() }
            bitmaps[path] = value
        }
    }
    return image
}

private const val TREE_W = 16
private const val TREE_H = 32
private const val SCALE = 3

internal fun plotTimeLeft(millis: Long): String {
    val minutes = ((millis + 59_999) / 60_000).toInt()
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> "$m min"
        m == 0 -> "$h h"
        else -> "$h h $m min"
    }
}

internal fun plotDescription(plot: Plot, index: Int, now: Long): String {
    val berry = Items.name(Items.berry(plot.flavor))
    val state = if (Plots.ripe(plot, now)) "ripe, tap to gather ${Plots.yieldOf(plot)}" else "${plotTimeLeft(Plots.millisLeft(plot, now))} left"
    return "Plot ${index + 1}, $berry tree, $state" + if (plot.watered) ", watered" else ""
}

@Composable
internal fun BerryPlotsView(model: AppModel) {
    var note by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { model.base.plots() }
    BerryPlotsPanel(model.baseData.plots, model.now, note) { id ->
        when (val result = model.base.gatherPlot(id)) {
            is Plots.Gathered.Done -> {
                model.confirmFeel(Sfx.BERRIES)
                note = if (result.count == 1) "Gathered 1 ${result.flavor} berry." else "Gathered ${result.count} ${result.flavor} berries."
            }
            is Plots.Gathered.Refused -> note = result.reason
        }
    }
}

@Composable
internal fun BerryLine(model: AppModel, onlyRipe: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { model.base.plots() }
    val plots = model.baseData.plots
    if (plots.isEmpty()) return
    val ripe = plots.filter { Plots.ripe(it, model.now) }
    val growing = plots.size - ripe.size
    if (onlyRipe && ripe.isEmpty()) return
    app.pokeplan.ui.screens.RecordRow(
        "Berries", listOfNotNull("${ripe.size} ripe".takeIf { ripe.isNotEmpty() }, "$growing growing".takeIf { growing > 0 }).joinToString(", "),
        lead = { app.pokeplan.ui.ItemIcon(Items.berry((ripe.firstOrNull() ?: plots.first()).flavor), size = Spacing.XXL, description = null) },
        trail = {
            if (ripe.isNotEmpty()) app.pokeplan.ui.theme.PixelButton("Pick", {
                val picked = ripe.sumOf { (model.base.gatherPlot(it.id) as? Plots.Gathered.Done)?.count ?: 0 }
                if (picked > 0) { model.confirmFeel(Sfx.BERRIES); model.say(if (picked == 1) "Gathered 1 berry." else "Gathered $picked berries.") }
            }, color = Pixel.InkSoft, compact = true)
        },
        onClick = { open = !open }, onClickLabel = if (open) "Hide the berry plots" else "Show the berry plots",
    )
    if (open) BerryPlotsView(model)
}

@Composable
internal fun BerryPlotsPanel(plots: List<Plot>, now: Long, note: String?, onGather: (String) -> Unit) {
    TextBox(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Spacing.M, vertical = Spacing.M)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
            Text("Berry plots", style = MaterialTheme.typography.titleMedium, color = Pixel.Ink)
            Text(
                "Chores and maintenance you finish water a plot, and a watered tree gives 2 berries. Nothing wilts: ripe berries wait.",
                style = MaterialTheme.typography.bodySmall, color = Pixel.InkSoft,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                plots.forEachIndexed { i, plot -> PlotCell(plot, i, now, Modifier.weight(1f)) { onGather(plot.id) } }
            }
            if (note != null) Text(note, style = MaterialTheme.typography.labelMedium, color = Pixel.Ink)
        }
    }
}

@Composable
private fun PlotCell(plot: Plot, index: Int, now: Long, modifier: Modifier, onGather: () -> Unit) {
    val ripe = Plots.ripe(plot, now)
    val sheet = rememberHoenn("files/hoenn/plots/${Plots.TREES.getValue(plot.flavor)}.png")
    val dirt = rememberHoenn("files/hoenn/plots/dirt_pile.png")
    val sprout = rememberHoenn("files/hoenn/plots/sprout.png")
    Column(
        modifier.heightIn(min = Spacing.Target)
            .clickable(enabled = ripe, role = Role.Button, onClick = onGather)
            .semantics(mergeDescendants = true) { contentDescription = plotDescription(plot, index, now) }
            .padding(vertical = Spacing.XS),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        Canvas(Modifier.size((TREE_W * SCALE).dp, (TREE_H * SCALE).dp)) { drawPlot(Plots.stage(plot, now), sheet, dirt, sprout) }
        Text(
            if (ripe) "Ready" else plotTimeLeft(Plots.millisLeft(plot, now)),
            style = MaterialTheme.typography.labelMedium, color = if (ripe) Pixel.Ink else Pixel.InkSoft, textAlign = TextAlign.Center,
        )
        if (plot.watered) Text("Watered", style = MaterialTheme.typography.labelSmall, color = Pixel.Blue, textAlign = TextAlign.Center)
    }
}

private fun DrawScope.drawPlot(stage: PlotStage, sheet: ImageBitmap?, dirt: ImageBitmap?, sprout: ImageBitmap?) {
    val px = size.width / TREE_W
    fun draw(image: ImageBitmap?, srcX: Int, srcW: Int, srcH: Int) {
        if (image == null) return
        val h = (srcH * px).toInt()
        drawImage(
            image, IntOffset(srcX, 0), IntSize(srcW, srcH), IntOffset(0, size.height.toInt() - h), IntSize((srcW * px).toInt(), h),
            filterQuality = FilterQuality.None,
        )
    }
    when (stage) {
        PlotStage.DIRT -> draw(dirt, 0, 16, 16)
        PlotStage.SPROUT -> draw(sprout, 0, 16, 16)
        PlotStage.TALL -> draw(sheet, 0, TREE_W, TREE_H)
        PlotStage.FLOWERING -> draw(sheet, 2 * TREE_W, TREE_W, TREE_H)
        PlotStage.BERRIES -> draw(sheet, 4 * TREE_W, TREE_W, TREE_H)
    }
}
