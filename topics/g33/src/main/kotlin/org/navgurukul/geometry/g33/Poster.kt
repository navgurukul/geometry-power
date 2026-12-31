package org.navgurukul.geometry.g33

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.navgurukul.geometry.core.geo.V3
import org.navgurukul.geometry.kit.LocalStill
import org.navgurukul.geometry.kit.rememberAwake
import org.navgurukul.geometry.kit.rememberFrames
import org.navgurukul.geometry.kit.wakes
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** A block of soap opens and closes on its turntable, and in it stands a perfect six-sided face. */
@Composable internal fun Living(modifier: Modifier) { val still = LocalStill.current; val body = remember { Body(Form3.CUBE, 5.0) }; val blade = remember { org.navgurukul.geometry.core.geo.Blade(body.solid.middle, V3(1.0, 1.0, 1.0)) }; val cut = remember { Cut(body, blade) }; val halves = remember { body.solid.split(blade).let { (a, b) -> Model(a!!) to Model(b!!) } }; val path = remember { Path() }; val awake = rememberAwake(); val time = rememberFrames(on = !still, awake = awake) {}
    val back = remember { Brush.verticalGradient(listOf(Light.SOAP.high, Light.SOAP.low)) }
    Canvas(modifier.wakes(awake)) { val px = 1.dp.toPx(); val t = time.value; val open = if (still) 1.0 else ease(0.5 + 0.72 * kotlin.math.cos(t * 2 * PI / 10)); val turn = if (still) 118.0 else 118.0 + 16 * sin(t * 2 * PI / 13); drawRect(back); val floor = size.height * 0.56f; drawRect(Color(0x40B7A4E0), Offset(0f, floor), Size(size.width, size.height - floor)); drawLine(Color(0x8CFFFFFF), Offset(0f, floor), Offset(size.width, floor), 2 * px)
        val tall = size.height > size.width; val k = if (tall) min(size.width * 0.84f / 8.8f, size.height * 0.78f / 13f) else min(size.width * 0.86f / 15f, size.height * 0.80f / 8.4f); val v = sight(turn, 24.0, body.solid.middle, if (tall) Offset(size.width * 0.5f, size.height * 0.56f + 2.0f * k) else Offset(size.width * 0.5f - 3.1f * k, size.height * 0.52f), k); turntable(v, body.solid.middle, 4.4, turn, 24.0, px, Color(0xFF8A76B8)); val dye: (Int) -> Color = { if (it > 5) Dye.SOAP else Dye.of(it) }
        model(v, halves.second, paint = dye); fun at(p: org.navgurukul.geometry.core.geo.P, up: V3 = V3.O) = v.at(blade.lift(p) + up)
        if (open > 0.02) { path.shape(cut.face.map { at(it) }); drawPath(path, Dye.SOAP); for (dark in listOf(true, false)) for (s in cut.sides) drawLine(if (dark) Dye.INK else Dye.of(s.skin), at(s.ps.first()), at(s.ps.last()), (if (dark) 8f else 5f) * px, StrokeCap.Round) }
        /* well clear of the face it uncovers: straight up when there is height, to the side when there is width */ val up = if (tall) V3.Z * (6.2 * open) else v.right * (6.4 * open) + V3.Z * (0.9 * open); model(v, halves.first, Rig.shift(up), paint = dye)
        if (open <= 0.02) { path.shape(cut.face.map { at(it) }); drawPath(path, Dye.LINE.copy(alpha = 0f), style = Stroke(px, join = StrokeJoin.Round)) } } }
