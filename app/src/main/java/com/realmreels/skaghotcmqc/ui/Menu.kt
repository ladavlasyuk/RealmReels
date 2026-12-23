package com.realmreels.skaghotcmqc.ui

import android.graphics.*
import com.realmreels.skaghotcmqc.game.*
import kotlin.math.*

private val GameView.gateY get() = if (page == Page.INTRO) 605f else 494f-high*.28f

fun GameView.portal(screen: RectF) {
    cover(art.worlds[0],screen,.66f)
    c.drawColor(0x9a09021c.toInt())
    val size = min(900f,screen.width()+high*.3f)
    val scene = box(360f,gateY,size,size)
    c.save()
    c.clipRect(scene)
    cover(art.gateway,scene)
    val cy = gateY-size*.026f
    val radius = size*.258f
    c.save()
    c.clipPath(Path().apply { addCircle(360f,cy,radius,Path.Direction.CW) })
    c.rotate(time*13*intensity,360f,cy)
    cover(art.gateway,scene)
    c.restore()
    glow(360f,cy,radius*1.25f,argb(0xffbb60ff.toInt(),(72+sin(time*2)*42*intensity).toInt()))
    if (scene.width()<screen.width()) {
        p.shader=LinearGradient(scene.left,0f,scene.right,0f,
            intArrayOf(ink,0x00000000,0x00000000,ink),floatArrayOf(0f,.105f,.895f,1f),Shader.TileMode.CLAMP)
        c.drawRect(scene,p)
        p.shader=null
    }
    c.restore()
    gradient(RectF(screen.left,scene.top-68,screen.right,scene.top+68),0f,0x00000000,ink,0x00110d28)
    gradient(RectF(screen.left,scene.bottom-110,screen.right,scene.bottom+110),0f,0x00110d28,ink,0x00000000)
}

fun GameView.avatar(id: Int,x: Float,y: Float,d: Float,chosen: Boolean=false) {
    val r=box(x,y,d,d)
    panel(r,0xff29164d.toInt(),d,if(chosen) 6f else 2f)
    c.save()
    clip(r,d)
    val s=if (id==8) photo else art.symbols[40+id]
    if (s!=null) draw(s,x,y,d,d)
    c.restore()
    if (chosen) rect(r,mint,d,4f)
}

fun GameView.home() {
    val intro=page==Page.INTRO
    val z=if(intro) min(1f,age*1.7f) else 1f
    draw(art.logo,360f,gateY-35+sin(time*1.7f)*3*intensity,530*z,353*z)
    if (intro) {
        bar(360f,960f,365f,age/1.65f,gold,20f)
        hit(box(360f,640f,720f,1280f)){ go(Page.HOME) }
        return
    }
    val top=85f-high*.62f
    panel(box(146f,top,232f,83f),rad=41f)
    avatar(log.number("avatar"),71f,top,92f)
    label(log.name,184f,top-16,26f,cream,133f)
    label("${log.number("xp").pretty()} XP",184f,top+19,22f,gold,134f)
    hit(box(142f,top,250f,110f)){ go(Page.PROFILE) }
    panel(box(382f,top,186f,75f),rad=39f)
    coin(319f,top,55f)
    label(log.coins.pretty(),407f,top,30f,gold,108f)
    hit(box(382f,top,193f,97f)){ go(Page.DAILY) }
    panel(box(594f,top,177f,75f),rad=39f)
    icon(4,527f,top-2,72f)
    label("${log.totalStars} / 15",613f,top,27f)
    hit(box(590f,top,196f,97f)){ go(Page.MAP) }

    val playY=745f+high*.12f
    glow(360f,playY,236f,0x551fffc9)
    button("PLAY",360f,playY,388f,116f,true,57f){ start(selected) }
    val giftY=876f+high*.27f
    val chest=box(360f,giftY,498f,82f)
    panel(chest,0xf1261048.toInt(),41f,3f)
    if (dailyReady) glow(162f,giftY,94f,0x89ffb833.toInt())
    icon(15,162f,giftY-6,106f)
    label("Daily Bonus",337f,giftY,33f,cream,221f,serif)
    if (dailyReady) {
        coin(488f,giftY,41f)
        label("+${Wallet.DAILY}",554f,giftY,29f,gold,85f)
    } else label("Claimed",523f,giftY,25f,mint)
    hit(chest){ go(Page.DAILY) }
    val nav=listOf("Worlds" to Page.MAP,"Achievements" to Page.BADGES,"How to Play" to Page.GUIDE,"Settings" to Page.SETTINGS)
    nav.forEachIndexed { i,(name,dest) ->
        val x=196f+i%2*328
        val y=1009f+high*.43f+i/2*(158+high*.20f)
        val r=box(x,y,298f,138f)
        panel(r,0xd7160c35.toInt(),28f,2.4f)
        icon(i,x,y-34,96f)
        label(name,x,y+34,30f,cream,278f,serif,outline=3f)
        hit(r){ go(dest) }
    }
}

fun GameView.header(text: String) {
    val y=88f-high*.68f
    roundButton(75f,y,"back"){ back() }
    title(text,370f,y,49f,470f)
    jewel(650f,y,19f,gold)
    line(192f,y+51,528f,y+51,edge,2f)
    jewel(360f,y+51,13f,gold)
}

