package com.vedmak.companion.data

/** Шаг раздела, совпавший с запросом. */
data class StepMatch(
    val stepIndex: Int,
    val stepTitle: String,
)

/** Результат поиска: раздел, релевантность и совпавшие шаги. */
data class SearchResult(
    val section: Section,
    val score: Int,
    val matchedSteps: List<StepMatch>,
)

/**
 * Простой полнотекстовый поиск по разделам и шагам.
 * Русские окончания срезаются лёгким стеммером, поэтому «битва с монстром»
 * находит «Начало битвы» и «Победа над монстром».
 */
object Search {

    /** Служебные слова, не влияющие на поиск. */
    private val stopWords = setOf(
        "и", "в", "во", "с", "со", "на", "по", "к", "ко", "о", "об", "от", "до",
        "для", "как", "что", "чтобы", "не", "у", "за", "из", "или", "а", "же",
        "бы", "то", "при", "это", "мне", "надо", "нужно",
    )

    /** Частые окончания русских слов — от длинных к коротким. */
    private val endings = listOf(
        "иями", "ями", "ами", "иях", "иям", "ется", "ится",
        "ешь", "ишь", "ого", "его", "ому", "ему", "ыми", "ими",
        "ях", "ах", "ям", "ам", "ей", "ой", "ий", "ый", "ая", "яя",
        "ое", "ее", "ие", "ые", "ов", "ев", "ом", "ем", "им", "ым",
        "ую", "юю", "ть", "ет", "ут", "ют", "ит", "ат", "ят",
        "у", "ю", "а", "я", "ы", "и", "е", "о", "ь",
    ).sortedByDescending { it.length }

    /** Срезает одно окончание, оставляя основу не короче 3 символов. */
    fun stem(word: String): String {
        val w = word.lowercase().replace('ё', 'е')
        for (end in endings) {
            if (w.length - end.length >= 3 && w.endsWith(end)) {
                return w.dropLast(end.length)
            }
        }
        return w
    }

    private fun tokens(text: String): List<String> =
        text.lowercase().replace('ё', 'е')
            .split(Regex("[^a-zа-я0-9]+"))
            .filter { it.isNotBlank() }

    /** Совпадение основ: равенство или одна является началом другой. */
    private fun matches(queryStem: String, wordStem: String): Boolean =
        wordStem == queryStem ||
            (queryStem.length >= 3 && wordStem.startsWith(queryStem)) ||
            (wordStem.length >= 3 && queryStem.startsWith(wordStem))

    /**
     * Ищет по всем разделам (включая сценарии). Раздел попадает в результаты,
     * только если каждое значимое слово запроса найдено хотя бы где-то в нём.
     */
    fun search(query: String, playerCount: Int): List<SearchResult> {
        val queryStems = tokens(query)
            .filterNot { it in stopWords }
            .map(::stem)
            .filter { it.length >= 2 }
            .distinct()
        if (queryStems.isEmpty()) return emptyList()

        val players = playerCount.coerceIn(1, 5)
        val results = mutableListOf<SearchResult>()

        for (section in Content.allSections(players)) {
            val steps = section.buildSteps(players)
            val titleStems = tokens(section.title).map(::stem)
            val subtitleStems = tokens(section.subtitle).map(::stem)
            val keywordStems = section.keywords.flatMap(::tokens).map(::stem)
            val stepStems = steps.map { step ->
                tokens(step.title).map(::stem) to tokens(step.body).map(::stem)
            }

            var score = 0
            var allTokensFound = true
            val matchedStepIndices = sortedSetOf<Int>()

            for (q in queryStems) {
                var tokenScore = 0
                if (titleStems.any { matches(q, it) }) tokenScore = maxOf(tokenScore, 10)
                if (keywordStems.any { matches(q, it) }) tokenScore = maxOf(tokenScore, 8)
                if (subtitleStems.any { matches(q, it) }) tokenScore = maxOf(tokenScore, 6)
                stepStems.forEachIndexed { i, (titleWords, bodyWords) ->
                    when {
                        titleWords.any { matches(q, it) } -> {
                            tokenScore = maxOf(tokenScore, 5)
                            matchedStepIndices += i
                        }
                        bodyWords.any { matches(q, it) } -> {
                            tokenScore = maxOf(tokenScore, 2)
                            matchedStepIndices += i
                        }
                    }
                }
                if (tokenScore == 0) {
                    allTokensFound = false
                    break
                }
                score += tokenScore
            }
            if (!allTokensFound) continue

            results += SearchResult(
                section = section,
                score = score,
                matchedSteps = matchedStepIndices.map { StepMatch(it, steps[it].title) },
            )
        }
        return results.sortedByDescending { it.score }
    }
}
