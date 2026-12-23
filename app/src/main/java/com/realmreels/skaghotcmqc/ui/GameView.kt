package com.realmreels.skaghotcmqc.ui

import android.graphics.*
import android.os.SystemClock
import com.realmreels.skaghotcmqc.*
import com.realmreels.skaghotcmqc.audio.Sound
import com.realmreels.skaghotcmqc.game.*
import com.realmreels.skaghotcmqc.storage.Journal
import com.realmreels.skaghotcmqc.storage.Badge
import kotlin.math.*

enum class Page { INTRO, HOME, MAP, PLAY, PAUSED, VICTORY, PROFILE, BADGES, GUIDE, SETTINGS, RESET, DAILY }

class GameView(context: android.content.Context): Stage(context) {
    val host = context as MainActivity
    private val screen=RectF()
    private val worldFocus=floatArrayOf(.18f,.23f,.32f,.45f,.52f)
    val log = Journal(host)
    val sound = Sound(host,log)
    val engine = Engine()
    var page = Page.INTRO
    var source = Page.HOME
    var subpage = 0
    var photo: Sprite? = null
    var world = 0
    var run = engine.newRun(0)
    var outcome: Result? = null
    var elapsed = 0f
    var held = -1
    var waveIndex = 0
    var winStars = 0
    private var rewards = emptyList<Badge>()
    var age = 0f
    var busy = false
    var landed = 0
    private var loaded = false
    private var active = false
    private var last = 0L
    private var message = ""
    private var until = 0f
    private var alertIcon = -1
    var dailyReady = log.dailyAvailable()
    private var nextDailyCheck = 0L
    var justClaimed = false
    var stopTime = 1.36f
    val current get() = realms[world]
    val wave get() = outcome?.waves?.get(waveIndex)
    val selected get() = log.number("current").coerceIn(realms.indices)

