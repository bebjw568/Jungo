package com.example.game

import kotlin.random.Random

sealed interface BotTurnDecision {
    data class PlayCards(val indices: List<Int>, val declaredValue: Int) : BotTurnDecision
    data object GoToJungo : BotTurnDecision
}

sealed interface BotBeatenDecision {
    data object DiscardAll : BotBeatenDecision
    data class TakeAll(val insertions: List<Pair<JungoCard, Int>>) : BotBeatenDecision
}

sealed interface BotJungoDrawDecision {
    data class CallJungo(val option: JungoPlayOption, val declaredValue: Int) : BotJungoDrawDecision
    data class InsertIntoHand(val slotIndex: Int) : BotJungoDrawDecision
    data object DiscardDrawn : BotJungoDrawDecision
}

object JungoBotEngine {

    fun chooseTurnAction(
        hand: List<JungoCard>,
        tableCombo: TableCombination?,
        difficulty: BotDifficulty,
        opponentMinHandSize: Int,
        personality: BotPersonality? = null,
        random: Random = Random.Default
    ): BotTurnDecision {
        val playable = JungoRulesEngine.findPlayableHandRanges(hand, tableCombo)
        if (playable.isEmpty()) return BotTurnDecision.GoToJungo

        // Always take an immediate winning play!
        val winningMove = playable.firstOrNull { it.count == hand.size }
        if (winningMove != null) {
            return BotTurnDecision.PlayCards(
                indices = winningMove.indices,
                declaredValue = winningMove.validValues.max()
            )
        }

        // Gambler occasionally goes to Jungo hunting for a big surprise JUNGO! play when hand is comfortable
        if (personality == BotPersonality.GAMBLER &&
            tableCombo != null &&
            hand.size >= 5 &&
            playable.none { it.count >= 2 } &&
            random.nextFloat() < 0.28f
        ) {
            return BotTurnDecision.GoToJungo
        }

        if (difficulty == BotDifficulty.CASUAL) {
            if (tableCombo != null && playable.size == 1 && hand.size > 4 && random.nextFloat() < 0.18f) {
                return BotTurnDecision.GoToJungo
            }
            val chosen = playable.sortedByDescending { it.count }.take(3).random(random)
            return BotTurnDecision.PlayCards(
                indices = chosen.indices,
                declaredValue = chosen.validValues.min()
            )
        }

        val scored = playable.map { range ->
            val remaining = JungoRulesEngine.removeIndices(hand, range.indices)
            val declared = range.validValues.max()

            var score = 0.0
            score += range.count * 26.0

            if (opponentMinHandSize <= 3) {
                score += range.count * 12.0 + declared * 2.5
            }
            score += handCohesionScore(remaining) * 9.0

            val doubleCount = range.indices.count { hand[it].isDouble }
            if (hand.size > 4 && range.count == 1) {
                score -= doubleCount * 10.0
                score -= declared * 1.4
            } else if (tableCombo == null) {
                score += (9 - declared) * 1.6
            } else if (range.count == tableCombo.count) {
                score += 8.0
            }

            // Distinct personality modifiers!
            when (personality) {
                BotPersonality.COLLECTOR -> {
                    // Loves building & unleashing 3+ card slams
                    if (range.count >= 3) score += 20.0
                    score += handCohesionScore(remaining) * 5.0
                }
                BotPersonality.SPEEDSTER -> {
                    // Prioritizes shedding maximum cards every turn
                    score += range.count * 14.0
                }
                BotPersonality.TRICKSTER -> {
                    // Hoards Double cards early, then unleashes them with multi-card ambushes late!
                    if (hand.size > 4 && doubleCount > 0 && range.count <= 2) {
                        score -= 18.0
                    } else if (hand.size <= 4 && doubleCount > 0) {
                        score += 16.0
                    }
                }
                BotPersonality.GAMBLER -> {
                    // Likes bold higher-value plays
                    score += declared * 1.8
                }
                null -> Unit
            }

            Triple(range, declared, score)
        }

        val best = scored.maxByOrNull { it.third }!!
        return BotTurnDecision.PlayCards(best.first.indices, best.second)
    }

