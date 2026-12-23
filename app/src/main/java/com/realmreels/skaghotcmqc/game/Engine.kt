package com.realmreels.skaghotcmqc.game

import kotlin.random.Random

data class Realm(val title: String, val target: Int, val quest: String, val count: Int,
                 val power: String, val hint: String, val par: Int)

val realms = listOf(
    Realm("Cosmic Frontier", 1200, "Land wilds", 3, "Cosmic Wilds",
        "Glowing portals stand in for any symbol. Every portal that lands counts toward your goal.", 12),
    Realm("Jungle Secrets", 2000, "Expand pairs", 4, "Wild Growth",
        "An adjacent pair can spread into a third reel on its row. Look for the GROW label on a new match.", 13),
    Realm("Pharaoh’s Legacy", 2700, "Land ankhs", 10, "Ancient Power",
        "A golden ankh doubles all matches for that turn. Each ankh counts even when nothing matches.", 14),
    Realm("Ocean Abyss", 2400, "Clear symbols", 24, "Tidal Cascade",
        "Matched symbols vanish. Fresh symbols fall in and can score again for up to five waves.", 15),
    Realm("Inferno Island", 4200, "Win with fire", 4, "Blazing Streak",
        "Consecutive scoring turns raise the multiplier up to ×5. Score at ×2 or higher to collect fire.", 18)
)

const val WILD = 8
data class Run(val board: List<Int>, val score: Int = 0, val collected: Int = 0,
               val turns: Int = 0, val streak: Int = 0, val bonus: Int = 0) {
    fun encode() = (board + listOf(score, collected, turns, streak, bonus)).joinToString(",")
    companion object {
        fun decode(s: String): Run {
            val a = s.split(',').map(String::toInt)
            return Run(a.take(15),a[15],a[16],a[17],a[18],a[19])
        }
    }
}

data class Wave(val board: List<Int>, val matches: List<List<Int>>, val points: Int,
                val multiplier: Int, val grown: Int = -1) {
    val hits = matches.flatten().toSet()
}
data class Result(val run: Run, val waves: List<Wave>, val stars: Int, val xp: Int, val gained: Int)

class Engine(private val rng: Random = Random.Default) {
    // Row-major paths. Short diagonals and both chevrons count, even mid-line.
    private val paths = buildList {
        repeat(3) { row -> add(List(5) { it + row*5 }) }
        repeat(3) { add(listOf(it, it+6, it+12)); add(listOf(it+10, it+6, it+2)) }
        add(listOf(0,6,12,8,4))
        add(listOf(10,6,2,8,14))
    }
    fun matches(board: List<Int>): List<List<Int>> {
        val lines = mutableListOf<List<Int>>()
        for (path in paths) for (start in 0..path.size-3) {
            var symbol = WILD
            var end = start
            while (end < path.size) {
                val v = board[path[end]]
                if (symbol == WILD) symbol = v
                if (v != WILD && v != symbol) break
                end++
            }
            if (end-start >= 3) lines.add(path.subList(start, end))
        }
        val distinct = lines.distinct()
        return distinct.filter { l -> distinct.none { it.size > l.size && it.containsAll(l) } }
    }

    private fun symbol(world: Int) = if (world == 0 && rng.nextInt(16) == 0) WILD else rng.nextInt(8)
    fun newRun(world: Int): Run {
        var board: List<Int>
        do { board = List(15) { symbol(world) } } while (matches(board).isNotEmpty())
        return Run(board)
    }

    private fun expand(board: MutableList<Int>, held: Int): Int {
        val options = mutableListOf<Pair<Int,Int>>()
        for (i in 0..13) if (i%5 < 4 && board[i] == board[i+1]) {
            if (i%5 > 0 && board[i-1] != board[i]) options.add((i-1) to board[i])
            if (i%5 < 3 && board[i+2] != board[i]) options.add((i+2) to board[i])
        }
        val (cell, value) = options.filter { it.first%5 != held }.randomOrNull(rng) ?: return -1
        board[cell] = value
        return cell
    }

    private fun cascade(wave: Wave): MutableList<Int> {
        val result = wave.board.toMutableList()
        repeat(5) { col ->
            var row = 2
            for (r in 2 downTo 0) {
                val index = r*5+col
                if (index !in wave.hits) result[5*row--+col] = wave.board[index]
            }
            while (row >= 0) result[5*row--+col] = symbol(3)
        }
        return result
    }

    fun roll(world: Int, old: Run, held: Int = -1): Result {
        val realm = realms[world]
        var board = MutableList(15) { if (it%5 == held) old.board[it] else symbol(world) }
        // A weighted draw occasionally places a run along one of the legal paths.
        val chance = if (old.bonus > 0) 85 else 40
        if (rng.nextInt(100) < chance) {
            val path = paths.random(rng)
            val length = (3 + rng.nextInt(3)).coerceAtMost(path.size)
            val start = rng.nextInt(path.size-length+1)
            val group = path.subList(start,start+length)
            val value = group.firstOrNull { it%5 == held }?.let { board[it] } ?: rng.nextInt(8)
            group.forEach { if (it%5 != held) board[it] = value }
        }
        val grown = if (world == 1) expand(board,held) else -1
        val waves = mutableListOf<Wave>()
        val power = when {
            world == 2 && 0 in board -> 2
            world == 4 -> (old.streak+1).coerceAtMost(5)
            else -> 1
        } * if (old.bonus > 0) 2 else 1
        while (true) {
            val lines = matches(board)
            val points = lines.sumOf { (it.size-2)*(it.size-2)*100 } * power
            val wave = Wave(board, lines, points, power, grown)
            waves.add(wave)
            if (world != 3 || lines.isEmpty() || waves.size == 5) break
            board = cascade(wave)
        }
        val earned = waves.sumOf { it.points }
        val streak = if (earned > 0) old.streak+1 else 0
        val amount = when (world) {
            0 -> board.count { it == WILD }
            1 -> if (grown >= 0) 1 else 0
            2 -> board.count { it == 0 }
            3 -> waves.sumOf { it.hits.size }
            else -> if (streak >= 2) 1 else 0
        }
        val collected = (old.collected+amount).coerceAtMost(realm.count)
        val score = old.score + earned
        val turns = old.turns+1
        val bonus = when {
            old.bonus > 0 -> old.bonus-1
            score >= realm.target && collected == realm.count -> 3
            else -> 0
        }
        val stars = if (old.bonus == 1) when {
            turns-3 <= realm.par -> 3
            turns-3 <= realm.par+6 -> 2
            else -> 1
        } else 0
        val xp = earned/50 + (collected-old.collected)*2 + stars*50
        return Result(Run(board,score,collected,turns,streak,bonus), waves, stars, xp, earned)
    }
}
