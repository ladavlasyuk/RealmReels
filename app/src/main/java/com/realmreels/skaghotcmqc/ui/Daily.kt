package com.realmreels.skaghotcmqc.ui

import android.graphics.Color
import com.realmreels.skaghotcmqc.R
import com.realmreels.skaghotcmqc.game.Wallet
import kotlin.math.sin

fun Stage.coin(x: Float, y: Float, d: Float) {
    val r = box(x,y,d,d)
    rect(box(x,y+2,d,d),0xff7c3509.toInt(),d)
    gradient(r,d,0xfffff995.toInt(),0xffffaf13.toInt(),0xffe57a09.toInt(),gold)
    rect(r,cream,d,d*.04f)
    val seal = box(x,y,d*.77f,d*.77f)
    gradient(seal,d,0xffa75305.toInt(),0xffee9511.toInt(),0xffffce4c.toInt())
    rect(seal,0xffae590b.toInt(),d,d*.04f)
    icon(4,x,y,d*.68f)
    c.drawCircle(x-d*.29f,y-d*.29f,d*.045f,paint(Color.WHITE))
}

fun GameView.daily() {
    header("Daily Bonus")
    val low = log.coins < Wallet.COST
    val center = 624f
    panel(box(360f,center,618f,812f),0xf0140b32.toInt(),38f,4f)
    label("COIN BALANCE",360f,290f,25f,gold)
    coin(275f,357f,56f)
    title(log.coins.pretty(),407f,354f,49f,183f)
    line(150f,414f,570f,414f,edge,2f)
    jewel(360f,414f,15f,gold)
    glow(360f,585f,255f,if (dailyReady) 0x99ffac32.toInt() else 0x776b37ed)
    icon(15,360f,570f+sin(time*2)*6*intensity,264f)
    val reward = when {
        dailyReady -> "+${Wallet.DAILY} coins"
        justClaimed -> "+${Wallet.DAILY} coins collected!"
        else -> "Collected today"
    }
    title(reward,360f,770f,49f,553f)
    val info = when {
        low -> "You need ${Wallet.COST} coins for a regular turn."
        dailyReady -> "Open the chest once each day."
        else -> "Your next chest opens at midnight."
    }
    label(info,360f,854f,29f,cream,550f)
    val detail = when {
        low && dailyReady -> "Open the chest to keep playing."
        low -> "Return at midnight for more coins."
        dailyReady -> "Each regular turn costs ${Wallet.COST} coins."
        else -> "Bonus turns are always free."
    }
    label(detail,360f,914f,26f,pale,555f)
    if (dailyReady) {
        button("Collect ${Wallet.DAILY} coins",360f,1040f,504f,106f,true,38f) {
            if (log.claimDaily()) {
                justClaimed=true
                sound.play(R.raw.unlock)
                sound.buzz(40)
            }
            dailyReady=log.dailyAvailable()
        }
    } else {
        button(if(source==Page.PLAY) "Back to Game" else "Main Menu",360f,1040f,467f,102f,true,36f){ go(source) }
    }
}
