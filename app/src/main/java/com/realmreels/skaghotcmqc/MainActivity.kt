package com.realmreels.skaghotcmqc

import android.app.*
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.text.InputFilter
import android.view.*
import android.widget.*
import com.realmreels.skaghotcmqc.ui.*
import java.io.File
import java.util.concurrent.Executors

@Suppress("DEPRECATION")
class MainActivity : Activity() {
    private lateinit var game: GameView
    private val worker = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        game = GameView(this)
        setContentView(game)
        immersive()
        if (Build.VERSION.SDK_INT >= 33)
            onBackInvokedDispatcher.registerOnBackInvokedCallback(0) { game.back() }
        worker.execute {
            val art = Artwork(resources)
            val photo = BitmapFactory.decodeFile(File(filesDir,"portrait.png").path)
            runOnUiThread { if (!isDestroyed) game.ready(art,photo) }
        }
    }

    private fun immersive() {
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.apply {
                hide(WindowInsets.Type.systemBars())
                systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else window.decorView.systemUiVisibility = 5894
    }
    override fun onWindowFocusChanged(focus: Boolean) {
        super.onWindowFocusChanged(focus)
        if (focus) immersive()
    }
    // API 33+ uses the native dispatcher registered in onCreate.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @Deprecated("Compatibility callback for Android 8 through 12L")
    override fun onBackPressed() = game.back()
    override fun onPause() { game.suspendGame(); super.onPause() }
    override fun onResume() { super.onResume(); game.wake() }
    override fun onDestroy() { game.sound.release(); worker.shutdown(); super.onDestroy() }

    fun editName() {
        val dialog = object : Dialog(this) {
            fun leaveEditor() {
                dismiss()
                game.back()
            }

            @android.annotation.SuppressLint("GestureBackNavigation")
            @Deprecated("Compatibility callback for Android 8 through 12L")
            override fun onBackPressed() = leaveEditor()
        }
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val field = object : EditText(this) {
            // Before Android 13 the keyboard can consume Back before the dialog sees it.
            @android.annotation.SuppressLint("GestureBackNavigation")
            override fun onKeyPreIme(keyCode: Int, event: KeyEvent): Boolean {
                if (Build.VERSION.SDK_INT >= 33 || keyCode != KeyEvent.KEYCODE_BACK)
                    return super.onKeyPreIme(keyCode, event)
                if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) dialog.leaveEditor()
                return true
            }
        }.apply {
            filters = arrayOf(InputFilter.LengthFilter(16))
            setSingleLine()
            setText(game.log.name)
            selectAll()
            setTextColor(cream)
            setHintTextColor(pale)
            hint = "Display name"
            textSize = 21f
            minEms = 12
            setPadding(30,26,30,26)
        }
        fun save() {
            game.log.name = field.text.toString()
            dialog.dismiss()
        }
        field.setOnEditorActionListener { _,_,_ -> save(); true }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40,24,40,22)
            addView(field)
            addView(TextView(context).apply {
                setText(R.string.save_name)
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(gold)
                gravity = Gravity.CENTER
                textSize = 19f
                setPadding(20,24,20,24)
                setOnClickListener { save() }
            })
        }
        dialog.setContentView(layout)
        dialog.window?.apply {
            setBackgroundDrawable(GradientDrawable().apply {
                setColor(ink); cornerRadius = 36f; setStroke(4,gold)
            })
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
        }
        dialog.show()
        if (Build.VERSION.SDK_INT >= 33) {
            dialog.onBackInvokedDispatcher.registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_OVERLAY
            ) { dialog.leaveEditor() }
        }
        field.requestFocus()
    }

    fun pickPhoto() {
        val intent = if (Build.VERSION.SDK_INT >= 33) Intent(android.provider.MediaStore.ACTION_PICK_IMAGES)
            else Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
        try { startActivityForResult(intent.setType("image/*"),10) }
        catch (_: android.content.ActivityNotFoundException) { game.notifyPlayer("No image picker available") }
    }

    private fun readPhoto(uri: android.net.Uri): Bitmap {
        if (Build.VERSION.SDK_INT >= 28) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver,uri)) { decoder,info,_ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val max = maxOf(info.size.width,info.size.height)
                decoder.setTargetSampleSize(maxOf(1,(max+1023)/1024))
            }
        }
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        fun decode() = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,options) }
        decode()
        require(options.outWidth>0 && options.outHeight>0)
        options.inJustDecodeBounds = false
        while (maxOf(options.outWidth,options.outHeight)/options.inSampleSize>1024) options.inSampleSize *= 2
        val raw = requireNotNull(decode())
        val orientation = runCatching {
            contentResolver.openInputStream(uri)?.use {
                @android.annotation.SuppressLint("ExifInterface")
                val exif = android.media.ExifInterface(it)
                exif.getAttributeInt("Orientation",1)
            }
        }.getOrNull()
        val rotation = when (orientation) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> return raw }
        return Bitmap.createBitmap(raw,0,0,raw.width,raw.height,Matrix().apply { postRotate(rotation) },true)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if (requestCode != 10 || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        worker.execute {
            val result = runCatching {
                val raw = readPhoto(uri)
                val side = minOf(raw.width,raw.height)
                val center = Bitmap.createBitmap(raw,(raw.width-side)/2,(raw.height-side)/2,side,side)
                val b = Bitmap.createScaledBitmap(center,320,320,true)
                val tmp = File(filesDir,"photo.tmp")
                tmp.outputStream().use { check(b.compress(Bitmap.CompressFormat.PNG,100,it)) }
                check(tmp.renameTo(File(filesDir,"portrait.png")))
                b
            }
            runOnUiThread {
                if (!isDestroyed) result.fold({
                    game.photo = Sprite(it)
                    game.log.set("avatar",8)
                },{ game.notifyPlayer("Could not read that image") })
            }
        }
    }
}