    fun chooseBeatenCardsAction(
        hand: List<JungoCard>,
        beatenCards: List<JungoCard>,
        difficulty: BotDifficulty,
        opponentMinHandSize: Int,
        personality: BotPersonality? = null,
        random: Random = Random.Default
    ): BotBeatenDecision {
        if (beatenCards.isEmpty()) return BotBeatenDecision.DiscardAll
        if (hand.size <= 2) return BotBeatenDecision.DiscardAll

        // Speedster strongly prefers discarding beaten cards to race to 0!
        if (personality == BotPersonality.SPEEDSTER && hand.size <= 6 && beatenCards.none { it.isDouble }) {
            return BotBeatenDecision.DiscardAll
        }

        var workingHand = hand
        val initialMaxGroup = maxAdjacentGroupSize(hand)
        val initialCohesion = handCohesionScore(hand)
        val plan = mutableListOf<Pair<JungoCard, Int>>()
        var helpfulMatches = 0

        for (card in beatenCards) {
            val slot = bestInsertionSlot(workingHand, card)
            val matchesNeighbor = matchesAtSlot(workingHand, card, slot)
            if (matchesNeighbor || card.isDouble) {
                helpfulMatches++
            }
            workingHand = JungoRulesEngine.insertCard(workingHand, card, slot)
            plan.add(card to slot)
        }

        if (difficulty == BotDifficulty.CASUAL) {
            val baseChance = if (personality == BotPersonality.COLLECTOR) 0.58f else 0.35f
            val shouldTake = beatenCards.size <= 2 && hand.size <= 8 && random.nextFloat() < baseChance
            return if (shouldTake) BotBeatenDecision.TakeAll(plan) else BotBeatenDecision.DiscardAll
        }

        if (opponentMinHandSize <= 2 && hand.size <= 5) {
            return BotBeatenDecision.DiscardAll
        }

        val newMaxGroup = maxAdjacentGroupSize(workingHand)
        val newCohesion = handCohesionScore(workingHand)
        val allBeatenMatchEachOther = JungoRulesEngine.possibleComboValues(beatenCards).isNotEmpty()
        val hasHighBeaten = beatenCards.any { (it.possibleValues().maxOrNull() ?: 0) >= 6 || it.isDouble }
        val hasDoubleBeaten = beatenCards.any { it.isDouble }

        val worthTaking = when {
            personality == BotPersonality.TRICKSTER && hasDoubleBeaten && hand.size <= 9 -> true
            personality == BotPersonality.COLLECTOR && helpfulMatches >= 1 && beatenCards.size <= 3 && hand.size <= 9 -> true
            beatenCards.size >= 3 && hand.size > 6 -> false
            newMaxGroup > initialMaxGroup && helpfulMatches == beatenCards.size -> true
            helpfulMatches == beatenCards.size && (hasHighBeaten || newCohesion - initialCohesion >= 1.8) -> true
            beatenCards.size == 1 && hasDoubleBeaten && hand.size <= 8 -> true
            beatenCards.size == 2 && allBeatenMatchEachOther && helpfulMatches >= 1 && hand.size <= 6 -> true
            else -> false
        }

        return if (worthTaking) BotBeatenDecision.TakeAll(plan) else BotBeatenDecision.DiscardAll
    }

