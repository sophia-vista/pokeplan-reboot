package app.pokeplan.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import app.pokeplan.ui.theme.LeadBox
import app.pokeplan.ui.theme.ScreenHeader
import app.pokeplan.ui.theme.SectionLabel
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
        if (trailing == null) SectionLabel("Today")
        else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.M), verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Today", Modifier.weight(1f))
            trailing()
        }
        content()
    }
}
