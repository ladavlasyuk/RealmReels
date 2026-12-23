package com.realmreels.skaghotcmqc

import com.realmreels.skaghotcmqc.game.*
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class EngineTest {
    private val engine = Engine(Random(34677))

    @Test fun noDuplicateAwardsForOverlappingPaths() {
        val board = MutableList(15) { it+10 }
        assertTrue(engine.matches(board).isEmpty())
        listOf(10,6,2,8,14).forEach { board[it]=1 }
        board[6] = WILD
        assertEquals(listOf(listOf(10,6,2,8,14)),engine.matches(board))
        board[6] = 4
        assertEquals(listOf(listOf(2,8,14)),engine.matches(board))
    }

    @Test fun wildsCanJoinTwoDifferentRuns() {
        val board = MutableList(15) { it+20 }
        listOf(1,1,WILD,2,2).forEachIndexed { i,n -> board[i]=n }
        assertEquals(listOf(listOf(0,1,2),listOf(2,3,4)),engine.matches(board))
    }

    @Test fun allWorldsReachVictoryWithThreeBonusTurns() {
        for (world in realms.indices) repeat(75) {
            var run = engine.newRun(world)
            val realm = realms[world]
            var turnsInBonus=0
            assertTrue(engine.matches(run.board).isEmpty())
            while (true) {
                val held=run.turns%6-1
                val result=engine.roll(world,run,held)
                if (held>=0) for(i in held..14 step 5)
                    assertEquals(run.board[i],result.waves.first().board[i])
                assertEquals(run.score+result.gained,result.run.score)
                assertEquals(result.gained,result.waves.sumOf { it.points })
                assertTrue(result.run.collected in run.collected..realm.count)
                assertTrue(result.waves.size in 1..if (world==3) 5 else 1)
                if (run.bonus>0) {
                    turnsInBonus++
                    assertEquals(run.bonus-1,result.run.bonus)
                    assertTrue(result.waves.all { it.multiplier%2==0 })
                }
                if (result.run.bonus>0) {
                    assertEquals(realm.count,result.run.collected)
                    assertTrue(result.run.score>=realm.target)
                }
                run=Run.decode(result.run.encode())
                assertEquals(result.run,run)
                assertTrue(run.turns<200)
                if (result.stars>0) {
                    assertEquals(3,turnsInBonus)
                    assertEquals(when {
                        run.turns <= realm.par+3 -> 3
                        run.turns <= realm.par+9 -> 2
                        else -> 1
                    },result.stars)
                    break
                }
            }
        }
    }

    @Test fun worldModifiers() {
        val seen=mutableSetOf<Int>()
        for (world in realms.indices) repeat(80) {
            val initial = engine.newRun(world).copy(streak=3)
            val result = engine.roll(world,initial)
            val w = result.waves.first()
            when (world) {
                0 -> if (WILD in w.board) {
                    seen.add(world)
                    assertEquals(w.board.count { it==WILD }.coerceAtMost(3),result.run.collected)
                }
                1 -> if (w.grown>=0) {
                    seen.add(world)
                    assertTrue(w.grown in w.hits)
                }
                2 -> if (0 in w.board) {
                    seen.add(world)
                    assertEquals(2,w.multiplier)
                }
                3 -> if (w.hits.isNotEmpty()) {
                    seen.add(world)
                    assertTrue(result.waves.size>1)
                    assertTrue(result.run.collected>=w.hits.size)
                }
                4 -> {
                    seen.add(world)
                    assertEquals(4,w.multiplier)
                }
            }
        }
        assertEquals(realms.indices.toSet(),seen)
    }
}
