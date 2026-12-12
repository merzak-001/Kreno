package dz.kreno.scanner.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dz.kreno.scanner.PipelineStage
import dz.kreno.scanner.R

enum class AppLang(val code: String) {
    FR("fr"),
    AR("ar"),
}

val LocalAppLang = staticCompositionLocalOf { AppLang.FR }

@Composable
fun tr(fr: String, ar: String): String =
    if (LocalAppLang.current == AppLang.AR) ar else fr

fun trSync(lang: AppLang, fr: String, ar: String): String =
    if (lang == AppLang.AR) ar else fr

@Composable
fun stageLabel(stage: PipelineStage): String = when (stage) {
    PipelineStage.EN_ATTENTE -> tr("En Attente", "قيد الانتظار")
    PipelineStage.CODE -> tr("Code", "قانون المرور")
    PipelineStage.CRENEAU -> tr("Créneau", "الركن")
    PipelineStage.CIRCUIT -> tr("Circuit", "السياقة")
    PipelineStage.PERMIS_OBTENU -> tr("Permis Obtenu", "رخصة محصلة")
}

@Composable
fun disciplineLabel(type: String): String = when (type.lowercase()) {
    "code" -> tr("Code", "قانون المرور")
    "creneau" -> tr("Créneau", "الركن")
    "circulation" -> tr("Circulation", "السياقة")
    else -> type.replaceFirstChar { it.uppercase() }
}

@Composable
fun examResultLabel(result: String): String = when (result.lowercase()) {
    "passed" -> tr("Réussi", "ناجح")
    "failed" -> tr("Ajourné", "مؤجل")
    "absent_excused" -> tr("Absent excusé", "غائب بعذر")
    "absent_unexcused" -> tr("Absent", "غائب")
    else -> tr("En attente", "قيد الانتظار")
}

@Composable
fun paymentMethodLabel(method: String): String = when (method.lowercase()) {
    "especes" -> tr("Espèces", "نقداً")
    "virement" -> tr("Virement / BaridiMob", "تحويل / بريدي موب")
    "cheque" -> tr("Chèque", "شيك")
    else -> method
}

@Composable
fun formatDzdLoc(amount: Double): String {
    val num = java.text.NumberFormat.getIntegerInstance(java.util.Locale.FRANCE).format(amount.toLong())
    val unit = tr("DZD", "دج")
    return "$num $unit"
}

fun decodeDataUrlBitmap(photoUrl: String): ImageBitmap? {
    if (photoUrl.isBlank() || !photoUrl.contains("base64,")) return null
    return runCatching {
        val clean = photoUrl.substringAfter("base64,")
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

@Composable
fun KrenoBrandIcon(
    size: Dp = 42.dp,
    cornerRadius: Dp = 12.dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "Kreno",
            contentScale = ContentScale.Fit,
            modifier = Modifier.matchParentSize(),
        )
    }
}

@Composable
fun CandidateAvatar(
    fullName: String,
    photoUrl: String,
    width: Dp = 44.dp,
    height: Dp = 44.dp,
    cornerRadius: Dp = 10.dp,
) {
    val bmp = remember(photoUrl) { decodeDataUrlBitmap(photoUrl) }
    val shape = RoundedCornerShape(cornerRadius)
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = fullName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width, height)
                .clip(shape)
                .border(1.dp, KrenoHairline, shape),
        )
    } else {
        val initials = fullName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "?" }
        Surface(
            color = KrenoAccentSoft,
            shape = shape,
            border = BorderStroke(1.dp, KrenoAccent.copy(alpha = 0.2f)),
            modifier = Modifier.size(width, height),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    initials,
                    color = KrenoOnAccentSoft,
                    fontSize = if (width >= 56.dp) 18.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
