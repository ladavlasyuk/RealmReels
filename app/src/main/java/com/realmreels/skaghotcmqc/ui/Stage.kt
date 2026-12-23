package com.realmreels.skaghotcmqc.ui

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

const val gold = 0xffffdc82.toInt()
const val cream = 0xfffff5dc.toInt()
const val pale = 0xffdbd7f0.toInt()
const val mint = 0xff78ffd7.toInt()
const val ink = 0xff110d28.toInt()
const val edge = 0xffbc8042.toInt()
val hues = intArrayOf(0xffc991ff.toInt(),0xff6dffa0.toInt(),0xffffc752.toInt(),0xff5feeff.toInt(),0xffff7950.toInt())
val depths = intArrayOf(0xff301058.toInt(),0xff073729.toInt(),0xff422212.toInt(),0xff052c4d.toInt(),0xff4a1014.toInt())
fun box(x: Float,y: Float,w: Float,h: Float) = RectF(x-w/2,y-h/2,x+w/2,y+h/2)
fun argb(c: Int,a: Int) = (c and 0xffffff) or (a.coerceIn(0,255) shl 24)
fun Int.pretty() = toString().reversed().chunked(3).joinToString(",").reversed()

abstract class Stage(context: Context): View(context) {
    lateinit var c: Canvas
    lateinit var art: Artwork
    val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val serif = Typeface.create("serif",Typeface.BOLD)
    val bold = Typeface.create("sans-serif-medium",Typeface.NORMAL)
    val regular = Typeface.create("sans-serif",Typeface.NORMAL)
    private var scale = 1f
    private var left = 0f
    private var top = 0f
    var extra = 0f
    var high = 0f
    private data class Target(val rect: RectF,val callback: ()->Unit)
    private val targets = ArrayList<Target>()
    private var pressed: RectF? = null
    private val edgeWidth = 18f * resources.displayMetrics.density
    private var edgeDirection = 0
    private var downX = 0f
    private var downY = 0f
    var time = 0f
    var intensity = 1f

