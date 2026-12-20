# Content guide

The word packs ship inside the app, in
[`core/content/src/main/assets/content`](../core/content/src/main/assets/content). Every definition
and example sentence in the packs is original. The [dictionary](#dictionary)
of their synonyms and antonyms mostly comes from Open English WordNet.

## Files

```
content/
  index.json          {"packs": ["gre"]}: the packs, in order
  gre/
    pack.json         the pack's id, name and deck files, in study order
    common-01.json    one deck: its level, its number within the level and its words
    …
  dictionary/         meanings of the synonyms and antonyms that aren't words of the packs
```

This example shows a single word in a deck.

```json
{
  "level": "common",
  "number": 1,
  "words": [
    {
      "word": "abate",
      "senses": [
        {
          "pos": "verb",
          "definition": "to become less intense or widespread",
          "example": "By evening the storm had abated, and the ferries started running again."
        }
      ],
      "synonyms": ["subside", "wane", "ebb", "lessen"],
      "antonyms": ["intensify", "escalate"],
      "note": "An optional sentence on usage, tone or a common confusion."
    }
  ]
}
```

- Pack and deck lists must be nonempty. Use unique names containing only letters A–Z or a–z,
  digits, hyphens and underscores. The pack ID must match its folder.
- `level` is `common`, `intermediate` or `advanced`. The allowed values for `pos` are `noun`,
  `verb`, `adjective` and `adverb`. Every word needs at least one sense. Unknown keys fail validation.
- A word's id is the pack and the word, such as `gre:abate` (`gre:bete-noire` for "bête noire").
  Learners' progress is keyed by it, so when correcting a word's spelling, add `"id"` with the old id
  to keep their progress. An explicit ID must be unique and start with the pack ID and a colon.
- Decks hold up to 60 words, ordered by level, then numbered from 1 within each level.

## Adding a deck

Add the JSON file under its pack and list its file stem in `pack.json` at the end of the
matching level. The next level follows it in the manifest. Deck IDs use the pack ID and file stem,
so an insertion can shift the display order while preserving existing deck IDs. Word IDs are
independent of their deck and position. The content fingerprint covers the manifest and the
listed deck files in order, so editing either triggers a transactional import on the next launch.
If an updated pack fails validation during import, the installed copy remains available.
Reordering packs in `index.json` changes their display order without replacing unchanged decks.

Refresh the related-word dictionary after adding headwords as well as after changing their
links. A former dictionary entry can become a study word. Remove its entry from `written.json`
if it had one there, regenerate `wordnet.json`, then run the content tests below.

## Style

- **Definitions** start in lowercase and have no final period. They don't use the word itself.
  Put qualifiers first in parentheses, as in "(of a disease) not harmful".
- **Examples** are full sentences that use the word, or one of its forms ("abated" for "abate"),
  in a way that makes its meaning clear from context.
- List the most common sense first. Add other senses when they are tested or commonly encountered.
- **Synonyms and antonyms** are lowercase, a few of each, closest first.
- **Notes** explain potential mistakes, such as a confusable word ("adverse" and "averse"), a
  secondary meaning, or a meaning that's the opposite of what it looks like ("enervate").

## Dictionary

Synonyms and antonyms that aren't words of the packs show meanings from the dictionary, in
`content/dictionary`. The [README](../README.md#words) credits the source.

```
dictionary/
  wordnet.json        meanings from Open English WordNet, made by scripts/build-dictionary.py
  written.json        meanings written for Vocabuilder, of the words WordNet doesn't have
  LICENSE.txt         Open English WordNet's license, which must ship with its meanings
```

Each JSON file contains entries with one or more senses. WordNet examples are optional.

```json
{"entries": [
{"word": "subside", "senses": [{"pos": "verb", "definition": "wear off or die down", "example": "The pain subsided"}]}
]}
```

Every related word outside the study packs needs exactly one dictionary entry. Remove entries
that are no longer referenced. Run the following commands from the repository root with Python
3.9 or newer.

```bash
python3 scripts/build-dictionary.py
./gradlew :core:content:testDebugUnitTest
```

The script downloads Open English WordNet 2025 (about 11 MB) into `build/` on first use.
For an offline rebuild, supply the path to `english-wordnet-2025.xml.gz` as the argument.
Both paths verify the source checksum before parsing. The script selects up to three relevant
senses per word and replaces `wordnet.json` only after writing the complete file.

Write entries for missing words in `written.json` using the pack style, including an example
for every sense. Written entries also override WordNet definitions. Rerun both commands
until the script reports zero missing words and the tests pass. Commit both dictionary files
if they changed, along with the pack edits.