    fun ready(images: Artwork, portrait: Bitmap?) {
        art = images
        photo = portrait?.let { Sprite(it) }
        loaded = true
        last = 0
        invalidate()
    }
    fun wake() { nextDailyCheck=0L; active=true; last=0; sound.resume(); invalidate() }
    fun suspendGame() {
        active=false
        if (page == Page.PLAY) go(Page.PAUSED)
        sound.pause()
    }
    override fun tap() { sound.play(R.raw.tap) }
    fun notifyPlayer(text: String, badge: Int = -1) {
        message = text
        until = time+2.1f
        alertIcon=badge
        invalidate()
    }
    fun go(dest: Page) {
        if (dest == Page.HOME) {
            if (page == Page.HOME) return
            // The result and coin debit are already stored when the turn starts.
            busy = false
            outcome = null
            rewards = emptyList()
            held = -1
            source = Page.HOME
            subpage = 0
        }
        if (dest==Page.DAILY) { justClaimed=false; nextDailyCheck=0L }
        if (dest==Page.DAILY || dest==Page.GUIDE || dest==Page.BADGES || (dest==Page.SETTINGS && page!=Page.RESET)) {
            source = page
            subpage=0
        }
        page=dest
        age=0f
        until=0f
        invalidate()
    }
    override fun back() = go(Page.HOME)
    fun start(id: Int) {
        require(id in realms.indices)
        world=id
        log.set("current",id)
        run=log.read(id) ?: engine.newRun(id)
        outcome=null
        held=-1
        busy=false
        winStars=0
        elapsed=0f
        go(Page.PLAY)
    }
    fun roll() {
        if (busy || page != Page.PLAY) return
        val receipt = log.playTurn(world,run,held,engine)
        if (receipt == null) {
            go(Page.DAILY)
            return
        }
        rewards = receipt.badges
        outcome = receipt.result
        busy=true
        elapsed=0f
        landed=0
        waveIndex=0
        stopTime=if(intensity<1f) .78f else 1.36f
        sound.play(R.raw.start)
    }
    private fun finishPending() {
        val res = outcome ?: return
        if (!busy) return
        val badges=rewards
        rewards=emptyList()
        run=res.run
        held=-1
        busy=false
        if (res.stars>0) {
            winStars=res.stars
            go(Page.VICTORY)
            sound.play(R.raw.win)
            sound.buzz(80)
        } else if (run.bonus==3) {
            sound.play(R.raw.unlock)
            notifyPlayer("Goals complete!  3 free turns at ×2")
        }
        if (badges.isNotEmpty() && run.bonus!=3) {
            val badge=badges.first()
            notifyPlayer(badge.name + if (badges.size>1) "   +${badges.size-1} more" else "",
                log.badges().indexOfFirst { it.name==badge.name })
            sound.play(R.raw.badge)
        }
    }
    private fun advance(dt: Float) {
        if (page!=Page.PLAY) return
        elapsed+=dt
        val res=outcome ?: return
        if (!busy) return
        while (landed<5 && elapsed>=stopTime*(.48f+landed*.13f)) {
            if (held!=landed) sound.play(R.raw.stop,.88f+landed*.07f)
            landed++
            if (landed==5 && res.gained>0) {
                sound.play(R.raw.match)
                sound.buzz(35)
            }
        }
        val index = ((elapsed-stopTime)/.72f).toInt().coerceIn(0,res.waves.lastIndex)
        if (waveIndex!=index) {
            waveIndex=index
            if (res.waves[index].points>0) sound.play(R.raw.match,1f+index*.1f)
        }
        val lastHold=if (res.stars>0) .85f else .12f
        if (elapsed>=stopTime+.72f*res.waves.lastIndex+lastHold) finishPending()
    }
    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(ink)
        if (!loaded || width==0 || height==0) return
        val now=SystemClock.uptimeMillis()
        val dt=if (last==0L || !active) 0f else ((now-last)/1000f).coerceAtMost(.08f)
        last=now
        time+=dt
        age+=dt
        intensity=when(log.number("Motion")) { 1 -> .4f; 2 -> 0f; else -> 1f }
        if (page==Page.INTRO && age>1.75f) go(Page.HOME)
        advance(dt)
        val showDaily = page==Page.HOME || page==Page.DAILY || page==Page.PLAY
        if (showDaily && now>=nextDailyCheck) {
            val available=log.dailyAvailable()
            if (available) justClaimed=false
            dailyReady=available
            nextDailyCheck=now+1000L
        }
        canvas.save()
        setup(canvas)
        val theme=when(page) {
            Page.PLAY,Page.PAUSED,Page.VICTORY -> world
            Page.HOME,Page.INTRO -> -1
            else -> 0
        }
        fullScreen(screen)
        if (theme==-1) portal(screen) else {
            cover(art.worlds[theme],screen,worldFocus[theme])
            c.drawColor(if (page==Page.PLAY) 0x19060019 else 0x94080122.toInt())
        }
        particles(theme)
        when(page) {
            Page.HOME,Page.INTRO -> home()
            Page.MAP -> map()
            Page.PLAY -> play()
            Page.PAUSED -> paused()
            Page.VICTORY -> victory()
            Page.BADGES -> achievements()
            Page.SETTINGS,Page.RESET -> settings()
            Page.PROFILE -> profile()
            Page.GUIDE -> guide()
            Page.DAILY -> daily()
        }
        if (time<until) {
            val edge = min(time+2.1f-until,until-time)
            val slide = (1-edge/.24f).coerceIn(0f,1f).pow(2)*112*intensity
            val y=if (page==Page.PLAY || page==Page.VICTORY) 84f-high*.68f-slide else 1190f+high*.68f+slide
            panel(box(360f,y,606f,84f))
            if (alertIcon>=0) {
                val pulse = max(0f,until-time-1.6f)*intensity
                glow(100f,y,60f+40*pulse,0x88ffb635.toInt())
                draw(art.medals[alertIcon],100f,y,62f+pulse*36)
            }
            label(message,if (alertIcon>=0) 395f else 360f,y,27f,gold,470f)
        }
        if (age<.2f) c.drawColor(argb(ink,((.2f-age)*680*intensity).toInt()))
        canvas.restore()
        if (active && (intensity>0f || busy || age<2.3f || time<until || page==Page.PROFILE))
            postInvalidateOnAnimation()
        else if (active && showDaily) postInvalidateDelayed(1000L)
    }
}
