package app.pokeplan.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import app.pokeplan.ui.theme.LeadBox
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.PixelTitle
import app.pokeplan.ui.theme.Spacing

@Composable
internal fun ModuleHome(
    module: Module, onBack: () -> Unit, menu: @Composable () -> Unit, body: Modifier,
    title: String = module.label, gap: Dp = Spacing.L, content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(title, mark = { ModuleMark(module) }, onBack = onBack, color = module.look.header, trailing = { menu() })
        Column(Modifier.weight(1f).then(body), verticalArrangement = Arrangement.spacedBy(gap), content = content)
    }
}

@Composable
internal fun TodayBox(trailing: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    LeadBox {
        if (trailing == null) MainTitle("Today")
        else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
            MainTitle("Today", Modifier.weight(1f))
            trailing()
        }
        content()
    }
}

@Composable
private fun MainTitle(text: String, modifier: Modifier = Modifier) = PixelTitle(text, modifier.padding(top = Spacing.S).semantics { heading() })
