package com.realmreels.skaghotcmqc.ui

import android.content.res.Resources
import android.graphics.*
import com.realmreels.skaghotcmqc.R

data class Sprite(val image: Bitmap, val source: Rect = Rect(0,0,image.width,image.height))

class Artwork(private val res: Resources) {
    private fun load(id: Int) = BitmapFactory.decodeResource(res,id).apply { prepareToDraw() }
    val portal = load(R.drawable.portal)
    val gateway = load(R.drawable.gateway)
    val logo = Sprite(load(R.drawable.logo))
    private fun slice(id: Int, cols: Int = 4): List<Sprite> {
        val b = load(id)
        val d = b.width/cols
        val h = b.height/4
        return List(cols*4) {
            val x = it%cols*d
            val y = it/cols*h
            val bounds = Rect(x+2,y+2,x+d-2,y+h-2)
            // Individual cuts at the nonuniform gutters of the painted atlases.
            if (id == R.drawable.forest_stars) when (it) {
                1 -> bounds.left += 2
                9 -> { bounds.top -= 2; bounds.bottom -= 6 }
                13 -> { bounds.top -= 6; bounds.right -= 3 }
                14,15 -> bounds.right -= 3
            }
            if (id == R.drawable.fire_heroes && it in listOf(8,11)) bounds.bottom -= 3
            Sprite(b,bounds)
        }
    }
    val icons = slice(R.drawable.icons)
    val medals = slice(R.drawable.medals,5)
    val symbols = slice(R.drawable.forest_stars) + slice(R.drawable.nile_sea) + slice(R.drawable.fire_heroes)
    val worlds = listOf(R.drawable.space,R.drawable.jungle,R.drawable.egypt,R.drawable.ocean,R.drawable.inferno).map(::load)
    fun item(world: Int, id: Int) = if (id == 8) icons[7] else symbols[world*8+id]
}
