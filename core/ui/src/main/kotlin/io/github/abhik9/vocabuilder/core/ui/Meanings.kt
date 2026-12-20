package io.github.abhik9.vocabuilder.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import io.github.abhik9.vocabuilder.core.designsystem.theme.VocabuilderTheme
import io.github.abhik9.vocabuilder.core.model.Meaning
import io.github.abhik9.vocabuilder.core.model.Word

/** Cards open a sheet for every link. Word pages can also navigate directly to other study words. */
@Composable
fun WordMeanings(
    word: Word,
    linkedWords: Set<String> = emptySet(),
    compact: Boolean = false,
    onLookUp: (String) -> Unit,
) {
    Senses(word.senses, compact)
    RelatedWords(stringResource(R.string.core_ui_synonyms), word.synonyms, linkedWords, compact, onLookUp)
    RelatedWords(stringResource(R.string.core_ui_antonyms), word.antonyms, linkedWords, compact, onLookUp)
    word.note?.let { note ->
        Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = note,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(if (compact) 12.dp else 16.dp),
            )
        }
    }
}

/** Related words as chips: those that are words of the app open their page, the others show their meanings. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelatedWords(
    title: String,
    words: List<String>,
    linkedWords: Set<String>,
    compact: Boolean,
    onLookUp: (String) -> Unit,
) {
    if (words.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 4.dp)) {
        val dictionaryIcon: @Composable () -> Unit = {
            Icon(
                Icons.AutoMirrored.Outlined.MenuBook,
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        }
        val labelStyle = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall
        Text(title, style = labelStyle, color = MaterialTheme.colorScheme.primary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            words.forEach { related ->
                AssistChip(
                    onClick = { onLookUp(related) },
                    label = { Text(related) },
                    leadingIcon = if (related in linkedWords) null else dictionaryIcon,
                )
            }
        }
    }
}

/** A word's meanings, one after the other in the enclosing column, numbered if there are several. */
@Composable
private fun Senses(senses: List<Meaning>, compact: Boolean) {
    val definitionStyle = if (compact) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleMedium
    val exampleStyle = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge
    senses.forEachIndexed { index, sense ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (senses.size > 1) {
                Text(
                    text = stringResource(R.string.core_ui_sense_number, index + 1),
                    style = definitionStyle,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = sense.partOfSpeech.label(),
                    style = MaterialTheme.typography.labelLarge,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = sense.definition, style = definitionStyle)
                sense.example?.let { example ->
                    Text(
                        text = example,
                        style = exampleStyle,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * A synonym or antonym looked up from a word: its meanings, from its own card if it's a word of the app or else from
 * the dictionary, with a button to hear it.
 *
 * @param fromWordNet credits Open English WordNet, as its license requires, when the meanings come from it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordMeaningSheet(
    word: String,
    meanings: List<Meaning>,
    fromWordNet: Boolean,
    canPronounce: Boolean,
    onPronounce: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = word,
                    style = VocabuilderTheme.wordTypography.title,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (canPronounce) PronounceButton(onPronounce)
            }
            if (meanings.isEmpty()) {
                Text(
                    text = stringResource(R.string.core_ui_no_meaning),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Senses(meanings, compact = true)
            }
            if (fromWordNet) {
                Text(
                    text = stringResource(R.string.core_ui_wordnet_credit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
