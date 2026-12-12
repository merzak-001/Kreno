package dz.kreno.scanner.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SplashLoadingScreen(
    userEmail: String,
    errorMessage: String?,
    onRetry: () -> Unit,
    onLogout: () -> Unit,
    onToggleLang: () -> Unit,
) {
    val isAr = LocalAppLang.current == AppLang.AR
    val infiniteTransition = rememberInfiniteTransition(label = "kreno_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KrenoBg)
            .systemBarsPadding()
            .padding(24.dp),
    ) {
        // Top-end subtle language switcher
        TextButton(
            onClick = onToggleLang,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .heightIn(min = 48.dp),
        ) {
            Text(
                if (isAr) "FR" else "العربية",
                color = KrenoAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
            )
        }

        Card(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = KrenoSurface),
            border = BorderStroke(1.dp, KrenoHairline),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Animated Brand Emblem
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(88.dp)) {
                    if (errorMessage == null) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(KrenoAccent.copy(alpha = pulseAlpha)),
                        )
                    }
                    Surface(
                        color = if (errorMessage == null) KrenoAccent else KrenoRose,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.size(60.dp),
                        shadowElevation = 4.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "K",
                                color = Color.White,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // Brand Title + Subtitle
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            "Kreno",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = KrenoSlate,
                        )
                        Surface(
                            color = KrenoAccentSoft,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, KrenoAccent.copy(alpha = 0.25f)),
                        ) {
                            Text(
                                "DZ",
                                color = KrenoOnAccentSoft,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        tr("Gestion Auto-École", "تسيير مدرسة تعليم السياقة"),
                        fontSize = 13.sp,
                        color = KrenoMuted,
                    )
                }

                // Active account pill
                if (userEmail.isNotBlank()) {
                    Surface(
                        color = KrenoRaised,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, KrenoHairline),
                    ) {
                        Text(
                            userEmail,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = KrenoSlateMid,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                if (errorMessage == null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = KrenoAccent,
                            trackColor = KrenoAccentSoft,
                        )
                        Text(
                            tr("Synchronisation de vos données...", "جاري مزامنة بيانات مدرستك..."),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = KrenoSlateMid,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            tr("Candidats • Planning • Examens • Finances", "المترشحون • الحصص • الامتحانات • المالية"),
                            fontSize = 11.sp,
                            color = KrenoMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Surface(
                        color = KrenoRoseSoft,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, KrenoRose.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = KrenoRose,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    tr("Impossible de charger les données", "تعذر تحميل البيانات"),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = KrenoRose,
                                )
                                Text(
                                    errorMessage,
                                    fontSize = 12.sp,
                                    color = KrenoSlateMid,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KrenoAccent,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Réessayer", "إعادة المحاولة"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }

                HorizontalDivider(color = KrenoHairline)

                TextButton(
                    onClick = onLogout,
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Text(
                        tr("Se reconnecter / Changer de compte", "إعادة الدخول / تغيير الحساب"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = KrenoMuted,
                    )
                }
            }
        }
    }
}
