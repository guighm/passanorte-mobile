package br.edu.uea.passanorte.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.edu.uea.passanorte.AppLanguage
import br.edu.uea.passanorte.R

@Composable
internal fun LanguageSelector(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val current = AppLanguage.current(context)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((tag, label) in listOf("pt-BR" to R.string.language_portuguese, "en" to R.string.language_english)) {
            FilterChip(
                selected = current == tag,
                onClick = { if (AppLanguage.change(context, tag)) context.activity()?.recreate() },
                label = { Text(stringResource(label)) },
            )
        }
    }
}

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}
