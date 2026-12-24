package com.sleeplock.core.task

import kotlin.random.Random

data class Word(
    val word: String,
    val meaning: String,
    val phonetic: String? = null,
)

data class WordBank(val words: List<Word>) {
    val size: Int get() = words.size
    fun all(): List<Word> = words
    fun sample(count: Int, rng: Random = Random.Default): List<Word> =
        words.shuffled(rng).take(count.coerceAtMost(words.size))

    companion object {
        val EMPTY = WordBank(emptyList())
    }
}