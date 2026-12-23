package com.realmreels.skaghotcmqc.ui

import android.graphics.*
import com.realmreels.skaghotcmqc.game.*

fun GameView.settings() {
    if (page==Page.RESET) {
        panel(box(360f,640f,627f,520f))
        title("Reset progress?",360f,464f,50f,561f)
        label("All scores, stars and achievements",360f,562f,30f)
        label("will be lost.",360f,607f,30f)
        label("Your coins, profile and settings will stay.",360f,682f,27f,pale)
        button("Cancel",219f,802f,236f,88f,true){ go(Page.SETTINGS) }
        button("Reset",501f,802f,236f,88f){
            log.reset()
            outcome=null
            busy=false
            go(Page.HOME)
            notifyPlayer("Progress reset")
        }
        return
    }
    header("Settings")
    panel(box(360f,562f,636f,706f))
    listOf("Music","Sound effects","Vibration","Animation intensity").forEachIndexed { i,name ->
        val y=304f+i*171
        icon(8+i,119f,y,87f)
        label(name,180f,y,31f,cream,288f,serif,Paint.Align.LEFT)
        if (i<3) {
            val on=log.enabled(name)
            val color=if (on) mint else pale
            val track=box(559f,y,152f,71f)
            rect(track,if(on) 0xff116450.toInt() else 0xff3d3450.toInt(),36f)
            rect(track,color,36f,2.5f)
            c.drawCircle(if(on) 598f else 520f,y,25f,paint(color))
            label(if(on) "On" else "Off",if(on) 533f else 585f,y,27f,color)
            line(79f,y+85,641f,y+85,0x33fff0bb,2f)
        } else {
            val current=listOf("Full","Low","Off")[log.number("Motion")]
            button(current,559f,y,152f,75f,size=27f){ log.set("Motion",(log.number("Motion")+1)%3) }
        }
        hit(box(360f,y,622f,146f)){
            when(i) {
                3 -> log.set("Motion",(log.number("Motion")+1)%3)
                else -> {
                    log.toggle(name)
                    if(i==0) sound.resume()
                    if(i==2) sound.buzz(40)
                }
            }
        }
    }
    button("Reset progress",360f,1063f+high*.38f,408f,94f,size=33f){ go(Page.RESET) }
}

fun GameView.guide() {
    header("How to Play")
    panel(box(360f,632f,644f,902f+high*.72f))
    val number = subpage-3
    val currentWorld = if (number<0) 0 else number
    val head = when(subpage) {
        0 -> "Roll & Hold"
        1 -> "Winning Paths"
        2 -> "Goals & Stars"
        else -> realms[number].power
    }
    val lines = when(subpage) {
        0 -> listOf("Tap Roll to play for ${Wallet.COST} coins.",
            "Tap a reel to hold it for one turn.","Tap it again to release it.","",
            "You start with ${Wallet.START.pretty()} coins. Collect",
            "${Wallet.DAILY} more each day from Daily Bonus.")
        1 -> listOf("Match three or more adjacent symbols","on a row, diagonal or V in either direction.","A match can start on any reel.","","Three score 100 points, four score 400","and five score 900. Paths can overlap.")
        2 -> listOf("Choose any of the five worlds.",
            "Meet both goals for three free turns","that double your score for each match.","",
            "Meet par for 3 stars, or go up to 6 over","for 2. Free turns do not count toward par.")
        else -> {
            val realm=realms[number]
            val text=mutableListOf<String>()
            var currentLine=""
            realm.hint.split(" ").forEach {
                if (currentLine.length+it.length>35) { text.add(currentLine.trim()); currentLine="" }
                currentLine+="$it "
            }
            text.add(currentLine.trim())
            text+listOf("","Goal   ${realm.quest}  ×${realm.count}","Score   ${realm.target.pretty()}    •    Par   ${realm.par}")
        }
    }
    title(head,360f,675f,44f,540f)
    lines.forEachIndexed { i,line ->
        label(line,360f,760f+47*i,30f,if(line.contains("  ")) mint else cream,565f,regular)
    }
    if (subpage<2) {
        val path=if(subpage==0) listOf(6,7,8) else listOf(10,6,2,8,14)
        repeat(15) { i ->
            val x=142f+i%5*109
            val y=289f+i/5*109-high*.21f
            val selected=i in path
            val r=box(x,y,101f,101f)
            rect(r,if(selected) 0x77598fff else 0x27ffffff,10f)
            if (selected) rect(r,gold,10f,3f)
            draw(art.item(0,if(selected)0 else i%7+1),x,y,87f)
        }
        label(if(subpage==0) "3 in a row" else "5 on a V path",360f,601f-high*.14f,30f,gold)
    } else {
        val r=box(360f,420f-high*.14f,564f,392f+high*.34f)
        c.save()
        clip(r,20f)
        cover(if(subpage==2) art.portal else art.worlds[currentWorld],r)
        gradient(r,20f,0x00000000,0x1705011c,0xfa090420.toInt())
        c.restore()
        metal(r,20f,3f)
        if(subpage==2) stars(3,360f,531f,88f) else {
            val symbol=listOf(WILD,0,0,2,5)[currentWorld]
            glow(360f,388f,150f,0xec160a28.toInt())
            draw(art.item(currentWorld,symbol),360f,388f,177f)
            title(realms[currentWorld].title,360f,555f,37f,510f)
        }
    }
    pageNav(8,true)
}
