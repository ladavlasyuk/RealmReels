package com.realmreels.skaghotcmqc.ui

import android.graphics.*
import com.realmreels.skaghotcmqc.game.*
import kotlin.math.*

private val relics = intArrayOf(3,4,0,1,5)

fun GameView.play() {
    val accent=hues[world]
    val deep=depths[world]
    val head=91f-high*.66f
    gradient(RectF(-extra,head-160,720f+extra,head+112),0f,0xee050418.toInt(),0x00050418)
    roundButton(73f,head,"pause"){ go(Page.PAUSED) }
    roundButton(647f,head,"2"){ go(Page.GUIDE) }
    title(current.title,360f,head,48f,460f)
    val powerY=head+70
    line(143f,powerY,215f,powerY,gold,2f)
    line(505f,powerY,577f,powerY,gold,2f)
    jewel(143f,powerY,15f,accent)
    jewel(577f,powerY,15f,accent)
    label(current.power,360f,powerY,28f,cream,265f,serif,outline=5f)
    val wave=wave
    val settling=busy && landed==5
    val shown=if (settling) outcome!!.run else run
    val score=if (settling && world==3) {
        run.score + (0..waveIndex).sumOf { outcome!!.waves[it].points }
    } else shown.score
    val infoY=316f-high*.31f
    val info=box(360f,infoY,646f,183f)
    hit(info) { go(Page.GUIDE); subpage=3+world }
    panel(info,argb(deep,231),28f,3.5f)
    line(360f,infoY-66,360f,infoY+66,edge,2f)
    jewel(360f,infoY,13f,gold)
    label(if (run.bonus>0) "BONUS   ×2" else "SCORE",196f,infoY-58,25f,accent)
    title(score.pretty(),196f,infoY-14,48f,272f)
    bar(196f,infoY+29,257f,score.toFloat()/current.target,accent,16f)
    label("Target  ${current.target.pretty()}",196f,infoY+59,24f)
    val questIcon=if (world==0) WILD else relics[world]
    label(current.quest,522f,infoY-56,28f,gold,274f)
    draw(art.item(world,questIcon),451f,infoY+2,71f)
    label("${shown.collected} / ${current.count}",560f,infoY+2,37f,cream,146f)
    bar(522f,infoY+59,257f,shown.collected.toFloat()/current.count,mint,16f)

    val boardY=665f
    val colWidth=128f
    val rowHeight=142f+high*.075f
    val field=box(360f,boardY,5*colWidth,3*rowHeight)
    panel(box(360f,boardY,field.width()+22,field.height()+22),deep,26f,6f)
    gradient(field,17f,ink,deep,ink)
    rect(field,accent,16f,1.8f)
    for (i in 1..4) {
        val x=field.left+colWidth*i
        line(x,field.top,x,field.bottom,argb(gold,137),2.5f)
        jewel(x,field.top-6,11f,accent)
        jewel(x,field.bottom+6,11f,accent)
    }
    for (i in 1..2) {
        val y=field.top+i*rowHeight
        line(field.left,y,field.right,y,argb(accent,75),1.6f)
    }
    for(a in listOf(-1,1)) for(b in listOf(-1,1)) {
        val x=360+a*(field.width()/2+5)
        val y=boardY+b*(field.height()/2+5)
        jewel(x,y,36f,accent)
        draw(art.item(world,relics[world]),x,y,46f)
    }
    fun centerX(i: Int) = field.left+(.5f+i%5)*colWidth
    fun centerY(i: Int) = field.top+(.5f+i/5)*rowHeight
    c.save()
    c.clipRect(field)
    val hits=wave?.hits
    val highlight=wave!=null && (!busy || landed==5)
    val pulse=(sin(time*6)*.5f+.5f)*intensity
    val fall=if (world==3 && waveIndex>0 && busy)
        (1-(elapsed-stopTime-.72f*waveIndex)/.22f).coerceIn(0f,1f) else 0f
    val oldHits=if (fall>0) outcome!!.waves[waveIndex-1].hits else null
    for (col in 0..4) {
        val survivors = if (oldHits==null) emptyList() else (0..2).filter { col+5*it !in oldHits }
        val cx=centerX(col)
        val column=box(cx,boardY,colWidth-2,field.height())
        if (!busy) hit(column) { held=if (col==held) -1 else col; sound.buzz(12) }
        val moving=busy && col>=landed && held!=col
        if (held==col) {
            rect(column,0x4432ffb6)
            rect(column,mint,8f,4f)
        }
        if (moving) {
            val t=(elapsed/(stopTime*(.48f+col*.13f))).coerceIn(0f,1f)
            val steps=9+2*col
            val distance=(1-t)*(1-t)*(1+2*t)*steps
            val offset=distance.toInt()
            for (row in 0..3) {
                val idx=col+row*5
                val position=row+offset
                val item=when (position) {
                    in 0..2 -> wave!!.board[col+position*5]
                    in steps..steps+2 -> run.board[col+(position-steps)*5]
                    else -> (position*7+col*3)%8
                }
                val speed=t*(1-t)*4
                draw(art.item(world,item),cx,centerY(idx)-(distance-offset)*rowHeight,
                    106f,106f+22*speed,(255-49*speed).toInt())
            }
        } else for (row in 0..2) {
            val idx=col+row*5
            val v=wave?.board?.get(idx) ?: run.board[idx]
            val cy=centerY(idx)
            val won=highlight && hits!!.contains(idx)
            val grown=wave?.grown==idx
            if (won) {
                glow(cx,cy,106f,argb(accent,132+(pulse*70).toInt()))
                val cell=box(cx,cy,colWidth-6,rowHeight-7)
                rect(cell,0x44fff377,18f)
                rect(cell,gold,18f,4+pulse*2)
            }
            val d=if(won) 108+pulse*8 else 106f
            val drop = if (oldHits==null) 0 else {
                val empties=3-survivors.size
                if (row<empties) empties else row-survivors[row-empties]
            }
            draw(art.item(world,v),cx,cy-rowHeight*drop*fall,d,d)
            if(v==WILD || grown) label(if(grown) "GROW" else "WILD",cx,cy+47,22f,gold,font=serif,outline=5f)
        }
        if (held==col) {
            rect(box(cx,field.bottom-15,colWidth-4,30f),0xed02665b.toInt(),8f)
            label("HELD",cx,field.bottom-15,19f)
        }
    }
    if (highlight && wave!!.matches.isNotEmpty()) {
        for (match in wave.matches) for(i in 1 until match.size) {
            val a=match[i-1]
            val b=match[i]
            line(centerX(a),centerY(a),centerX(b),centerY(b),argb(gold,126),4f)
        }
    }
    c.restore()
    val msg=when {
        busy && landed<5 -> current.power
        settling && world==3 && wave!!.points>0 -> "Wave ${waveIndex+1}   •   +${wave.points.pretty()}"
        held>=0 && !busy -> "Reel ${held+1} held for the next turn"
        outcome==null -> "Tap a reel to hold it for one turn"
        outcome!!.gained>0 -> {
            val n=outcome!!.waves.sumOf { it.matches.size }
            "+${outcome!!.gained.pretty()}   •   $n ${if(n==1)"match" else "matches"}" +
                (if(wave!!.multiplier>1) "   •   ×${wave.multiplier}" else "")+"   •   +${outcome!!.xp} XP"
        }
        else -> "No match   •   Try again"
    }
    val feedbackY=963f+high*.29f
    panel(box(360f,feedbackY,606f,78f),0xe0080520.toInt(),39f)
    label(msg,360f,feedbackY,29f,if(outcome!=null && outcome!!.gained>0) gold else cream,560f)
    val rollY=1127f+high*.57f
    gradient(RectF(-extra,rollY-126,720+extra,rollY+332),0f,0x00050017,0xe9050017.toInt(),ink)
    val purse = box(105f,rollY,148f,115f)
    panel(purse,argb(deep,235),27f)
    coin(105f,rollY-27,49f)
    label(log.coins.pretty(),105f,rollY+25,31f,gold,120f)
    if (!busy) hit(purse) { go(Page.DAILY) }
    panel(box(615f,rollY,148f,115f),argb(deep,230),27f)
    label("STREAK",615f,rollY-22,23f,gold,116f)
    label(run.streak.pretty(),615f,rollY+21,36f,cream,110f)
    when {
        busy -> {
            panel(box(360f,rollY,306f,132f),deep,40f,4f)
            title(if(landed<5) "Rolling…" else if(world==3) "Wave ${waveIndex+1}" else "Scoring…",360f,rollY,36f)
        }
        run.bonus>0 -> button("BONUS",360f,rollY,306f,132f,true,44f,"Free  •  ${run.bonus} left"){ roll() }
        log.coins<Wallet.COST -> button("Daily Bonus",360f,rollY,306f,132f,true,35f,
            if (dailyReady) "Collect ${Wallet.DAILY} coins" else "Out of coins"){ go(Page.DAILY) }
        else -> button("ROLL",360f,rollY,306f,132f,true,50f,"${Wallet.COST} coins"){ roll() }
    }
    label("Turns   ${run.turns}",360f,rollY+100,24f,cream,240f,outline=3f)

}