fun GameView.map() {
    header("World Selection")
    val step=205f+high*.28f
    realms.forEachIndexed { i,realm ->
        val y=264f-high*.56f+i*step
        val earned=log.stars(i)
        val r=box(360f,y,637f,step-23f)
        val saved=log.read(i)
        val ratio=when {
            saved==null -> 0f
            else -> (min(1f,saved.score.toFloat()/realm.target)+saved.collected.toFloat()/realm.count)*.5f
        }
        c.save()
        clip(r,26f)
        cover(art.worlds[i],r)
        paint(Color.WHITE)
        p.shader=LinearGradient(r.left,0f,r.right,0f,
            intArrayOf(0x00000000,0x0605081d,0xc509071e.toInt(),0xf309071e.toInt()),
            floatArrayOf(0f,.28f,.51f,1f),Shader.TileMode.CLAMP)
        c.drawRect(r,p)
        p.shader=null
        c.restore()
        metal(r,26f,4f)
        panel(box(66f,y,60f,60f),depths[i],32f,3f)
        label("${i+1}",66f,y,30f,gold,font=serif)
        title(realm.title,486f,y-51,34f,348f)
        stars(earned,486f,y-4,47f)
        when {
            saved!=null -> {
                bar(486f,y+34,245f,ratio,hues[i])
                label("${(ratio*100).toInt()}% complete",486f,y+62,22f,mint)
            }
            earned>0 -> label("Best  ${log.number("high$i").pretty()}",486f,y+52,26f,mint)
            else -> label("Ready to play",486f,y+52,25f,mint)
        }
        hit(r){ start(i) }
    }
    label("Choose a world to enter",360f,1220f+high*.72f,27f,pale)
}

fun GameView.profile() {
    header("Player Profile")
    val offset=-high*.43f
    panel(box(360f,395f+offset*.5f,626f,472f-offset))
    avatar(log.number("avatar"),156f,270f+offset,154f)
    title(log.name,449f,229f+offset,39f,360f)
    button("Edit name",449f,313f+offset,274f,74f,size=28f){ host.editName() }
    repeat(8) { i ->
        val x=144f+(i%4)*144
        val y=416f+offset*.5f+(i/4)*(112-offset*.26f)
        avatar(i,x,y,93f,log.number("avatar")==i)
        hit(box(x,y,114f,111f)){ log.set("avatar",i) }
    }
    button("Choose photo",360f,632f,345f,77f,size=29f){ host.pickPhoto() }
    val stats=listOf("Total score" to log.number("score").pretty(),"Experience" to "${log.number("xp").pretty()} XP",
        "Worlds completed" to "${log.completed} / 5","Stars earned" to "${log.totalStars} / 15",
        "Turns played" to log.number("turns").pretty(),"Combinations" to log.number("matches").pretty(),
        "Best streak" to log.number("streak").pretty(),"Top round" to log.number("best").pretty())
    val dy=51f+high*.04f
    panel(box(360f,916f+high*.35f,626f,8*dy+26))
    stats.forEachIndexed { i,(name,value) ->
        val y=916f+high*.35f+(i-3.5f)*dy
        label(name,90f,y,28f,pale,336f,regular,Paint.Align.LEFT)
        label(value,630f,y,28f,gold,198f,bold,Paint.Align.RIGHT)
        if(i<7) line(90f,y+dy/2,630f,y+dy/2,0x3affffff,1f)
    }
    button("Achievements   ${log.badges().count { it.unlocked }} / 20",360f,1196f+high*.68f,526f,84f,true,29f){ go(Page.BADGES) }
}

fun GameView.pageNav(pages: Int,done: Boolean=false) {
    val y=1187f+high*.68f
    if (subpage>0) button("Previous",139f,y,200f,83f,size=28f){ subpage-- }
    for (i in 0 until pages) jewel(360+(i-(pages-1)*.5f)*25,y,if(i==subpage) 14f else 9f,if(i==subpage) mint else edge)
    if (subpage<pages-1) button("Next",581f,y,200f,83f,true,28f){ subpage++ }
    else if (done) button("Done",581f,y,200f,83f,true,28f){ go(source) }
}

fun GameView.achievements() {
    header("Achievements")
    val badges=log.badges()
    label("${badges.count { it.unlocked }} of ${badges.size} unlocked",360f,184f-high*.57f,27f,gold)
    val step=178f+high*.24f
    badges.drop(subpage*5).take(5).forEachIndexed { i,b ->
        val y=664f+(i-2)*step
        panel(box(360f,y,638f,step-20),if (b.unlocked) 0xf1221745.toInt() else 0xf0100b27.toInt())
        draw(art.medals[subpage*5+i],134f,y,124f,opacity=if(b.unlocked) 255 else 146)
        label(b.name,223f,y-40,33f,gold,423f,serif,Paint.Align.LEFT)
        label(b.description,223f,y+1,26f,cream,423f,regular,Paint.Align.LEFT)
        bar(374f,y+45,302f,b.value.toFloat()/b.goal)
        label(if(b.unlocked) "Done" else "${b.value} / ${b.goal}",594f,y+44,24f,if(b.unlocked) mint else pale)
    }
    pageNav(4)
}
