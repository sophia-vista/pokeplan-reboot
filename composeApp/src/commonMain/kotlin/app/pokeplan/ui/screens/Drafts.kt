package app.pokeplan.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import app.pokeplan.ui.AppModel

internal class FormDraft(private val all: MutableMap<String, MutableMap<String, Any>>, private val key: String) {
    private val values = all.getOrPut(key) { mutableMapOf() }

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> value(name: String, make: () -> T): T = values.getOrPut(name, make) as T

    fun drop() { all.remove(key) }

    fun then(next: () -> Unit): () -> Unit = { drop(); next() }
}

@Composable
internal fun AppModel.formDraft(key: String): FormDraft = remember(key) { FormDraft(formDrafts, key) }

@Composable
internal fun <T : Any> FormDraft.kept(name: String, make: () -> T): T = remember(this) { value(name, make) }

@Composable
internal fun <T : Any> FormDraft.saved(name: String, make: () -> T): T = rememberSaveable(this) { value(name, make) }
