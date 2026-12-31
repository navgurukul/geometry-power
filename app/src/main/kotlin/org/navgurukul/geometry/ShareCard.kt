package org.navgurukul.geometry

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import org.navgurukul.geometry.core.geo.Circle
import org.navgurukul.geometry.core.geo.P
import org.navgurukul.geometry.core.geo.around
import org.navgurukul.geometry.core.geo.mid
import org.navgurukul.geometry.kit.Ella
import org.navgurukul.geometry.kit.display
import org.navgurukul.geometry.kit.geo.GeoSetter
import org.navgurukul.geometry.kit.geo.Plot
import org.navgurukul.geometry.kit.geo.Span
import org.navgurukul.geometry.kit.geo.corner
import org.navgurukul.geometry.kit.geo.dot
import org.navgurukul.geometry.kit.geo.hasSigns
import org.navgurukul.geometry.kit.geo.ring
import org.navgurukul.geometry.kit.geo.shape
import org.navgurukul.geometry.kit.geo.side
import org.navgurukul.geometry.kit.geo.ticks
import org.navgurukul.geometry.kit.sans
import java.io.File
import java.io.IOException

/** What goes on a shared picture. Only app content: never a child's name, photo or voice, and nothing about how well they do. [body] is the rule in words, then in signs. */
data class Card(val title: String, val body: List<String>)

/** Draws a card and opens the phone's share menu. WhatsApp opens directly when it's installed and [whatsApp] is set. */
object ShareCard {
    const val W = 1080
    const val H = 1350

    /** The text sent with the picture. Play counts installs that come from shared links. */
    fun message(ctx: Context, text: String) =
        "$text\nhttps://play.google.com/store/apps/details?id=${ctx.packageName}&referrer=utm_source%3Dshare"

    fun share(ctx: Context, card: Card, text: String, whatsApp: Boolean = true): Boolean {
        val send = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, message(ctx, text))
        try {
            val uri = save(ctx, card)
            send.setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            send.clipData = ClipData.newRawUri("", uri)
        } catch (e: IOException) {
            send.type = "text/plain" // the phone is full: share the words and the link
        }
        if (whatsApp && open(ctx, Intent(send).setPackage("com.whatsapp"))) return true
        return open(ctx, Intent.createChooser(send, null))
    }

    private fun open(ctx: Context, intent: Intent) = try { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true } catch (e: ActivityNotFoundException) { false }

    private fun save(ctx: Context, card: Card): Uri {
        val file = File(File(ctx.cacheDir, "share").apply { mkdirs() }, "card.png"); val picture = draw(ctx, card)
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }; picture.recycle()
        return FileProvider.getUriForFile(ctx, "${ctx.packageName}.share", file)
    }

    /** Drawn with the app's own pens, so signs such as ∠ and √ look as they do on screen. */
    fun draw(ctx: Context, card: Card): Bitmap { val out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); val density = Density(3f, 1f)
        val words = TextMeasurer(createFontFamilyResolver(ctx), density, LayoutDirection.Ltr); val signs = GeoSetter(words, density)
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(out.asImageBitmap()), Size(W.toFloat(), H.toFloat())) { card(words, signs, card, ctx.getString(R.string.app_name)) }
        return out }

    private fun DrawScope.card(words: TextMeasurer, signs: GeoSetter, card: Card, name: String) {
        drawRect(Ella.purple); val x = 60f; val y = 60f; val w = W - 120f; val h = H - 230f; drawRoundRect(Ella.white, Offset(x, y), Size(w, h), CornerRadius(64f))
        fun put(text: String, style: TextStyle, top: Float, wide: Float = w - 110f): Float { val r = words.measure(text, style, constraints = Constraints(maxWidth = wide.toInt())); drawText(r, topLeft = Offset(size.width / 2 - r.size.width / 2, top)); return r.size.height.toFloat() }
        // A triangle in its circle: true of any triangle, whatever the rule on the card.
        val top = y + 50f; val a = P.polar(10.0, 205.0); val b = P.polar(10.0, 338.0); val c = P.polar(10.0, 82.0); val plot = Plot(Rect(x + 250, top, x + w - 250, top + 400f), Span(P(-10.6, -10.6), P(10.6, 10.6))); val o = around(a, b, c) ?: Circle(P.O, 10.0)
        ring(plot, o, Ella.purple.copy(alpha = 0.35f), fill = Ella.lilac); for (p in listOf(a, b, c)) side(plot, o.c, p, Ella.pink, 2.dp, dash = true); corner(plot, b, a, c, Ella.purple); shape(plot, listOf(a, b, c), Ella.ink, null); for (p in listOf(a, b, c)) { dot(plot, p, Ella.purpleDark); ticks(plot, o.c, p, 1, Ella.pink) }; dot(plot, o.c, Ella.pink)
        val head = top + 425f; val used = put(card.title, display(27.sp, Ella.purpleDark), head); val from = head + used + 14f; val room = y + h - 30f - from
        // Long rules shrink to fit rather than run off the card.
        var s = 25f; fun fits(s: Float): Float { val said = words.measure(card.body.first(), sans(s.sp, weight = FontWeight.Bold, align = TextAlign.Center), constraints = Constraints(maxWidth = (w - 110f).toInt())).size.height; return said + card.body.drop(1).sumOf { signs.set(it, display((s * 1.15f).sp)).let { b -> (b.up + b.down + 36f).toDouble() } }.toFloat() }
        while (s > 11f && fits(s) > room) s -= 1f
        var at = from + (room - fits(s)) / 2; at += put(card.body.first(), sans(s.sp, weight = FontWeight.Bold, align = TextAlign.Center), at)
        for (line in card.body.drop(1)) { var k = s * 1.15f; var b = signs.set(line, display(k.sp, Ella.purpleDark)); while (b.w > w - 90f && k > 9f) { k -= 1f; b = signs.set(line, display(k.sp, Ella.purpleDark)) }; b.draw(this, Offset(size.width / 2 - b.w / 2, at + 36f)); at += b.up + b.down + 36f }
        put(name, display(19.sp, Ella.white), H - 135f, w)
    }
}
