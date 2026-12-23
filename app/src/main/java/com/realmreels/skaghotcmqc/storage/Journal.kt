package com.realmreels.skaghotcmqc.storage

import android.content.Context
import java.time.LocalDate
import com.realmreels.skaghotcmqc.game.*

data class Badge(val name: String, val description: String, val value: Int, val goal: Int = 1) {
    val unlocked get() = value >= goal
}

class Journal(context: Context) {
    private val data = context.getSharedPreferences("adventure", Context.MODE_PRIVATE)
    init {
        // Migrate the original round counter once and grant the starting balance on upgrade.
        if (!data.contains("coins")) {
            val edit = data.edit().putInt("coins", Wallet.START)
            val oldKey = data.all.keys.singleOrNull { it.startsWith("sp") && it.endsWith("ins") }
            if (oldKey != null) edit.putInt("turns", number(oldKey)).remove(oldKey)
            edit.apply()
        }
    }

    val coins get() = data.getInt("coins", Wallet.START)
    private val wallet get() = Wallet(coins, data.getLong("claimDay", Long.MIN_VALUE))
    fun dailyAvailable() = wallet.available(LocalDate.now().toEpochDay())

    @Synchronized
    fun claimDaily(): Boolean {
        val updated = wallet.claim(LocalDate.now().toEpochDay()) ?: return false
        data.edit().putInt("coins",updated.coins).putLong("claimDay",updated.lastClaim).apply()
        return true
    }

    fun number(key: String) = data.getInt(key, 0)
    fun set(key: String, value: Int) = data.edit().putInt(key,value).apply()
    fun enabled(key: String) = data.getBoolean(key,true)
    fun toggle(key: String) = data.edit().putBoolean(key,!enabled(key)).apply()
    var name: String
        get() = data.getString("name","Traveler") ?: "Traveler"
        set(value) = data.edit().putString("name", value.trim().ifBlank { "Traveler" }).apply()
    val completed get() = realms.indices.count { stars(it)>0 }
    val totalStars get() = realms.indices.sumOf { stars(it) }
    fun stars(world: Int) = number("stars$world")
    fun read(world: Int) = data.getString("run$world",null)?.let { Run.decode(it) }
    fun reset() {
        val edit = data.edit()
        for (key in data.all.keys) if (key !in listOf("coins","claimDay","name","avatar","Music","Sound effects","Vibration","Motion"))
            edit.remove(key)
        edit.apply()
    }

    data class Receipt(val result: Result, val badges: List<Badge>)

    // Persist the debit and the result together so an interrupted animation cannot lose a turn.
    @Synchronized
    fun playTurn(world: Int, before: Run, held: Int, engine: Engine): Receipt? {
        val paid = wallet.pay(before) ?: return null
        val result = engine.roll(world,before,held)
        val previous = badges()
        val r = result.run
        val edit = data.edit().putInt("coins", paid.coins)
        fun add(key: String, amount: Int) = edit.putInt(key,number(key)+amount)
        fun best(key: String, value: Int) = edit.putInt(key,maxOf(number(key),value))
        add("xp",result.xp)
        add("score",result.gained)
        add("turns",1)
        add("matches",result.waves.sumOf { it.matches.size })
        add("quest$world",r.collected-before.collected)
        best("streak",r.streak)
        best("best",result.gained)
        if (result.waves.any { w -> w.matches.any { it.size == 5 } }) add("five",1)
        if (before.bonus>0) add("bonus",1)
        if (result.stars>0) {
            edit.remove("run$world")
            best("stars$world",result.stars)
            best("high$world",r.score)
            edit.putInt("current", (world+1).coerceAtMost(realms.lastIndex))
        } else edit.putString("run$world",r.encode())
        edit.apply()
        return Receipt(result, badges().filterIndexed { i,b -> b.unlocked && !previous[i].unlocked })
    }

    fun badges() = listOf(
        Badge("First Portal","Roll the reels once",number("turns")),
        Badge("Cosmic Explorer","Finish Cosmic Frontier",stars(0)),
        Badge("Jungle Master","Finish Jungle Secrets",stars(1)),
        Badge("Pharaoh’s Treasure","Finish Pharaoh’s Legacy",stars(2)),
        Badge("Ocean Guardian","Finish Ocean Abyss",stars(3)),
        Badge("Inferno Conqueror","Finish Inferno Island",stars(4)),
        Badge("Perfect Combination","Match five symbols",number("five")),
        Badge("Charged Up","Score on 4 turns in a row",number("streak"),4),
        Badge("Blaze of Glory","Earn 1,000 points in one turn",number("best"),1000),
        Badge("Stargazer","Collect 3 cosmic wilds",number("quest0"),3),
        Badge("Green Thumb","Expand 4 jungle pairs",number("quest1"),4),
        Badge("Relic Hunter","Find 10 ankhs",number("quest2"),10),
        Badge("High Tide","Clear 24 ocean symbols",number("quest3"),24),
        Badge("Flame Keeper","Collect 4 fires",number("quest4"),4),
        Badge("Pathfinder","Take 50 turns",number("turns"),50),
        Badge("Star Collector","Earn 10 stars",totalStars,10),
        Badge("Realm Master","Complete all five worlds",completed,5),
        Badge("Spellbinder","Make 40 combinations",number("matches"),40),
        Badge("Vault of Wonders","Play 9 bonus rounds",number("bonus"),9),
        Badge("Beyond the Veil","Earn all 15 stars",totalStars,15)
    )
}
