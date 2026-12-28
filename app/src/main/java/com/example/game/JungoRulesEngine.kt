package com.example.game

import kotlin.random.Random

/**
 * Pure, deterministic rules engine implementing the complete Happy Camper Jungo ruleset:
 * - 72-card deck: 64 number cards (1..8, 8 of each) + 8 Double cards (1/2, 3/4, 5/6, 7/8, 2 of each)
 * - 2-3 players: 10 cards each; 4-5 players: 8 cards each
 * - Strict hand order (never rearrange)
 * - Beat table combo with same count + higher value, OR strictly more cards of any value
 * - Beaten cards: take ALL into hand anywhere (even split across different slots) OR discard ALL
 * - Go to the Jungo: draw 1 -> insert anywhere, discard, or call JUNGO! (solo or + adjacent hand cards)
 * - Double cards can assume either value whenever played and are never permanently locked in hand
 */
object JungoRulesEngine {

    fun createStandardDeck(): List<JungoCard> {
        val cards = ArrayList<JungoCard>(72)
        var nextId = 1
        for (value in 1..8) {
            repeat(8) {
                cards.add(JungoCard(id = nextId++, cardValue = CardValue.Single(value)))
            }
        }
        val doublePairs = listOf(1 to 2, 3 to 4, 5 to 6, 7 to 8)
        for ((low, high) in doublePairs) {
            repeat(2) {
                cards.add(JungoCard(id = nextId++, cardValue = CardValue.Double(low, high)))
            }
        }
        return cards
    }

    fun cardsPerPlayer(playerCount: Int): Int = if (playerCount <= 3) 10 else 8

    fun possibleComboValues(cards: List<JungoCard>): List<Int> {
        if (cards.isEmpty()) return emptyList()
        return (1..8).filter { candidate ->
            cards.all { card -> card.matches(candidate) }
        }
    }

    fun isStrongerThan(
        cardCount: Int,
        declaredValue: Int,
        tableCombo: TableCombination?
    ): Boolean {
        if (cardCount <= 0) return false
        if (tableCombo == null) return true
        return when {
            cardCount > tableCombo.count -> true
            cardCount == tableCombo.count && declaredValue > tableCombo.declaredValue -> true
            else -> false
        }
    }

    fun validBeatingValues(
        cards: List<JungoCard>,
        tableCombo: TableCombination?
    ): List<Int> {
        if (cards.isEmpty()) return emptyList()
        return possibleComboValues(cards).filter { candidate ->
            isStrongerThan(cards.size, candidate, tableCombo)
        }
    }

    fun isContiguous(indices: List<Int>): Boolean {
        if (indices.isEmpty()) return false
        val sorted = indices.sorted()
        for (i in 1 until sorted.size) {
            if (sorted[i] != sorted[i - 1] + 1) return false
        }
        return true
    }

    fun validateHandSelection(
        hand: List<JungoCard>,
        indices: List<Int>,
        tableCombo: TableCombination?
    ): List<Int> {
        if (!isContiguous(indices)) return emptyList()
        if (indices.any { it !in hand.indices }) return emptyList()
        val cards = indices.sorted().map { hand[it] }
        return validBeatingValues(cards, tableCombo)
    }

    /**
     * Finds every legal contiguous slice in [hand] that can beat [tableCombo].
     */
    fun findPlayableHandRanges(
        hand: List<JungoCard>,
        tableCombo: TableCombination?
    ): List<PlayableRange> {
        val result = mutableListOf<PlayableRange>()
        for (start in hand.indices) {
            for (end in start until hand.size) {
                val slice = hand.subList(start, end + 1)
                val possible = possibleComboValues(slice)
                if (possible.isEmpty()) {
                    // Extending further can never share a common value
                    break
                }
                val beating = possible.filter { isStrongerThan(slice.size, it, tableCombo) }
                if (beating.isNotEmpty()) {
                    result.add(
                        PlayableRange(
                            indices = (start..end).toList(),
                            validValues = beating
                        )
                    )
                }
            }
        }
        return result
    }

