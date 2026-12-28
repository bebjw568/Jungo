package com.example

import com.example.game.CardValue
import com.example.game.JungoCard
import com.example.game.JungoRulesEngine
import com.example.game.TableCombination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JungoRulesEngineTest {

    @Test
    fun standardDeckHasExact72Cards() {
        val deck = JungoRulesEngine.createStandardDeck()
        assertEquals(72, deck.size)
        val singles = deck.filter { !it.isDouble }
        val doubles = deck.filter { it.isDouble }
        assertEquals(64, singles.size)
        assertEquals(8, doubles.size)
        for (v in 1..8) {
            assertEquals(8, singles.count { (it.cardValue as CardValue.Single).value == v })
        }
        assertEquals(2, doubles.count { it.cardValue == CardValue.Double(1, 2) })
        assertEquals(2, doubles.count { it.cardValue == CardValue.Double(3, 4) })
        assertEquals(2, doubles.count { it.cardValue == CardValue.Double(5, 6) })
        assertEquals(2, doubles.count { it.cardValue == CardValue.Double(7, 8) })
    }

    @Test
    fun dealCountsMatchOfficialTable() {
        assertEquals(10, JungoRulesEngine.cardsPerPlayer(2))
        assertEquals(10, JungoRulesEngine.cardsPerPlayer(3))
        assertEquals(8, JungoRulesEngine.cardsPerPlayer(4))
        assertEquals(8, JungoRulesEngine.cardsPerPlayer(5))
    }

    @Test
    fun strongerComboBeatsByHigherValueOrMoreCards() {
        val twoFours = TableCombination(
            cards = listOf(
                JungoCard(1, CardValue.Single(4)),
                JungoCard(2, CardValue.Single(4))
            ),
            declaredValue = 4,
            ownerId = 0,
            ownerName = "Lee"
        )
        // Two 7s beat two 4s
        val twoSevens = listOf(
            JungoCard(3, CardValue.Single(7)),
            JungoCard(4, CardValue.Single(7))
        )
        assertEquals(listOf(7), JungoRulesEngine.validBeatingValues(twoSevens, twoFours))

        // Three 1s beat two 4s (more cards regardless of value)
        val threeOnes = listOf(
            JungoCard(5, CardValue.Single(1)),
            JungoCard(6, CardValue.Single(1)),
            JungoCard(7, CardValue.Single(1))
        )
        assertEquals(listOf(1), JungoRulesEngine.validBeatingValues(threeOnes, twoFours))

        // Two 3s cannot beat two 4s
        val twoThrees = listOf(
            JungoCard(8, CardValue.Single(3)),
            JungoCard(9, CardValue.Single(3))
        )
        assertTrue(JungoRulesEngine.validBeatingValues(twoThrees, twoFours).isEmpty())
    }

    @Test
    fun doubleCardCanActAsEitherValueAndPairsWithMatchingNeighbors() {
        val hand = listOf(
            JungoCard(1, CardValue.Single(4)),
            JungoCard(2, CardValue.Double(3, 4)),
            JungoCard(3, CardValue.Single(4))
        )
        assertEquals(listOf(4), JungoRulesEngine.possibleComboValues(hand))
        // Solo double card 3/4 can be either 3 or 4 when table is empty
        assertEquals(listOf(3, 4), JungoRulesEngine.validBeatingValues(listOf(hand[1]), null))
        // Against a single 3 on table, solo double 3/4 can only beat as 4
        val singleThree = TableCombination(
            cards = listOf(JungoCard(10, CardValue.Single(3))),
            declaredValue = 3,
            ownerId = 1,
            ownerName = "Bot"
        )
        assertEquals(listOf(4), JungoRulesEngine.validBeatingValues(listOf(hand[1]), singleThree))
    }

    @Test
    fun lawOfTheJungoFindsSoloAndHandCombinedOptions() {
        val singleFive = TableCombination(
            cards = listOf(JungoCard(20, CardValue.Single(5))),
            declaredValue = 5,
            ownerId = 1,
            ownerName = "Bot"
        )
        val hand = listOf(
            JungoCard(1, CardValue.Single(3)),
            JungoCard(2, CardValue.Single(3)),
            JungoCard(3, CardValue.Single(7))
        )
        // Draw a 3: cannot beat 5 solo, CAN beat 5 by calling JUNGO with hand indices [0], [1], or [0,1]
        val drawnThree = JungoCard(30, CardValue.Single(3))
        val optionsForThree = JungoRulesEngine.findJungoPlayOptions(hand, drawnThree, singleFive)
        assertFalse(optionsForThree.any { it.handIndices.isEmpty() })
        assertTrue(optionsForThree.any { it.handIndices == listOf(0, 1) && it.totalCount == 3 })

        // Draw a 7: CAN beat 5 solo OR with hand index [2]
        val drawnSeven = JungoCard(31, CardValue.Single(7))
        val optionsForSeven = JungoRulesEngine.findJungoPlayOptions(hand, drawnSeven, singleFive)
        assertTrue(optionsForSeven.any { it.handIndices.isEmpty() && it.validValues == listOf(7) })
        assertTrue(optionsForSeven.any { it.handIndices == listOf(2) && it.totalCount == 2 })
    }
}