    fun chooseJungoDrawAction(
        hand: List<JungoCard>,
        drawnCard: JungoCard,
        tableCombo: TableCombination?,
        difficulty: BotDifficulty,
        personality: BotPersonality? = null,
        random: Random = Random.Default
    ): BotJungoDrawDecision {
        val jungoOptions = JungoRulesEngine.findJungoPlayOptions(hand, drawnCard, tableCombo)

        if (jungoOptions.isNotEmpty()) {
            val winningOption = jungoOptions.firstOrNull { it.handIndices.size == hand.size }
            if (winningOption != null) {
                return BotJungoDrawDecision.CallJungo(
                    option = winningOption,
                    declaredValue = winningOption.validValues.max()
                )
            }

            val bestOption = if (difficulty == BotDifficulty.CLEVER) {
                jungoOptions.maxByOrNull { option ->
                    val remaining = JungoRulesEngine.removeIndices(hand, option.handIndices)
                    option.totalCount * 22.0 + handCohesionScore(remaining) * 8.0 + (option.validValues.max())
                }!!
            } else {
                jungoOptions.first()
            }

            if (bestOption.handIndices.isNotEmpty() ||
                personality == BotPersonality.GAMBLER ||
                difficulty == BotDifficulty.CLEVER ||
                random.nextFloat() < 0.8f
            ) {
                return BotJungoDrawDecision.CallJungo(
                    option = bestOption,
                    declaredValue = bestOption.validValues.max()
                )
            }
        }

        val bestSlot = bestInsertionSlot(hand, drawnCard)
        val matchesNeighbor = matchesAtSlot(hand, drawnCard, bestSlot)
        val highValueOrDouble = drawnCard.isDouble || (drawnCard.possibleValues().maxOrNull() ?: 0) >= 7

        val shouldKeep = when {
            hand.size <= 2 && !matchesNeighbor -> false
            personality == BotPersonality.SPEEDSTER && !matchesNeighbor -> false
            personality == BotPersonality.COLLECTOR && matchesNeighbor && hand.size <= 10 -> true
            matchesNeighbor && hand.size <= 9 -> true
            drawnCard.isDouble && hand.size <= 8 -> true
            difficulty == BotDifficulty.CASUAL && highValueOrDouble && random.nextFloat() < 0.45f -> true
            else -> false
        }

        return if (shouldKeep) {
            BotJungoDrawDecision.InsertIntoHand(bestSlot)
        } else {
            BotJungoDrawDecision.DiscardDrawn
        }
    }

    fun bestInsertionSlot(hand: List<JungoCard>, card: JungoCard): Int {
        if (hand.isEmpty()) return 0
        var bestSlot = hand.size
        var bestScore = Double.NEGATIVE_INFINITY
        for (slot in 0..hand.size) {
            val candidateHand = JungoRulesEngine.insertCard(hand, card, slot)
            var score = handCohesionScore(candidateHand)
            if (matchesAtSlot(hand, card, slot)) score += 3.0
            if (score > bestScore) {
                bestScore = score
                bestSlot = slot
            }
        }
        return bestSlot
    }

    private fun matchesAtSlot(hand: List<JungoCard>, card: JungoCard, slot: Int): Boolean {
        val leftMatch = slot > 0 && shareAnyValue(hand[slot - 1], card)
        val rightMatch = slot < hand.size && shareAnyValue(hand[slot], card)
        return leftMatch || rightMatch
    }

    private fun shareAnyValue(a: JungoCard, b: JungoCard): Boolean {
        return a.possibleValues().any { b.matches(it) }
    }

    private fun maxAdjacentGroupSize(hand: List<JungoCard>): Int {
        var maxSize = 0
        for (start in hand.indices) {
            for (end in start until hand.size) {
                if (JungoRulesEngine.possibleComboValues(hand.subList(start, end + 1)).isNotEmpty()) {
                    maxSize = maxOf(maxSize, end - start + 1)
                } else {
                    break
                }
            }
        }
        return maxSize
    }

    private fun handCohesionScore(hand: List<JungoCard>): Double {
        if (hand.isEmpty()) return 100.0
        var score = 0.0
        for (i in 0 until hand.size - 1) {
            if (shareAnyValue(hand[i], hand[i + 1])) {
                score += 1.5
                if (i + 2 < hand.size &&
                    JungoRulesEngine.possibleComboValues(hand.subList(i, i + 3)).isNotEmpty()
                ) {
                    score += 2.2
                }
            }
        }
        return score
    }
}
