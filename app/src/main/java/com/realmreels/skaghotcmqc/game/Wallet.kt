package com.realmreels.skaghotcmqc.game

/** Calendar days are counted in the device's local time zone. */
data class Wallet(val coins: Int = START, val lastClaim: Long = Long.MIN_VALUE) {
    companion object {
        const val START = 1000
        const val DAILY = 300
        const val COST = 10
    }

    fun available(day: Long) = day > lastClaim

    fun claim(day: Long): Wallet? {
        if (!available(day)) return null
        return Wallet(coins + DAILY, day)
    }

    fun pay(run: Run): Wallet? = when {
        run.bonus > 0 -> this
        coins < COST -> null
        else -> copy(coins = coins - COST)
    }
}
