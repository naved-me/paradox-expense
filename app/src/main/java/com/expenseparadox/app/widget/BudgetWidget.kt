package com.expenseparadox.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.expenseparadox.app.MainActivity
import com.expenseparadox.app.data.BudgetSummary
import com.expenseparadox.app.data.TransactionRepository
import com.expenseparadox.app.ui.ThemePrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

val EXTRA_LAUNCH_TARGET = ActionParameters.Key<String>("launch_target")

private val SIZE_COMPACT = DpSize(120.dp, 70.dp)
private val SIZE_MEDIUM = DpSize(195.dp, 105.dp)
private val SIZE_WIDE = DpSize(270.dp, 105.dp)
private val SIZE_LARGE = DpSize(270.dp, 155.dp)

class BudgetWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SIZE_COMPACT, SIZE_MEDIUM, SIZE_WIDE, SIZE_LARGE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = TransactionRepository(context)
        val summary = repo.getBudgetSummary()
        val opacity = ThemePrefs.loadWidgetOpacity(context)

        provideContent {
            GlanceTheme {
                WidgetContent(summary = summary, opacityPercent = opacity)
            }
        }
    }
}

@Composable
private fun WidgetContent(summary: BudgetSummary, opacityPercent: Int) {
    val size = LocalSize.current
    val isCompact = size.width < 180.dp || size.height < 95.dp
    val isLarge = size.width >= 250.dp && size.height >= 140.dp
    val isWide = size.width >= 250.dp && !isLarge && !isCompact

    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
    fun fmt(v: Double): String = "₹${formatter.format(v.roundToLong())}"

    val alpha = (opacityPercent.coerceIn(0, 100) / 100f)
    val bgMain = Color(0xFF0B1F1B).copy(alpha = alpha)
    val bgCard = Color(0xFF122D27).copy(alpha = (alpha * 0.88f).coerceIn(0f, 1f))
    val accentMint = Color(0xFF2DD4BF)
    val textMuted = Color(0xFF94B5AE)
    val textSoft = Color(0xFFD1E7E2)
    val leftColor = if (summary.remainingBudget >= 0) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(22.dp)
            .background(bgMain)
            .padding(if (isCompact) 10.dp else 14.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Header row
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isCompact) "Daily" else "₹ Paradox • Daily Allowance",
                style = TextStyle(
                    color = ColorProvider(accentMint),
                    fontSize = if (isCompact) 11.sp else 12.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Row(
                modifier = GlanceModifier
                    .cornerRadius(50.dp)
                    .background(bgCard)
                    .padding(horizontal = if (isCompact) 8.dp else 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${summary.daysRemaining} days left",
                    style = TextStyle(
                        color = ColorProvider(textSoft),
                        fontSize = if (isCompact) 10.sp else 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(if (isCompact) 3.dp else 6.dp))

        when {
            isCompact -> {
                Text(
                    text = "${fmt(summary.dailyAllowance)}/day",
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "Left: ${fmt(summary.remainingBudget)}",
                    style = TextStyle(color = ColorProvider(leftColor), fontSize = 11.sp)
                )
            }

            isWide -> {
                // 2x4 wide layout: left hero allowance, right stat pills
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "${fmt(summary.dailyAllowance)}/day",
                            style = TextStyle(
                                color = ColorProvider(Color.White),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        Text(
                            text = "Budget: ${fmt(summary.monthlyBudget)}",
                            style = TextStyle(
                                color = ColorProvider(textMuted),
                                fontSize = 12.sp
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    Column(
                        modifier = GlanceModifier
                            .cornerRadius(12.dp)
                            .background(bgCard)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Monthly Left",
                            style = TextStyle(color = ColorProvider(textMuted), fontSize = 10.sp)
                        )
                        Text(
                            text = fmt(summary.remainingBudget),
                            style = TextStyle(
                                color = ColorProvider(leftColor),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Column(
                        modifier = GlanceModifier
                            .cornerRadius(12.dp)
                            .background(bgCard)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Spent",
                            style = TextStyle(color = ColorProvider(textMuted), fontSize = 10.sp)
                        )
                        Text(
                            text = fmt(summary.totalSpentInCycle),
                            style = TextStyle(
                                color = ColorProvider(textSoft),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            isLarge -> {
                Text(
                    text = "${fmt(summary.dailyAllowance)}/day",
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.height(8.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .cornerRadius(12.dp)
                            .background(bgCard)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Monthly Left",
                            style = TextStyle(color = ColorProvider(textMuted), fontSize = 11.sp)
                        )
                        Text(
                            text = fmt(summary.remainingBudget),
                            style = TextStyle(
                                color = ColorProvider(leftColor),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .cornerRadius(12.dp)
                            .background(bgCard)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Spent",
                            style = TextStyle(color = ColorProvider(textMuted), fontSize = 11.sp)
                        )
                        Text(
                            text = fmt(summary.totalSpentInCycle),
                            style = TextStyle(
                                color = ColorProvider(textSoft),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .cornerRadius(12.dp)
                            .background(bgCard)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Budget",
                            style = TextStyle(color = ColorProvider(textMuted), fontSize = 11.sp)
                        )
                        Text(
                            text = fmt(summary.monthlyBudget),
                            style = TextStyle(
                                color = ColorProvider(textSoft),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            else -> {
                // 2x3 Medium
                Text(
                    text = "${fmt(summary.dailyAllowance)}/day",
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "Monthly Left: ${fmt(summary.remainingBudget)} • Spent: ${fmt(summary.totalSpentInCycle)}",
                    style = TextStyle(color = ColorProvider(leftColor), fontSize = 12.sp)
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = "Budget: ${fmt(summary.monthlyBudget)}",
                    style = TextStyle(color = ColorProvider(textSoft), fontSize = 11.sp)
                )
            }
        }
    }
}

class BudgetWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BudgetWidget()
}

object BudgetWidgetUpdater {
    fun refresh(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                BudgetWidget().updateAll(context.applicationContext)
            }
        }
    }
}
