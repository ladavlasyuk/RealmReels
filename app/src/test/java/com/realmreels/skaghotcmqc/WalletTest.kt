package com.realmreels.skaghotcmqc

import com.realmreels.skaghotcmqc.game.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class WalletTest {
    private val regular = Run(List(15) { it%8 })
    private val today = LocalDate.of(2026,12,31).toEpochDay()

    @Test fun startWithOneHundredPaidTurns() {
        var wallet = Wallet()
        assertEquals(1000,wallet.coins)
        repeat(100) {
            wallet = requireNotNull(wallet.pay(regular))
            assertEquals(1000-(it+1)*10,wallet.coins)
        }
        assertNull(wallet.pay(regular))
        assertNull(Wallet(9).pay(regular))
        assertEquals(0,wallet.coins)
    }

    @Test fun oneGrantPerLocalDateEvenAfterRestartOrClockRollback() {
        val first = requireNotNull(Wallet().claim(today))
        assertEquals(1300,first.coins)
        val restored = Wallet(first.coins,first.lastClaim)
        assertNull(restored.claim(today))
        assertNull(restored.claim(today-1))
        val next = requireNotNull(restored.claim(today+1))
        assertEquals(1600,next.coins)
        assertNull(next.claim(today+1))
        assertEquals(1900,next.claim(today+7)?.coins)
    }

    @Test fun noChargeForAwardedTurnsAtZeroBalance() {
        val empty = Wallet(0)
        for (remaining in 3 downTo 1)
            assertEquals(empty,empty.pay(regular.copy(bonus=remaining)))
        val replenished = requireNotNull(empty.claim(today))
        assertEquals(290,replenished.pay(regular)?.coins)
    }

    @Test fun anyRealmCanBePlayedFirstAtTheSamePrice() {
        for (id in realms.indices) {
            val engine = Engine(Random(id))
            val start = engine.newRun(id)
            val balance = Wallet().pay(start)
            assertEquals(990,balance?.coins)
            assertEquals(1,engine.roll(id,start).run.turns)
        }
    }
}
