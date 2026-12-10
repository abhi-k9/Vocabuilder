# Changelog

## 1.5.1

- Undo the final answer directly from the session summary. Empty-session actions can be reached
  by scrolling on short screens.
- Quiz choices stay in place when selecting an answer or starring a card. A quiz now generates
  choices once per turn and skips the flashcard dictionary preload. Today and Decks also allocate
  fewer objects when counting learning progress.
- Word details show the date an overdue review was due. History keeps its selected day across
  screen recreation and reads the latest counts for that day.
- Screen readers can announce a word's star state and identify the new-words-per-day slider.
- Expanded the developer guide with first-run instructions and focused test commands.

## 1.5.0

- Added 50 words for reasoning about evidence and arguments, with original examples, usage notes
  and related-word definitions. The offline collection now has **1,250 words in 25 decks**.
- Words search reuses an alphabetical index as you type. The search and progress filter survive
  screen recreation, and **Show all words** clears both when a search has no matches.
- With shuffle off, daily reviews now keep the oldest due words first. Undo in long study sessions
  uses less memory.
- Fresh installs read each pack once. If an updated pack cannot be decoded, its previous copy
  stays available and other packs can still update.

## 1.4.0

- Added **Recent words** at the top of **Your progress → History**: the last 20 distinct words
  answered, newest first, with meanings and review times. Tap a word to open its details.
- Expanded the offline GRE collection from 1,000 to **1,200 words in 24 decks**, adding one common,
  one intermediate, and two advanced decks. Each new word has an original definition and example,
  with synonyms, antonyms, and usage notes where appropriate.
- Added 20 secondary senses for words such as *abstract*, *attribute*, *conviction*, *defer*,
  *gravity*, and *warrant*, and refreshed the related-word dictionary.
- Existing word IDs, review schedules, stars, known-word marks, and answer history are preserved
  when the expanded collection is imported after updating the app.