    fun setup(canvas: Canvas) {
        c = canvas
        // A portrait play area stays upright even in a wide multi-window host.
        var safeTop = 0
        var safeBottom = 0
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            rootWindowInsets?.displayCutout?.let {
                safeTop = it.safeInsetTop
                safeBottom = it.safeInsetBottom
            }
        }
        val safeHeight = (height-safeTop-safeBottom).coerceAtLeast(1)
        scale = min(width/720f,safeHeight/1280f)
        left = (width-720*scale)/2
        top = safeTop+(safeHeight-1280*scale)/2
        extra = left/scale
        high = (safeHeight/scale-1280).coerceIn(0f,360f)/2
        c.translate(left,top)
        c.scale(scale,scale)
        targets.clear()
    }
    fun fullScreen(bounds: RectF) {
        bounds.set(-extra,-top/scale,720+extra,(height-top)/scale)
    }
    fun hit(rect: RectF, action: ()->Unit) { targets.add(Target(rect,action)) }
    abstract fun tap()
    abstract fun back()
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = (event.x-left)/scale
        val y = (event.y-top)/scale
        val target = targets.lastOrNull { it.rect.contains(x,y) }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pressed = target?.rect
                downX = event.x
                downY = event.y
                edgeDirection = when {
                    downX < edgeWidth -> 1
                    downX > width - edgeWidth -> -1
                    else -> 0
                }
            }
            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN -> {
                pressed = null
                edgeDirection = 0
            }
            MotionEvent.ACTION_UP -> {
                // Android cancels the touch stream when it takes over a system gesture.
                // Handle only inward swipes that reached this full-screen view intact.
                val distance = (event.x - downX) * edgeDirection
                if (distance > 4 * edgeWidth && distance > 2 * abs(event.y - downY)) {
                    back()
                } else if (target!=null && pressed == target.rect) {
                    performClick()
                    tap()
                    target.callback()
                }
                pressed = null
                edgeDirection = 0
            }
        }
        invalidate()
        return true
    }
    override fun performClick(): Boolean { super.performClick(); return true }

    fun paint(color: Int, width: Float = 0f): Paint {
        p.shader = null
        p.style = if (width==0f) Paint.Style.FILL else Paint.Style.STROKE
        p.strokeWidth = width
        p.color = color
        return p
    }
    fun rect(r: RectF,color: Int,rad: Float=0f,line: Float=0f) =
        c.drawRoundRect(r,rad,rad,paint(color,line))
    fun gradient(r: RectF, rad: Float, vararg colors: Int, stroke: Float=0f) {
        paint(Color.WHITE,stroke)
        p.shader = LinearGradient(0f,r.top,0f,r.bottom,colors,null,Shader.TileMode.CLAMP)
        c.drawRoundRect(r,rad,rad,p)
        p.shader = null
    }
    fun metal(r: RectF,rad: Float,w: Float) {
        gradient(r,rad,0xfffff5b0.toInt(),0xffffbc3b.toInt(),0xff9a500d.toInt(),0xfffdd982.toInt(),0xffb76a22.toInt(),stroke=w)
    }
    fun panel(r: RectF,color: Int=0xf0100b27.toInt(),rad: Float=24f,border: Float=2f) {
        rect(r,0x99040013.toInt(),rad,border+4)
        rect(r,color,rad)
        metal(r,rad,border)
    }
    fun label(s: String,x: Float,y: Float,size: Float,color: Int=cream,
              max: Float=1250f,font: Typeface=bold,align: Paint.Align=Paint.Align.CENTER,outline: Float=0f) {
        paint(color)
        p.typeface = font
        p.textAlign = align
        p.textSize = size
        val len = p.measureText(s)
        if (len>max) p.textSize = size*max/len
        val baseline = y-(p.ascent()+p.descent())*.5f
        if (outline>0) c.drawText(s,x,baseline+2,paint(0xff220f20.toInt(),outline))
        c.drawText(s,x,baseline,paint(color))
    }
    fun title(s: String,x: Float,y: Float,size: Float,max: Float = 1200f) =
        label(s,x,y,size,gold,max,serif,outline=5f)
    fun draw(sprite: Sprite,x: Float,y: Float,w: Float,h: Float=w,opacity: Int=255) {
        c.drawBitmap(sprite.image,sprite.source,box(x,y,w,h),paint(argb(Color.WHITE,opacity)))
    }
    fun icon(index: Int,x: Float,y: Float,size: Float,opacity: Int=255) =
        draw(art.icons[index],x,y,size,opacity=opacity)
    fun cover(bitmap: Bitmap,r: RectF,focus: Float=.5f) {
        val factor = max(r.width()/bitmap.width,r.height()/bitmap.height)
        val w = bitmap.width*factor
        val h = bitmap.height*factor
        c.save()
        c.clipRect(r)
        c.drawBitmap(bitmap,null,box(r.left+w/2+(r.width()-w)*focus,r.centerY(),w,h),paint(Color.WHITE))
        c.restore()
    }
    fun clip(r: RectF, radius: Float) {
        c.clipPath(Path().apply { addRoundRect(r,radius,radius,Path.Direction.CW) })
    }
    fun line(x: Float,y: Float,x2: Float,y2: Float,color: Int,width: Float) {
        p.strokeCap = Paint.Cap.ROUND
        c.drawLine(x,y,x2,y2,paint(color,width))
    }
    fun jewel(x: Float,y: Float,d: Float,color: Int) {
        c.save()
        c.rotate(45f,x,y)
        val r = box(x,y,d,d)
        gradient(r,2f,cream,color,ink)
        metal(r,2f,2f)
        c.restore()
    }
    fun bar(x: Float,y: Float,w: Float,ratio: Float,color: Int=mint,h: Float=14f) {
        val r = box(x,y,w,h)
        rect(r,0xff05051a.toInt(),h)
        rect(r,0xff856441.toInt(),h,1.5f)
        val length = (w-5)*ratio.coerceIn(0f,1f)
        if (length>0) gradient(RectF(r.left+2.5f,r.top+2.5f,r.left+2.5f+length,r.bottom-2.5f),h,cream,color,argb(color,145))
    }
    fun button(s: String,x: Float,y: Float,w: Float,h: Float=76f,primary: Boolean=false,
               size: Float=29f,caption: String?=null,action: ()->Unit) {
        val r = box(x,y,w,h)
        hit(r,action)
        c.save()
        if (pressed == r) c.scale(.95f,.95f,x,y)
        val radius = h*.36f
        rect(box(x,y+5,w+5,h+5),0xff361935.toInt(),radius)
        if (primary) gradient(r,radius,0xff76ffce.toInt(),0xff0bbc98.toInt(),0xff006160.toInt(),0xff009f78.toInt())
        else gradient(r,radius,0xff8252c6.toInt(),0xff4d288d.toInt(),0xff271353.toInt(),0xff4b2777.toInt())
        metal(r,radius,if(primary) 5f else 3f)
        val inner = box(x,y,w-12,h-12)
        rect(inner,0x66ffffff,radius-4,1.5f)
        if (primary) {
            jewel(r.left+4,y,h*.21f,mint)
            jewel(r.right-4,y,h*.21f,mint)
        }
        label(s,x,if(caption==null) y-1 else y-18,size,cream,w-32,serif,outline=4f)
        if (caption!=null) label(caption,x,y+30,26f,cream,w-32,bold,outline=2f)
        c.restore()
    }
    fun roundButton(x: Float,y: Float,kind: String,action: ()->Unit) {
        val r = box(x,y,78f,78f)
        hit(box(x,y,92f,92f),action)
        panel(r,0xf21e113c.toInt(),40f,3f)
        if (kind=="back") {
            line(x-15,y,x+15,y,gold,6f)
            line(x-15,y,x-1,y-14,gold,6f)
            line(x-15,y,x-1,y+14,gold,6f)
        } else if (kind=="pause") {
            line(x-7,y+13,x-7,y-13,gold,8f)
            line(x+7,y+13,x+7,y-13,gold,8f)
        } else icon(kind.toInt(),x,y,54f)
    }
    fun stars(count: Int,x: Float,y: Float,d: Float) {
        for (i in -1..1) icon(4,x+i*d*1.03f,y+abs(i)*d*.08f,d,if (i+1<count) 255 else 65)
    }
    fun glow(x: Float,y: Float,r: Float,color: Int) {
        paint(Color.WHITE)
        p.shader = RadialGradient(x,y,r,color,argb(color,0),Shader.TileMode.CLAMP)
        c.drawCircle(x,y,r,p)
        p.shader=null
    }
    fun particles(world: Int) {
        if (intensity==0f) return
        val span = 720+2*extra
        for (i in 0 until (58*intensity).toInt()) {
            val v = (i*119f+time*(18+i%9*5))%(1340+2*high)
            val x = (i*373f)%span-extra+sin(time+i)*15
            val y = if (world==1 || world==2) v-high else 1310+high-v
            val a = ((sin(time*2+i)+1)*77+35).toInt()
            val d = 2f+i%4
            when(world) {
                1 -> { c.save(); c.rotate(time*42+i*80,x,y); c.drawOval(box(x,y,2*d,4*d),paint(argb(0xffb4ff53.toInt(),a))); c.restore() }
                2 -> c.drawCircle(x,y,d*.6f,paint(argb(gold,a)))
                3 -> c.drawCircle(x,y,d*1.6f,paint(argb(mint,a),1.6f))
                4 -> line(x,y,x+2,y+d*2,argb(0xffff8833.toInt(),a),3f)
                else -> { line(x-d,y,x+d,y,argb(cream,a),1.8f); line(x,y-d,x,y+d,argb(cream,a),1.8f) }
            }
        }
    }
}
