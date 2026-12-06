package br.edu.uea.passanorte.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.edu.uea.passanorte.AppLanguage
import br.edu.uea.passanorte.R
import br.edu.uea.passanorte.ui.theme.BodyText
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

@Composable
internal fun AttractionHistoryText(
    original: String,
    body: @Composable (String) -> Unit = { HistoryBody(it) },
) {
    if (AppLanguage.locale().language != "en" || original.isBlank()) {
        body(original)
        return
    }

    var attempt by remember(original) { mutableIntStateOf(0) }
    val translation by key(original, attempt) {
        produceState<Result<String>?>(initialValue = null) {
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.PORTUGUESE)
                .setTargetLanguage(TranslateLanguage.ENGLISH)
                .build()
            value = try {
                Translation.getClient(options).use { translator ->
                    translator.downloadModelIfNeeded().await()
                    Result.success(translator.translate(original).await())
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Result.failure(failure)
            }
        }
    }

    val english = translation?.getOrNull()
    body(english ?: original)
    when {
        translation == null -> Text(
            stringResource(R.string.history_translation_loading),
            style = MaterialTheme.typography.labelSmall,
            color = BodyText,
        )
        english == null -> {
            Text(
                stringResource(R.string.history_translation_unavailable),
                style = MaterialTheme.typography.labelSmall,
                color = BodyText,
            )
            TextButton(onClick = { attempt++ }) {
                Text(stringResource(R.string.history_translation_retry))
            }
        }
        else -> TranslationAttribution()
    }
}

@Composable
private fun HistoryBody(text: String) {
    Text(text, fontSize = 16.sp, lineHeight = 24.sp, color = BodyText)
}

@Composable
private fun TranslationAttribution() {
    var showDetails by remember { mutableStateOf(false) }
    TextButton(onClick = { showDetails = true }) {
        Image(
            painter = painterResource(
                if (isSystemInDarkTheme()) R.drawable.google_translate_dark else R.drawable.google_translate_light
            ),
            contentDescription = stringResource(R.string.history_translation_attribution),
            modifier = Modifier.width(176.dp).height(16.dp),
        )
    }
    if (showDetails) {
        AlertDialog(
            onDismissRequest = { showDetails = false },
            title = { Text(stringResource(R.string.history_translation_attribution)) },
            text = { Text(stringResource(R.string.history_translation_terms)) },
            confirmButton = {
                TextButton(onClick = { showDetails = false }) { Text(stringResource(R.string.ui_fechar)) }
            },
        )
    }
}