fun GameView.paused() {
    panel(box(360f,640f,580f,770f))
    title("Paused",360f,359f,62f)
    label(current.title,360f,440f,34f)
    button("Resume",360f,561f,412f,100f,true,35f){ go(Page.PLAY) }
    button("How to Play",360f,694f,412f,92f,size=32f){ go(Page.GUIDE) }
    button("Settings",360f,812f,412f,92f,size=32f){ go(Page.SETTINGS) }
    button("Main Menu",360f,930f,412f,92f,size=32f){ go(Page.HOME) }
}

fun GameView.victory() {
    val offset=-high*.28f
    glow(360f,290f+offset,420f,argb(hues[world],122))
    panel(box(360f,550f+offset,632f,792f),argb(depths[world],228),36f,4f)
    draw(art.medals[world+1],360f,158f+offset,181f)
    title("World Complete",360f,315f+offset,57f,574f)
    title(current.title,360f,399f+offset,39f)
    if (intensity>0) for (i in 0..35) {
        val radius=(age*155+i*43)%250
        val a=i*2.39f
        val x=360f+cos(a)*radius*1.17f
        val y=534f+offset+sin(a)*radius*.67f
        val color=argb(gold,((250-radius)*intensity).toInt())
        line(x-3,y,x+3,y,color,2f)
        line(x,y-5,x,y+5,color,2f)
    }
    for (i in 0..2) {
        val phase=((age-.14f*i)*3).coerceIn(0f,1f)
        val d=if(i==1) 165f else 124f
        val x=360+(i-1)*164f
        val y=offset+if(i==1) 513f else 550f
        val size=d*(1+.18f*sin(phase*Math.PI).toFloat()*intensity)
        if(i<winStars) glow(x,y,115f,0x99ffac34.toInt())
        icon(4,x,y+(1-phase)*150*intensity,size,if(i<winStars) (255*phase).toInt() else 70)
    }
    title("Score   ${run.score.pretty()}",360f,677f+offset,50f,530f)
    label("Target ${current.target.pretty()} reached",360f,753f+offset,30f)
    label("${current.quest}  ${current.count} / ${current.count}",360f,801f+offset,30f)
    val text=if (log.completed==realms.size) "All five worlds complete!"
        else "${run.turns-3} turns   •   ${current.par} or fewer for three stars"
    label(text,360f,878f+offset,32f,mint,562f)
    button(if(world==4) "Worlds" else "Next World",360f,1035f+high*.15f,478f,103f,true,38f){
        if (world<4) start(world+1) else go(Page.MAP)
    }
    button("Main Menu",202f,1178f+high*.49f,278f,87f){ go(Page.HOME) }
    button("Replay",518f,1178f+high*.49f,278f,87f){ start(world) }
}
