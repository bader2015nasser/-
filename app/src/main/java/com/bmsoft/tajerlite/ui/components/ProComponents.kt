package com.bmsoft.tajerlite.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bmsoft.tajerlite.ui.theme.BrandBlue
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.BrandGreen
import com.bmsoft.tajerlite.ui.theme.BrandRed
import java.util.Locale

fun formatMoney(amount: Double, currency: String = ""): String {
    val num = String.format(Locale.US, "%,.2f", amount)
    return if (currency.isBlank()) num else "$num $currency"
}

@Composable
fun ProIcon(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        modifier = modifier.size(size)
    )
}

@Composable
fun SectionHeader(
    title: String,
    @DrawableRes iconRes: Int,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProIcon(resId = iconRes, contentDescription = title, size = 32.dp)
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

data class DailyBarPoint(
    val dayLabel: String,
    val sales: Double,
    val outflow: Double
)

@Composable
fun WeeklyPerformanceChart(
    points: List<DailyBarPoint>,
    currency: String,
    modifier: Modifier = Modifier
) {
    val maxVal = points.maxOfOrNull { maxOf(it.sales, it.outflow) }?.coerceAtLeast(1.0) ?: 1.0
    val gridLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الأداء المالي (آخر 7 أيام)",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 15.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(color = BrandGreen, label = "مبيعات")
                    LegendDot(color = BrandRed, label = "مشتريات/صرف")
                }
            }

            if (points.all { it.sales == 0.0 && it.outflow == 0.0 }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ستظهر أعمدة الأداء هنا فور تسجيل فواتير أو حركات يومية",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                ) {
                    val chartHeight = size.height - 12f
                    val groupWidth = size.width / points.size.coerceAtLeast(1)
                    val barWidth = (groupWidth * 0.28f).coerceIn(10f, 26f)
                    val gap = 6f

                    for (i in 0..3) {
                        val lineY = chartHeight * (i / 3f)
                        drawLine(
                            color = gridLineColor,
                            start = Offset(0f, lineY),
                            end = Offset(size.width, lineY),
                            strokeWidth = 1.5f
                        )
                    }

                    points.forEachIndexed { idx, pt ->
                        val centerX = groupWidth * idx + groupWidth / 2f
                        val salesH = ((pt.sales / maxVal).toFloat() * chartHeight).coerceAtLeast(if (pt.sales > 0) 6f else 2f)
                        val outH = ((pt.outflow / maxVal).toFloat() * chartHeight).coerceAtLeast(if (pt.outflow > 0) 6f else 2f)

                        drawRoundRect(
                            color = BrandGreen,
                            topLeft = Offset(centerX - barWidth - gap / 2f, chartHeight - salesH),
                            size = Size(barWidth, salesH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawRoundRect(
                            color = BrandRed.copy(alpha = 0.85f),
                            topLeft = Offset(centerX + gap / 2f, chartHeight - outH),
                            size = Size(barWidth, outH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    points.forEach { pt ->
                        Text(
                            text = pt.dayLabel,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                val weekSales = points.sumOf { it.sales }
                val weekOut = points.sumOf { it.outflow }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "مبيعات الأسبوع: ${formatMoney(weekSales, currency)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BrandGreen
                    )
                    Text(
                        text = "المشتريات/الصرف: ${formatMoney(weekOut, currency)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BrandRed
                    )
                }
            }
        }
    }
}

data class ChannelSlice(
    val label: String,
    val amount: Double,
    val color: Color
)

@Composable
fun ChannelBreakdownChart(
    title: String,
    slices: List<ChannelSlice>,
    currency: String,
    modifier: Modifier = Modifier
) {
    val total = slices.sumOf { it.amount }.coerceAtLeast(0.0)
    val emptyRingColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(106.dp)) {
                        val stroke = Stroke(width = 22f, cap = StrokeCap.Butt)
                        if (total <= 0.0) {
                            drawArc(
                                color = emptyRingColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = stroke
                            )
                        } else {
                            var start = -90f
                            slices.filter { it.amount > 0 }.forEach { slice ->
                                val sweep = ((slice.amount / total) * 360.0).toFloat()
                                drawArc(
                                    color = slice.color,
                                    startAngle = start,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = stroke
                                )
                                start += sweep
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("الإجمالي", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (total >= 1000) String.format(Locale.US, "%.1fK", total / 1000.0) else String.format(Locale.US, "%.0f", total),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    slices.forEach { slice ->
                        val pct = if (total > 0) (slice.amount / total * 100.0) else 0.0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(slice.color)
                                )
                                Text(slice.label, fontSize = 12.sp)
                            }
                            Text(
                                text = "${formatMoney(slice.amount, currency)} (${String.format(Locale.US, "%.0f", pct)}%)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = slice.color
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

val ChannelCashColor = BrandGreen
val ChannelJaibColor = BrandBlue
val ChannelWalletColor = BrandGold
val ChannelCreditColor = Color(0xFF7B61FF)

data class StatementRowAction(
    val label: String,
    val isDestructive: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun ThreeDHomeTile(
    title: String,
    metricText: String,
    @DrawableRes iconRes: Int,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0
) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 7.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = accentColor.copy(alpha = 0.30f)
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(
                            accentColor.copy(alpha = 0.14f),
                            MaterialTheme.colorScheme.surface,
                            accentColor.copy(alpha = 0.06f)
                        )
                    )
                )
        ) {
            // Subtle bottom 3D bevel lip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(
                                accentColor.copy(alpha = 0.35f),
                                accentColor.copy(alpha = 0.65f),
                                accentColor.copy(alpha = 0.35f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    // 3D volumetric icon pedestal with raised base rim
                    Box(
                        modifier = Modifier
                            .size(width = 60.dp, height = 62.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(width = 56.dp, height = 54.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(accentColor.copy(alpha = 0.36f))
                        )
                        androidx.compose.material3.Surface(
                            shape = RoundedCornerShape(17.dp),
                            shadowElevation = 6.dp,
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        androidx.compose.ui.graphics.Brush.linearGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.65f),
                                                accentColor.copy(alpha = 0.18f),
                                                accentColor.copy(alpha = 0.28f)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                ProIcon(resId = iconRes, contentDescription = title, size = 38.dp)
                            }
                        }
                    }

                    if (badgeCount > 0) {
                        androidx.compose.material3.Surface(
                            shape = CircleShape,
                            color = BrandRed,
                            shadowElevation = 3.dp
                        ) {
                            Text(
                                text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                androidx.compose.material3.Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = accentColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = metricText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StatementTableHeader(
    colDate: String,
    colStatement: String,
    colMovement: String,
    colBalance: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(colDate, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f).padding(end = 4.dp), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(colStatement, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.9f).padding(horizontal = 4.dp), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(colMovement, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f).padding(horizontal = 4.dp), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(colBalance, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f).padding(start = 4.dp), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Box(modifier = Modifier.size(28.dp))
    }
}

@Composable
fun StatementTableRow(
    dateText: String,
    statement: String,
    subStatement: String = "",
    movementText: String,
    movementColor: Color,
    balanceText: String,
    balanceColor: Color = MaterialTheme.colorScheme.onSurface,
    actions: List<StatementRowAction>,
    onRowClick: (() -> Unit)? = null,
    isAlternate: Boolean = false,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val rowBg = if (isAlternate) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Column(modifier = modifier.fillMaxWidth().background(rowBg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onRowClick != null) Modifier.clickable(onClick = onRowClick)
                    else Modifier
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dateText,
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.9f)
            )
            Column(
                modifier = Modifier
                    .weight(1.9f)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = statement,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subStatement.isNotBlank()) {
                    Text(
                        text = subStatement,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = movementText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = movementColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1.1f)
            )
            Text(
                text = balanceText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = balanceColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1.1f)
            )
            Box {
                androidx.compose.material3.IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "خيارات السطر",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                androidx.compose.material3.DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    actions.forEach { action ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = {
                                Text(
                                    text = action.label,
                                    fontSize = 13.sp,
                                    color = if (action.isDestructive) BrandRed else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                action.onClick()
                            }
                        )
                    }
                }
            }
        }
        androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    }
}

@Composable
fun StarRatingText(stars: Int, modifier: Modifier = Modifier) {
    val filled = stars.coerceIn(1, 5)
    val text = "★".repeat(filled) + "☆".repeat(5 - filled)
    Text(
        text = text,
        color = BrandGold,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
    )
}

@Composable
fun TierBadge(
    tier: com.bmsoft.tajerlite.data.CustomerTier,
    isEnglish: Boolean,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (tier) {
        com.bmsoft.tajerlite.data.CustomerTier.GOLDEN -> Color(0xFFFEF3C7) to Color(0xFF92400E)
        com.bmsoft.tajerlite.data.CustomerTier.REGULAR -> Color(0xFFD1FAE5) to Color(0xFF065F46)
        com.bmsoft.tajerlite.data.CustomerTier.DELAYED -> Color(0xFFFEE2E2) to Color(0xFFB91C1C)
        com.bmsoft.tajerlite.data.CustomerTier.INACTIVE -> Color(0xFFE5E7EB) to Color(0xFF374151)
        com.bmsoft.tajerlite.data.CustomerTier.BLOCKED -> Color(0xFF7F1D1D) to Color.White
    }
    androidx.compose.material3.Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = if (isEnglish) tier.labelEn else tier.labelAr,
            color = fg,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