    /**
     * Finds all card indices in [hand] that participate in at least one valid playable move.
     */
    fun playableCardIndices(
        hand: List<JungoCard>,
        tableCombo: TableCombination?
    ): Set<Int> {
        return findPlayableHandRanges(hand, tableCombo)
            .flatMap { it.indices }
            .toSet()
    }

    /**
     * Computes the intuitive next selection state when the player taps index [tappedIndex].
     * Enforces adjacency and shared-value compatibility while allowing quick switching.
     */
    fun toggleSelection(
        hand: List<JungoCard>,
        currentSelection: List<Int>,
        tappedIndex: Int
    ): List<Int> {
        if (tappedIndex !in hand.indices) return currentSelection
        val sorted = currentSelection.sorted()
        if (sorted.isEmpty()) return listOf(tappedIndex)

        if (tappedIndex in sorted) {
            return when {
                sorted.size == 1 -> emptyList()
                tappedIndex == sorted.first() -> sorted.drop(1)
                tappedIndex == sorted.last() -> sorted.dropLast(1)
                else -> listOf(tappedIndex)
            }
        }

        // Try extending directly adjacent or spanning a compatible contiguous slice
        val minIdx = minOf(sorted.first(), tappedIndex)
        val maxIdx = maxOf(sorted.last(), tappedIndex)
        val spanIndices = (minIdx..maxIdx).toList()
        val spanCards = spanIndices.map { hand[it] }
        return if (possibleComboValues(spanCards).isNotEmpty()) {
            spanIndices
        } else {
            // Incompatible card tapped: pivot immediately to a fresh single-card selection
            listOf(tappedIndex)
        }
    }

    /**
     * Finds all legal Law of the Jungo plays using [drawnCard] either alone or combined
     * with a contiguous group of matching cards from [hand].
     */
    fun findJungoPlayOptions(
        hand: List<JungoCard>,
        drawnCard: JungoCard,
        tableCombo: TableCombination?
    ): List<JungoPlayOption> {
        val options = mutableListOf<JungoPlayOption>()

        // 1. Solo drawn card option
        val soloValues = validBeatingValues(listOf(drawnCard), tableCombo)
        if (soloValues.isNotEmpty()) {
            options.add(JungoPlayOption(handIndices = emptyList(), validValues = soloValues))
        }

        // 2. Drawn card + contiguous matching slice from hand
        for (start in hand.indices) {
            for (end in start until hand.size) {
                val slice = hand.subList(start, end + 1)
                val combined = slice + drawnCard
                val possible = possibleComboValues(combined)
                if (possible.isEmpty()) break
                val beating = possible.filter { isStrongerThan(combined.size, it, tableCombo) }
                if (beating.isNotEmpty()) {
                    options.add(
                        JungoPlayOption(
                            handIndices = (start..end).toList(),
                            validValues = beating
                        )
                    )
                }
            }
        }

        // Sort biggest combo first so players/UI highlight strong plays cleanly
        return options.sortedWith(
            compareByDescending<JungoPlayOption> { it.totalCount }
                .thenByDescending { it.validValues.maxOrNull() ?: 0 }
        )
    }

    fun insertCard(hand: List<JungoCard>, card: JungoCard, slotIndex: Int): List<JungoCard> {
        val clamped = slotIndex.coerceIn(0, hand.size)
        val mutable = hand.toMutableList()
        mutable.add(clamped, card)
        return mutable
    }

    fun removeIndices(hand: List<JungoCard>, indices: List<Int>): List<JungoCard> {
        val removeSet = indices.toSet()
        return hand.filterIndexed { idx, _ -> idx !in removeSet }
    }

    /**
     * Ensures the draw pile has a card by shuffling the discard pile if the draw pile is empty.
     * Returns Triple(newDrawPile, newDiscardPile, didReshuffle).
     */
    fun ensureDrawPile(
        drawPile: List<JungoCard>,
        discardPile: List<JungoCard>,
        random: Random = Random.Default
    ): Triple<List<JungoCard>, List<JungoCard>, Boolean> {
        if (drawPile.isNotEmpty()) {
            return Triple(drawPile, discardPile, false)
        }
        if (discardPile.isEmpty()) {
            return Triple(emptyList(), emptyList(), false)
        }
        return Triple(discardPile.shuffled(random), emptyList(), true)
    }
}
