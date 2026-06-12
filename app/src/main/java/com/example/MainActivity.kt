package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Expense
import com.example.data.Income
import com.example.data.Invoice
import com.example.data.Mileage
import com.example.ui.FinanceViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    private val viewModel: FinanceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppScreen(viewModel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainAppScreen(viewModel: FinanceViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Database states
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val incomes by viewModel.incomes.collectAsStateWithLifecycle()
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()
    val mileage by viewModel.mileage.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(FlowDarkBg),
        bottomBar = {
            BottomNavigationBar(
                currentScreen = viewModel.currentScreen,
                onScreenSelected = { viewModel.currentScreen = it }
            )
        },
        floatingActionButton = {
            if (viewModel.currentScreen != "ai") {
                FloatingActionButton(
                    onClick = { viewModel.activeModal = "expense" },
                    containerColor = FlowAccent,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.testTag("fab_add")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Item")
                }
            }
        },
        containerColor = FlowDarkBg,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Main views routing
            AnimatedContent(
                targetState = viewModel.currentScreen,
                transitionSpec = {
                    fadeIn() + slideInVertically { it / 2 } togetherWith
                            fadeOut() + slideOutVertically { -it / 2 }
                },
                label = "ScreenTransition"
            ) { screen ->
                when (screen) {
                    "home" -> HomeScreen(
                        viewModel = viewModel,
                        expenses = expenses,
                        incomes = incomes,
                        invoices = invoices,
                        mileage = mileage,
                        onNavigate = { viewModel.currentScreen = it }
                    )
                    "expenses" -> ExpensesScreen(
                        expenses = expenses,
                        onScanClick = {
                            viewModel.activeModal = "expense"
                        },
                        onDeleteExpense = { viewModel.deleteExpense(it) }
                    )
                    "invoice" -> InvoicesScreen(
                        invoices = invoices,
                        onNewInvoiceClick = { viewModel.activeModal = "invoice" },
                        onSendReminder = { client ->
                            Toast.makeText(context, "Reminder sent to $client!", Toast.LENGTH_SHORT).show()
                        }
                    )
                    "tax" -> TaxScreen(
                        expenses = expenses,
                        incomes = incomes,
                        onExportPdf = {
                            Toast.makeText(context, "Tax report PDF generated! Check your downloads.", Toast.LENGTH_LONG).show()
                        }
                    )
                    "ai" -> AiChatScreen(viewModel)
                }
            }

            // Overlay sheets / State dialogs
            viewModel.activeModal?.let { modalType ->
                Dialog(onDismissRequest = { viewModel.activeModal = null }) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .clip(RoundedCornerShape(24.dp)),
                        color = FlowDarkBg2,
                        border = BorderStroke(1.dp, FlowBorder)
                    ) {
                        when (modalType) {
                            "expense" -> AddExpenseDialogContent(
                                onDismiss = { viewModel.activeModal = null },
                                onSave = { amount, desc, cat, ded ->
                                    viewModel.addExpense(amount, desc, cat, ded)
                                    viewModel.activeModal = null
                                    Toast.makeText(context, "Expense saved successfully!", Toast.LENGTH_SHORT).show()
                                }
                            )
                            "income" -> AddIncomeDialogContent(
                                onDismiss = { viewModel.activeModal = null },
                                onSave = { amount, client, desc, curr ->
                                    viewModel.addIncome(amount, client, desc, curr)
                                    viewModel.activeModal = null
                                    Toast.makeText(context, "Income logged successfully!", Toast.LENGTH_SHORT).show()
                                }
                            )
                            "mileage" -> AddMileageDialogContent(
                                onDismiss = { viewModel.activeModal = null },
                                onSave = { miles, purpose ->
                                    viewModel.addMileage(miles, purpose)
                                    viewModel.activeModal = null
                                    Toast.makeText(context, "Mileage logged successfully!", Toast.LENGTH_SHORT).show()
                                }
                            )
                            "invoice" -> AddInvoiceDialogContent(
                                onDismiss = { viewModel.activeModal = null },
                                onSave = { client, desc, amount, due ->
                                    viewModel.addInvoice(client, desc, amount, due)
                                    viewModel.activeModal = null
                                    Toast.makeText(context, "Invoice created successfully!", Toast.LENGTH_SHORT).show()
                                }
                            )
                            "sync" -> CloudSyncDialogContent(
                                viewModel = viewModel,
                                onDismiss = { viewModel.activeModal = null }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ======================= HOME SCREEN =======================
@Composable
fun HomeScreen(
    viewModel: FinanceViewModel,
    expenses: List<Expense>,
    incomes: List<Income>,
    invoices: List<Invoice>,
    mileage: List<Mileage>,
    onNavigate: (String) -> Unit
) {
    val totalIncomeThisMonth = incomes.sumOf { it.amount }
    val totalExpensesThisMonth = expenses.sumOf { it.amount }
    val netIncome = totalIncomeThisMonth - totalExpensesThisMonth
    val estimatedTaxSetAside = totalIncomeThisMonth * 0.20 // Suggested 20% rule

    val outstandingInvoicesSum = invoices.filter { it.status == "Overdue" || it.status == "Sent" }.sumOf { it.amount }
    val outstandingCount = invoices.filter { it.status == "Overdue" || it.status == "Sent" }.size
    val totalDeductionsTracked = expenses.filter { it.isDeductible }.sumOf { it.amount }
    val loggedMiles = mileage.sumOf { it.miles }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Header block
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Good morning,", color = FlowTextSecondary, fontSize = 13.sp)
                    val displayUserName = if (viewModel.userFullName.isNotEmpty()) {
                        viewModel.userFullName.split(" ").firstOrNull() ?: viewModel.userFullName
                    } else "Ahmed"
                    Text(text = "$displayUserName 👋", color = FlowText, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                }

                // Avatar display
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(FlowAccent, Color(0xFFB06AFF))))
                        .clickable { viewModel.activeModal = "sync" },
                    contentAlignment = Alignment.Center
                ) {
                    val initials = if (viewModel.userFullName.isNotEmpty()) {
                        viewModel.userFullName.split(" ").map { it.take(1) }.joinToString("").take(2).uppercase()
                    } else "AK"
                    Text(text = initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }

        item {
            // Cloud Sync status ribbon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(FlowDarkBg3)
                    .clickable { viewModel.activeModal = "sync" }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (viewModel.userToken.isNotEmpty()) Icons.Default.Check else Icons.Default.Refresh,
                        contentDescription = "Sync Info",
                        tint = if (viewModel.userToken.isNotEmpty()) FlowGreen else FlowTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (viewModel.userToken.isNotEmpty()) "Cloud Sync Safe" else "Local Storage Only",
                        color = if (viewModel.userToken.isNotEmpty()) FlowGreen else FlowText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (viewModel.userToken.isNotEmpty()) "Connected" else "Tap to Sync Cloud",
                    color = if (viewModel.userToken.isNotEmpty()) FlowGreen.copy(alpha = 0.8f) else FlowAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        item {
            // Balance hero card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1A35)),
                border = BorderStroke(1.dp, FlowAccent.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(text = "Net income logged this month", color = FlowTextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format(Locale.US, "$%,.2f", netIncome),
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = "Income", color = FlowTextSecondary, fontSize = 11.sp)
                            Text(text = String.format(Locale.US, "+$%,.0f", totalIncomeThisMonth), color = FlowGreen, fontWeight = FontWeight.Bold, fontSize = 15.sp, fontFamily = FontFamily.Monospace)
                        }
                        Box(modifier = Modifier.width(1.dp).height(30.dp).background(FlowBorder))
                        Column {
                            Text(text = "Expenses", color = FlowTextSecondary, fontSize = 11.sp)
                            Text(text = String.format(Locale.US, "-$%,.0f", totalExpensesThisMonth), color = FlowRed, fontWeight = FontWeight.Bold, fontSize = 15.sp, fontFamily = FontFamily.Monospace)
                        }
                        Box(modifier = Modifier.width(1.dp).height(30.dp).background(FlowBorder))
                        Column {
                            Text(text = "Tax set aside", color = FlowTextSecondary, fontSize = 11.sp)
                            Text(text = String.format(Locale.US, "$%,.0f", estimatedTaxSetAside), color = FlowAmber, fontWeight = FontWeight.Bold, fontSize = 15.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        item {
            // Tax Warning banner
            Card(
                onClick = { onNavigate("tax") },
                colors = CardDefaults.cardColors(containerColor = FlowAmberBg),
                border = BorderStroke(1.dp, FlowAmber.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "⚡", fontSize = 22.sp)
                    Column(modifier = Modifier.weight(1.0f)) {
                        Text(text = "Q3 tax due in 38 days", color = FlowAmber, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(text = "Estimated $1,625 owed · Tap to review", color = FlowTextSecondary, fontSize = 11.sp)
                    }
                    Icon(imageVector = Icons.Default.KeyboardArrowRight, contentDescription = "Arrow", tint = FlowAmber)
                }
            }
        }

        item {
            // Quick actions chips row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChipIconAction(label = "+ Expense") { viewModel.activeModal = "expense" }
                ChipIconAction(label = "+ Income") { viewModel.activeModal = "income" }
                ChipIconAction(label = "New invoice") { viewModel.activeModal = "invoice" }
                ChipIconAction(label = "Log miles") { viewModel.activeModal = "mileage" }
                ChipIconAction(label = "Ask AI") { onNavigate("ai") }
            }
        }

        item {
            Text(text = "MONTHLY OVERVIEW", fontSize = 11.sp, color = FlowTextMuted, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }

        item {
            // Custom bar chart
            Card(
                colors = CardDefaults.cardColors(containerColor = FlowDarkBg2),
                border = BorderStroke(1.dp, FlowBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            ChartLegendItem(label = "Income", color = FlowGreen)
                            ChartLegendItem(label = "Expenses", color = FlowRed.copy(alpha = 0.7f))
                        }
                        Text(text = "May 2026", color = FlowTextMuted, fontSize = 11.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Simplified simulated weekly bar visual
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        SimpleWeeklyChartBar(label = "W1", incomeHeightPercent = 0.4f, expenseHeightPercent = 0.22f)
                        SimpleWeeklyChartBar(label = "W2", incomeHeightPercent = 0.58f, expenseHeightPercent = 0.32f)
                        SimpleWeeklyChartBar(label = "W3", incomeHeightPercent = 0.44f, expenseHeightPercent = 0.18f)
                        SimpleWeeklyChartBar(label = "W4", incomeHeightPercent = 0.75f, expenseHeightPercent = 0.38f, isActive = true)
                    }
                }
            }
        }

        item {
            // Metric grid layout using custom rows
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.weight(1.0f)) {
                        MetricBlockCard(
                            amount = String.format(Locale.US, "$%,.0f", totalDeductionsTracked),
                            label = "Deductions found",
                            subtext = "↑ ${expenses.size} logged items",
                            accentColor = FlowGreen
                        )
                    }
                    Box(modifier = Modifier.weight(1.0f)) {
                        MetricBlockCard(
                            amount = "$1,625",
                            label = "Q3 tax estimate",
                            subtext = "Due Jul 15",
                            accentColor = FlowAmber
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.weight(1.0f)) {
                        MetricBlockCard(
                            amount = outstandingCount.toString(),
                            label = "Unpaid invoices",
                            subtext = String.format(Locale.US, "$%,.0f outstanding", outstandingInvoicesSum),
                            accentColor = FlowAccent
                        )
                    }
                    Box(modifier = Modifier.weight(1.0f)) {
                        MetricBlockCard(
                            amount = String.format(Locale.US, "%.0f mi", loggedMiles),
                            label = "Miles tracked",
                            subtext = String.format(Locale.US, "≈ $%,.2f deductible", loggedMiles * 0.67),
                            accentColor = FlowBlue
                        )
                    }
                }
            }
        }

        item {
            Text(text = "RECENT TRANSACTIONS", fontSize = 11.sp, color = FlowTextMuted, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }

        // Show recent expenses
        items(expenses.take(4)) { expense ->
            TransactionItemRow(
                emoji = when (expense.category) {
                    "Software & tools" -> "☁️"
                    "Travel" -> "✈️"
                    "Equipment" -> "🖥️"
                    "Meals & entertainment" -> "☕"
                    "Home office" -> "🏠"
                    else -> "💼"
                },
                bgColor = FlowRedBg,
                title = expense.description,
                subtitle = "${expense.category} · Decuctible",
                amountText = String.format(Locale.US, "-$%,.2f", expense.amount),
                amountColor = FlowRed
            )
        }

        if (expenses.isEmpty()) {
            item {
                Text(
                    text = "No recent transactions logged yet.",
                    color = FlowTextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        item {
            // AI insights Tip card
            Card(
                onClick = { onNavigate("ai") },
                colors = CardDefaults.cardColors(containerColor = FlowDarkBg2),
                border = BorderStroke(1.dp, FlowAccent.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "🤖", fontSize = 18.sp)
                        Text(text = "Deduction opportunity found", color = FlowAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Your home internet bill ($85/mo) could qualify as a deduction since you work from home. That's $1,020/year you may be missing. Ask AI for details →",
                        color = FlowTextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun MetricBlockCard(amount: String, label: String, subtext: String, accentColor: Color) {
    Card(
        colors = CardDefaults.cardColors(containerColor = FlowDarkBg2),
        border = BorderStroke(1.dp, FlowBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = amount, color = accentColor, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Spacer(modifier = Modifier.height(3.dp))
            Text(text = label, color = FlowTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = subtext, color = FlowTextMuted, fontSize = 11.sp)
        }
    }
}

@Composable
fun SimpleWeeklyChartBar(label: String, incomeHeightPercent: Float, expenseHeightPercent: Float, isActive: Boolean = false) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.width(36.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight(0.85f)
                .weight(1.0f),
            contentAlignment = Alignment.BottomCenter
        ) {
            Row(
                modifier = Modifier.fillMaxHeight(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Income Pillar
                Box(
                    modifier = Modifier
                        .width(7.dp)
                        .fillMaxHeight(incomeHeightPercent)
                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                        .background(if (isActive) FlowGreen else FlowGreen.copy(alpha = 0.5f))
                )
                // Expense Pillar
                Box(
                    modifier = Modifier
                        .width(7.dp)
                        .fillMaxHeight(expenseHeightPercent)
                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                        .background(FlowRed.copy(alpha = 0.61f))
                )
            }
        }
        Text(
            text = label,
            fontSize = 9.sp,
            color = if (isActive) FlowText else FlowTextMuted,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun ChartLegendItem(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(text = label, color = FlowTextSecondary, fontSize = 11.sp)
    }
}

@Composable
fun ChipIconAction(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .border(1.dp, FlowBorder, RoundedCornerShape(20.dp))
            .background(FlowDarkBg3)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(text = label, color = FlowTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TransactionItemRow(
    emoji: String,
    bgColor: Color,
    title: String,
    subtitle: String,
    amountText: String,
    amountColor: Color,
    onRowClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onRowClick != null) Modifier.clickable(onClick = onRowClick) else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 18.sp)
            }

            Column {
                Text(text = title, color = FlowText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(text = subtitle, color = FlowTextMuted, fontSize = 11.sp)
            }
        }

        Text(
            text = amountText,
            color = amountColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

// ======================= EXPENSES SCREEN =======================
@Composable
fun ExpensesScreen(
    expenses: List<Expense>,
    onScanClick: () -> Unit,
    onDeleteExpense: (Expense) -> Unit
) {
    val totalExpenses = expenses.sumOf { it.amount }
    val deductibleSum = expenses.filter { it.isDeductible }.sumOf { it.amount }

    // Grouping category math
    val categoryTotals = expenses.groupBy { it.category }.mapValues { entry -> entry.value.sumOf { it.amount } }
    val maxCategoryAmount = categoryTotals.values.maxOrNull() ?: 1.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Expenses", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = FlowText)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(15.dp))
                        .background(FlowGreenBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "$%,.2f deductible", deductibleSum),
                        color = FlowGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Card(
                    modifier = Modifier.weight(1.0f),
                    colors = CardDefaults.cardColors(containerColor = FlowDarkBg2),
                    border = BorderStroke(1.dp, FlowBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = String.format(Locale.US, "$%,.2f", totalExpenses), color = FlowRed, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text(text = "Total this month", color = FlowTextMuted, fontSize = 11.sp)
                    }
                }
                Card(
                    modifier = Modifier.weight(1.0f),
                    colors = CardDefaults.cardColors(containerColor = FlowDarkBg2),
                    border = BorderStroke(1.dp, FlowBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = String.format(Locale.US, "$%,.2f", deductibleSum), color = FlowGreen, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text(text = "Deductible amount", color = FlowTextMuted, fontSize = 11.sp)
                    }
                }
            }
        }

        item {
            Text(text = "BY CATEGORY", fontSize = 11.sp, color = FlowTextMuted, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = FlowDarkBg2),
                border = BorderStroke(1.dp, FlowBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    CategoryProgressMetric(label = "Software & tools", amount = categoryTotals["Software & tools"] ?: 0.0, maxAmount = maxCategoryAmount, color = FlowAccent)
                    CategoryProgressMetric(label = "Travel", amount = categoryTotals["Travel"] ?: 0.0, maxAmount = maxCategoryAmount, color = FlowBlue)
                    CategoryProgressMetric(label = "Equipment", amount = categoryTotals["Equipment"] ?: 0.0, maxAmount = maxCategoryAmount, color = FlowAmber)
                    CategoryProgressMetric(label = "Meals & entertainment", amount = categoryTotals["Meals & entertainment"] ?: 0.0, maxAmount = maxCategoryAmount, color = FlowGreen)
                }
            }
        }

        item {
            // Simulated vision scanner CTA
            Card(
                onClick = onScanClick,
                colors = CardDefaults.cardColors(containerColor = Color(0x197C6AFF)),
                border = BorderStroke(1.dp, FlowAccent.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "📷", fontSize = 32.sp)
                    Column {
                        Text(text = "Scan a receipt with AI", color = FlowText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(text = "Gemini Vision auto-fills amount, vendor, and tax category on upload", color = FlowTextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            Text(text = "ALL EXPENSES", fontSize = 11.sp, color = FlowTextMuted, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }

        if (expenses.isEmpty()) {
            item {
                Text(
                    text = "No expenses logged yet.",
                    color = FlowTextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        items(expenses) { expense ->
            Card(
                colors = CardDefaults.cardColors(containerColor = FlowDarkBg2),
                border = BorderStroke(1.dp, FlowBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1.0f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(FlowRedBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (expense.category) {
                                    "Software & tools" -> "☁️"
                                    "Travel" -> "✈️"
                                    "Equipment" -> "🖥️"
                                    "Meals & entertainment" -> "☕"
                                    "Home office" -> "🏠"
                                    else -> "💼"
                                },
                                fontSize = 16.sp
                            )
                        }

                        Column {
                            Text(text = expense.description, color = FlowText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text(
                                text = "${expense.category} · ${if (expense.isDeductible) "100% Tax Deductible" else "Non-Deductible"}",
                                color = if (expense.isDeductible) FlowGreen else FlowTextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "-$%,.2f", expense.amount),
                            color = FlowRed,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        IconButton(onClick = { onDeleteExpense(expense) }) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = FlowTextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
fun CategoryProgressMetric(label: String, amount: Double, maxAmount: Double, color: Color) {
    val progress = if (maxAmount > 0.0) (amount / maxAmount).toFloat().coerceIn(0.0f, 1.0f) else 0.0f
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = FlowText, fontSize = 12.sp)
            Text(text = String.format(Locale.US, "$%,.0f", amount), color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(FlowDarkBg4)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

// ======================= INVOICES SCREEN =======================
@Composable
fun InvoicesScreen(
    invoices: List<Invoice>,
    onNewInvoiceClick: () -> Unit,
    onSendReminder: (String) -> Unit
) {
    val totalPaid = invoices.filter { it.status == "Paid" }.sumOf { it.amount }
    val totalOutstanding = invoices.filter { it.status == "Sent" || it.status == "Overdue" }.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Invoices", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = FlowText)
                Button(
                    onClick = onNewInvoiceClick,
                    colors = ButtonDefaults.buttonColors(containerColor = FlowAccent),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(text = "+ New", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Card(
                    modifier = Modifier.weight(1.0f),
                    colors = CardDefaults.cardColors(containerColor = FlowDarkBg2),
                    border = BorderStroke(1.dp, FlowBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = String.format(Locale.US, "$%,.2f", totalPaid), color = FlowGreen, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text(text = "Paid this month", color = FlowTextMuted, fontSize = 11.sp)
                    }
                }
                Card(
                    modifier = Modifier.weight(1.0f),
                    colors = CardDefaults.cardColors(containerColor = FlowDarkBg2),
                    border = BorderStroke(1.dp, FlowBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = String.format(Locale.US, "$%,.2f", totalOutstanding), color = FlowRed, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text(text = "Outstanding", color = FlowTextMuted, fontSize = 11.sp)
                    }
                }
            }
        }

        item {
            Text(text = "RECENT INVOICES", fontSize = 11.sp, color = FlowTextMuted, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }

        if (invoices.isEmpty()) {
            item {
                Text(
                    text = "No invoices created yet.",
                    color = FlowTextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        items(invoices) { invoice ->
            Card(
                colors = CardDefaults.cardColors(containerColor = FlowDarkBg2),
                border = BorderStroke(1.dp, FlowBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (invoice.status) {
                                            "Paid" -> Color(0xFF1E6C51)
                                            "Overdue" -> Color(0xFF6C3E1B)
                                            "Sent" -> Color(0xFF1B4E6C)
                                            else -> FlowDarkBg4
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (invoice.clientName.length >= 2) invoice.clientName.take(2).uppercase() else "C",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }

                            Column {
                                Text(text = invoice.clientName, color = FlowText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(text = "Due date: ${invoice.dueDate}", color = FlowTextMuted, fontSize = 11.sp)
                            }
                        }

                        // Badge representation
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when (invoice.status) {
                                        "Paid" -> FlowGreenBg
                                        "Overdue" -> FlowRedBg
                                        "Sent" -> FlowBlueBg
                                        else -> FlowDarkBg3
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = invoice.status,
                                color = when (invoice.status) {
                                    "Paid" -> FlowGreen
                                    "Overdue" -> FlowRed
                                    "Sent" -> FlowBlue
                                    else -> FlowTextSecondary
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(text = invoice.serviceDescription, color = FlowTextSecondary, fontSize = 12.sp)
                        Text(
                            text = String.format(Locale.US, "$%,.2f", invoice.amount),
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // For Overdue, display simple actions inline
                    if (invoice.status == "Overdue") {
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(FlowBorder)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = "Overdue by 7 days · Send reminder?", color = FlowRed, fontSize = 11.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { onSendReminder(invoice.clientName) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FlowText),
                            border = BorderStroke(1.dp, FlowBorder),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(36.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(imageVector = Icons.Default.Email, contentDescription = "Mail", modifier = Modifier.size(14.dp))
                                Text(text = "📧 Send automatic email reminder", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ======================= TAX CENTER SCREEN =======================
@Composable
fun TaxScreen(
    expenses: List<Expense>,
    incomes: List<Income>,
    onExportPdf: () -> Unit
) {
    val totalIncome = incomes.sumOf { it.amount }
    val totalDeductions = expenses.filter { it.isDeductible }.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Tax Center", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = FlowText)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(FlowAmberBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(text = "Q3 due soon", color = FlowAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            // Visual Circular Ring Progress Center
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(150.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Draw arcs
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Background track
                        drawCircle(color = FlowDarkBg3, radius = size.minDimension / 2.3f, style = Stroke(width = 30f))

                        // Active track for estimate tax
                        drawArc(
                            color = FlowAmber,
                            startAngle = -90f,
                            sweepAngle = 180f,
                            useCenter = false,
                            style = Stroke(width = 30f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        )

                        // Outer thin detail
                        drawArc(
                            color = FlowAccent,
                            startAngle = 90f,
                            sweepAngle = 110f,
                            useCenter = false,
                            style = Stroke(width = 30f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "effective rate", color = FlowTextMuted, fontSize = 11.sp)
                        Text(text = "25%", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ChartLegendItem(label = "Self-employment", color = FlowAmber)
                    ChartLegendItem(label = "Income tax", color = FlowAccent)
                }
            }
        }

        item {
            Text(text = "QUARTERLY ESTIMATED PAYMENTS 2026", fontSize = 11.sp, color = FlowTextMuted, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = FlowDarkBg2),
                border = BorderStroke(1.dp, FlowBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    QuarterlyPaymentRow(quarterName = "Q1 — Apr 15", desc = "Jan–Mar income", amount = "$1,420", isPaid = true, isPaidColor = FlowGreen, buttonText = "Paid")
                    HorizontalDivider(color = FlowBorder, thickness = 1.dp, modifier = Modifier.padding(vertical = 12.dp))
                    QuarterlyPaymentRow(quarterName = "Q2 — Jun 15", desc = "Apr–May income", amount = "$1,310", isPaid = true, isPaidColor = FlowGreen, buttonText = "Paid")
                    HorizontalDivider(color = FlowBorder, thickness = 1.dp, modifier = Modifier.padding(vertical = 12.dp))
                    QuarterlyPaymentRow(quarterName = "Q3 — Jul 15", desc = "Jun income so far", amount = "$1,625", isPaid = false, isPaidColor = FlowAmber, buttonText = "38 days remaining")
                    HorizontalDivider(color = FlowBorder, thickness = 1.dp, modifier = Modifier.padding(vertical = 12.dp))
                    QuarterlyPaymentRow(quarterName = "Q4 — Sep 15", desc = "Jul–Sep income", amount = "TBD", isPaid = false, isPaidColor = FlowTextMuted, buttonText = "TBD")
                }
            }
        }

        item {
            Text(text = "TOP DEDUCTIONS ESTIMATE", fontSize = 11.sp, color = FlowTextMuted, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = FlowDarkBg2),
                border = BorderStroke(1.dp, FlowBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    DeductionCategoryHighlight(emoji = "🖥️", title = "Home office", description = "Regular & exclusive workspace", estimateValue = "$2,400")
                    HorizontalDivider(color = FlowBorder, thickness = 1.dp, modifier = Modifier.padding(vertical = 10.dp))
                    DeductionCategoryHighlight(emoji = "💻", title = "Equipment & hardware", description = "MacBook, monitors, peripherals", estimateValue = "$1,460")
                    HorizontalDivider(color = FlowBorder, thickness = 1.dp, modifier = Modifier.padding(vertical = 10.dp))
                    DeductionCategoryHighlight(emoji = "☁️", title = "Software subscriptions", description = "AWS, Adobe, Figma, Github", estimateValue = "$548")
                    HorizontalDivider(color = FlowBorder, thickness = 1.dp, modifier = Modifier.padding(vertical = 10.dp))
                    DeductionCategoryHighlight(emoji = "✈️", title = "Business travel", description = "Flights, Lahore taxi, lodging", estimateValue = "$340")
                }
            }
        }

        item {
            Button(
                onClick = onExportPdf,
                colors = ButtonDefaults.buttonColors(containerColor = FlowAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Text(text = "📄 Export complete tax report PDF", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun QuarterlyPaymentRow(quarterName: String, desc: String, amount: String, isPaid: Boolean, isPaidColor: Color, buttonText: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(isPaidColor)
            )
            Column {
                Text(text = quarterName, color = FlowText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(text = desc, color = FlowTextMuted, fontSize = 11.sp)
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(text = amount, color = isPaidColor, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(isPaidColor.copy(alpha = 0.15f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(text = buttonText, color = isPaidColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun DeductionCategoryHighlight(emoji: String, title: String, description: String, estimateValue: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1.0f)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(FlowBlueBg),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 16.sp)
            }
            Column {
                Text(text = title, color = FlowText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(text = description, color = FlowTextMuted, fontSize = 11.sp)
            }
        }
        Text(text = estimateValue, color = FlowGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
    }
}

// ======================= AI CHAT SCREEN =======================
@Composable
fun AiChatScreen(viewModel: FinanceViewModel) {
    val context = LocalContext.current
    var apiKeyInput by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Key warning following mandate
    val apkKeyWarning = """
        Security Warning: I have included your API keys in the generated APK file for this prototype. Please be aware that Android APKs can be easily decompiled, and these keys can be extracted by anyone who has access to the file. Do not share this APK file publicly or with unauthorized individuals to prevent potential misuse.
    """.trimIndent()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlowDarkBg)
    ) {
        // Chat Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(FlowDarkBg2)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(FlowAccent, Color(0xFFB06AFF)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "🤖", fontSize = 18.sp)
                }
                Column {
                    Text(text = "FlowTax AI", color = FlowText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(text = "● Powered by Gemini", color = FlowGreen, fontSize = 11.sp)
                }
            }

            if (viewModel.isChatViewVisible) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(FlowGreenBg)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (viewModel.isDemoMode) "Demo Sandbox" else "API Active",
                        color = FlowGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        HorizontalDivider(color = FlowBorder, thickness = 1.dp)

        if (!viewModel.isChatViewVisible) {
            // API Setup block
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = FlowDarkBg2),
                    border = BorderStroke(1.dp, FlowAccent.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "🔑 Connect Google AI Studio", color = FlowText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "Enter your Gemini API key to enable local AI tax advice. Get a free key at aistudio.google.com", color = FlowTextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text(text = "Gemini API Key", color = FlowTextSecondary) },
                    placeholder = { Text(text = "AIzaSy...", color = FlowTextMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = FlowText,
                        unfocusedTextColor = FlowText,
                        focusedBorderColor = FlowAccent,
                        unfocusedBorderColor = FlowBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                Button(
                    onClick = {
                        val connected = viewModel.connectApiKey(apiKeyInput)
                        if (!connected) {
                            Toast.makeText(context, "Please enter a valid key starting with AIza", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "API Key Connected!", Toast.LENGTH_SHORT).show()
                            // Toast the mandate warning to be strictly secure
                            Toast.makeText(context, apkKeyWarning, Toast.LENGTH_LONG).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FlowAccent),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(text = "Connect AI Assistant", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                TextButton(onClick = { viewModel.enableDemoMode() }) {
                    Text(text = "Continue with Demo Mode (No API key needed)", color = FlowTextSecondary, fontSize = 12.sp)
                }
            }
        } else {
            // Chat messages viewport
            var messageInputText by remember { mutableStateOf("") }

            Column(modifier = Modifier.weight(1.0f)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1.0f)
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "AI context loaded: Ahmed's May 2026 logs",
                            color = FlowTextMuted,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            textAlign = TextAlign.Center
                        )
                    }

                    item {
                        UserBubbleCard(
                            isUser = false,
                            text = "Hey Ahmed! I have your financial context loaded. You've earned $6,500 this month with $5,600 in deductions tracked. Your Q3 tax is estimated at $1,625 due Jul 15.\n\nWhat can I help you with today? 💡"
                        )
                    }

                    items(viewModel.chatMessages) { chatMsg ->
                        UserBubbleCard(isUser = chatMsg.isUser, text = chatMsg.text)
                    }

                    if (viewModel.isAiTyping) {
                        item {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
                                    .background(FlowDarkBg3)
                                    .padding(14.dp)
                                    .width(60.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TypingIndicatorDot(delayMs = 0)
                                TypingIndicatorDot(delayMs = 200)
                                TypingIndicatorDot(delayMs = 400)
                            }
                        }
                    }
                }

                // Quick chips guides helper
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChipIconAction(label = "Can I deduct my home internet?") {
                        messageInputText = "Can I deduct my home internet?"
                        viewModel.sendChatMessage(messageInputText)
                        messageInputText = ""
                        scope.launch { delay(200); listState.animateScrollToItem(listState.layoutInfo.totalItemsCount) }
                    }
                    ChipIconAction(label = "How do I reduce my Q3 tax bill?") {
                        messageInputText = "How do I reduce my Q3 tax bill?"
                        viewModel.sendChatMessage(messageInputText)
                        messageInputText = ""
                        scope.launch { delay(200); listState.animateScrollToItem(listState.layoutInfo.totalItemsCount) }
                    }
                    ChipIconAction(label = "What expenses am I missing?") {
                        messageInputText = "What expenses am I missing?"
                        viewModel.sendChatMessage(messageInputText)
                        messageInputText = ""
                        scope.launch { delay(200); listState.animateScrollToItem(listState.layoutInfo.totalItemsCount) }
                    }
                }

                // Chat Input box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .navigationBarsPadding(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = messageInputText,
                        onValueChange = { messageInputText = it },
                        placeholder = { Text(text = "Ask anything about your taxes...", color = FlowTextMuted, fontSize = 13.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = FlowText,
                            unfocusedTextColor = FlowText,
                            focusedBorderColor = FlowAccent,
                            unfocusedBorderColor = FlowBorder
                        ),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.weight(1.0f),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (messageInputText.trim().isNotEmpty()) {
                                viewModel.sendChatMessage(messageInputText)
                                focusManager.clearFocus()
                                messageInputText = ""
                                scope.launch { delay(200); listState.animateScrollToItem(listState.layoutInfo.totalItemsCount) }
                            }
                        })
                    )

                    IconButton(
                        onClick = {
                            if (messageInputText.trim().isNotEmpty()) {
                                viewModel.sendChatMessage(messageInputText)
                                focusManager.clearFocus()
                                messageInputText = ""
                                scope.launch { delay(200); listState.animateScrollToItem(listState.layoutInfo.totalItemsCount) }
                            }
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(FlowAccent)
                    ) {
                        Icon(imageVector = Icons.Default.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun UserBubbleCard(isUser: Boolean, text: String) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) FlowAccent else FlowDarkBg3
            ),
            shape = if (isUser) {
                RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
            } else {
                RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
            },
            modifier = Modifier.fillMaxWidth(0.85f),
            border = if (isUser) null else BorderStroke(1.dp, FlowBorder)
        ) {
            Text(
                text = text,
                color = Color.White,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
fun TypingIndicatorDot(delayMs: Int) {
    val infiniteTransition = rememberInfiniteTransition(label = "dots")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, delayMillis = delayMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(FlowTextSecondary.copy(alpha = alpha))
    )
}

// ======================= MODAL BOTTOM DIALOG CHIPS =======================
@Composable
fun AddExpenseDialogContent(
    onDismiss: () -> Unit,
    onSave: (Double, String, String, Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Software & tools") }
    var isDeductible by remember { mutableStateOf(true) }

    var isScanning by remember { mutableStateOf(false) }
    var showScanBadge by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Add expense", color = FlowText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onDismiss) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = FlowTextSecondary)
            }
        }

        // Receipt scan sim triggers
        Card(
            onClick = {
                isScanning = true
                scope.launch {
                    delay(1500)
                    amount = "59.99"
                    description = "Adobe Creative Cloud"
                    category = "Software & tools"
                    isDeductible = true
                    isScanning = false
                    showScanBadge = true
                }
            },
            colors = CardDefaults.cardColors(containerColor = Color(0x197C6AFF)),
            border = BorderStroke(1.dp, FlowAccent.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isScanning) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = FlowAccent, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = "AI extracting details...", color = FlowAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                } else {
                    Text(text = "📷", fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Scan receipt with AI", color = FlowAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        DialogInputField(
            value = amount,
            onValueChange = { amount = it },
            label = "Amount",
            placeholder = "0.00",
            keyboardType = KeyboardType.Number
        )

        DialogInputField(
            value = description,
            onValueChange = { description = it },
            label = "Description",
            placeholder = "e.g. Adobe subscription"
        )

        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = "Category", color = FlowTextSecondary, fontSize = 12.sp)
                if (showScanBadge) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(FlowAccent.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(text = "AI auto-filled", color = FlowAccent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            // Basic dropdown options mimicking styled rows
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Software & tools", "Equipment", "Travel", "Meals & entertainment", "Home office").forEach { cat ->
                    val isSelected = category == cat
                    Box(
                        modifier = Modifier
                            .border(1.dp, if (isSelected) FlowAccent else FlowBorder, RoundedCornerShape(10.dp))
                            .background(if (isSelected) FlowAccent.copy(alpha = 0.12f) else FlowDarkBg3)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { category = cat }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(text = cat, fontSize = 11.sp, color = if (isSelected) FlowAccent else FlowTextSecondary)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Mark as tax deductible", color = FlowText, fontSize = 13.sp)
            Switch(
                checked = isDeductible,
                onCheckedChange = { isDeductible = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = FlowAccent,
                    uncheckedTrackColor = FlowDarkBg4
                )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.weight(1.0f)) {
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0 && description.isNotEmpty()) {
                            onSave(amt, description, category, isDeductible)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FlowAccent),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Save expense", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(modifier = Modifier.weight(1.0f)) {
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, FlowBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Cancel", color = FlowTextSecondary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun AddIncomeDialogContent(
    onDismiss: () -> Unit,
    onSave: (Double, String, String, String) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var clientName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("USD") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Log income", color = FlowText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onDismiss) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = FlowTextSecondary)
            }
        }

        DialogInputField(
            value = amount,
            onValueChange = { amount = it },
            label = "Amount",
            placeholder = "0.00",
            keyboardType = KeyboardType.Number
        )

        DialogInputField(
            value = clientName,
            onValueChange = { clientName = it },
            label = "Client name",
            placeholder = "e.g. Malik Co."
        )

        DialogInputField(
            value = description,
            onValueChange = { description = it },
            label = "Description",
            placeholder = "e.g. Design consulting"
        )

        Column {
            Text(text = "Currency", color = FlowTextSecondary, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("USD", "PKR", "GBP", "EUR").forEach { curr ->
                    val isSelected = currency == curr
                    Box(
                        modifier = Modifier
                            .border(1.dp, if (isSelected) FlowAccent else FlowBorder, RoundedCornerShape(10.dp))
                            .background(if (isSelected) FlowAccent.copy(alpha = 0.12f) else FlowDarkBg3)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { currency = curr }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(text = curr, fontSize = 12.sp, color = if (isSelected) FlowAccent else FlowTextSecondary)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.weight(1.0f)) {
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0 && clientName.isNotEmpty()) {
                            onSave(amt, clientName, description, currency)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FlowAccent),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Save income", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(modifier = Modifier.weight(1.0f)) {
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, FlowBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Cancel", color = FlowTextSecondary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun AddMileageDialogContent(
    onDismiss: () -> Unit,
    onSave: (Double, String) -> Unit
) {
    var miles by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }

    val computedValue = (miles.toDoubleOrNull() ?: 0.0) * 0.67

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Log mileage", color = FlowText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onDismiss) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = FlowTextSecondary)
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = FlowDarkBg3),
            border = BorderStroke(1.dp, FlowBorder)
        ) {
            Text(
                text = "IRS rate 2026: \$0.67/mile for business travel",
                color = FlowTextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(10.dp),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium
            )
        }

        DialogInputField(
            value = miles,
            onValueChange = { miles = it },
            label = "Miles driven",
            placeholder = "0",
            keyboardType = KeyboardType.Number
        )

        DialogInputField(
            value = purpose,
            onValueChange = { purpose = it },
            label = "Purpose",
            placeholder = "e.g. Client meeting in Lahore"
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = FlowDarkBg3),
            border = BorderStroke(1.dp, FlowBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(text = "Deduction value", color = FlowTextSecondary, fontSize = 12.sp)
                Text(
                    text = String.format(Locale.US, "$%,.2f", computedValue),
                    color = FlowGreen,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.weight(1.0f)) {
                Button(
                    onClick = {
                        val m = miles.toDoubleOrNull() ?: 0.0
                        if (m > 0.0 && purpose.isNotEmpty()) {
                            onSave(m, purpose)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FlowAccent),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Save mileage", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(modifier = Modifier.weight(1.0f)) {
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, FlowBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Cancel", color = FlowTextSecondary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun AddInvoiceDialogContent(
    onDismiss: () -> Unit,
    onSave: (String, String, Double, String) -> Unit
) {
    var client by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "New invoice", color = FlowText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onDismiss) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = FlowTextSecondary)
            }
        }

        DialogInputField(
            value = client,
            onValueChange = { client = it },
            label = "Client name",
            placeholder = "Client"
        )

        DialogInputField(
            value = desc,
            onValueChange = { desc = it },
            label = "Service description",
            placeholder = "e.g. Web development - May"
        )

        DialogInputField(
            value = amount,
            onValueChange = { amount = it },
            label = "Amount",
            placeholder = "0.00",
            keyboardType = KeyboardType.Number
        )

        DialogInputField(
            value = dueDate,
            onValueChange = { dueDate = it },
            label = "Due date",
            placeholder = "2026-06-30"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.weight(1.0f)) {
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        val dueStr = dueDate.ifEmpty { "2026-06-30" }
                        if (amt > 0.0 && client.isNotEmpty() && desc.isNotEmpty()) {
                            onSave(client, desc, amt, dueStr)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FlowAccent),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Create invoice", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(modifier = Modifier.weight(1.0f)) {
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, FlowBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Cancel", color = FlowTextSecondary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun DialogInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Column {
        Text(text = label, color = FlowTextSecondary, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(text = placeholder, color = FlowTextMuted, fontSize = 14.sp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = FlowText,
                unfocusedTextColor = FlowText,
                focusedBorderColor = FlowAccent,
                unfocusedBorderColor = FlowBorder,
                focusedContainerColor = FlowDarkBg3,
                unfocusedContainerColor = FlowDarkBg3
            ),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            singleLine = true
        )
    }
}

// ======================= BOTTOM NAVIGATION =======================
@Composable
fun BottomNavigationBar(
    currentScreen: String,
    onScreenSelected: (String) -> Unit
) {
    Column {
        HorizontalDivider(color = FlowBorder, thickness = 1.dp)
        NavigationBar(
            containerColor = FlowDarkBg2,
            modifier = Modifier.navigationBarsPadding(),
            tonalElevation = 8.dp
        ) {
        NavigationBarItem(
            selected = currentScreen == "home",
            onClick = { onScreenSelected("home") },
            icon = { Icon(imageVector = Icons.Default.Home, contentDescription = "Home") },
            label = { Text("Home", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = FlowAccent,
                unselectedIconColor = FlowTextMuted,
                selectedTextColor = FlowAccent,
                unselectedTextColor = FlowTextMuted,
                indicatorColor = FlowAccent.copy(alpha = 0.1f)
            )
        )
        NavigationBarItem(
            selected = currentScreen == "expenses",
            onClick = { onScreenSelected("expenses") },
            icon = { Icon(imageVector = Icons.Default.List, contentDescription = "Expenses") },
            label = { Text("Expenses", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = FlowAccent,
                unselectedIconColor = FlowTextMuted,
                selectedTextColor = FlowAccent,
                unselectedTextColor = FlowTextMuted,
                indicatorColor = FlowAccent.copy(alpha = 0.1f)
            )
        )
        NavigationBarItem(
            selected = currentScreen == "invoice",
            onClick = { onScreenSelected("invoice") },
            icon = { Icon(imageVector = Icons.Default.Email, contentDescription = "Invoices") },
            label = { Text("Invoices", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = FlowAccent,
                unselectedIconColor = FlowTextMuted,
                selectedTextColor = FlowAccent,
                unselectedTextColor = FlowTextMuted,
                indicatorColor = FlowAccent.copy(alpha = 0.1f)
            )
        )
        NavigationBarItem(
            selected = currentScreen == "tax",
            onClick = { onScreenSelected("tax") },
            icon = { Icon(imageVector = Icons.Default.Info, contentDescription = "Tax") },
            label = { Text("Tax Center", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = FlowAccent,
                unselectedIconColor = FlowTextMuted,
                selectedTextColor = FlowAccent,
                unselectedTextColor = FlowTextMuted,
                indicatorColor = FlowAccent.copy(alpha = 0.1f)
            )
        )
        NavigationBarItem(
            selected = currentScreen == "ai",
            onClick = { onScreenSelected("ai") },
            icon = { Icon(imageVector = Icons.Default.Star, contentDescription = "AI") },
            label = { Text("AI Chat", fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = FlowAccent,
                unselectedIconColor = FlowTextMuted,
                selectedTextColor = FlowAccent,
                unselectedTextColor = FlowTextMuted,
                indicatorColor = FlowAccent.copy(alpha = 0.1f)
            )
        )
    }
}
}

@Composable
fun CloudSyncDialogContent(
    viewModel: FinanceViewModel,
    onDismiss: () -> Unit
) {
    var isLoginTab by remember { mutableStateOf(true) }
    var email by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showServerConfig by remember { mutableStateOf(false) }
    var customUrl by remember { mutableStateOf(viewModel.backendBaseUrl) }
    var errorMessage by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Title block
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (viewModel.userToken.isNotEmpty()) Icons.Default.Check else Icons.Default.Refresh,
                    contentDescription = "Cloud",
                    tint = if (viewModel.userToken.isNotEmpty()) FlowGreen else FlowAccent,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "FlowTax Cloud",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = FlowTextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (viewModel.userToken.isNotEmpty()) {
            // Already Logged In / Connected Screen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(FlowAccent.copy(alpha = 0.08f))
                    .padding(16.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(FlowAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = viewModel.userFullName.take(2).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = viewModel.userFullName,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = viewModel.userEmail,
                                color = FlowTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = FlowBorder)
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Text(
                        text = "Sync Status",
                        color = FlowTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = viewModel.syncStatusMessage,
                        color = if (viewModel.syncStatusMessage.contains("Synced")) FlowGreen else FlowText,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Sync Settings & Selection
            Text(
                text = "SYNCHRONIZATION MODE",
                color = FlowTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Option 1: Merge Local & Remote
            SyncModeOption(
                title = "Merge Data (Recommended)",
                description = "Combines cloud data with your local entries, aligning records dynamically using database IDs.",
                selected = viewModel.selectedSyncMode == "merge",
                onClick = { viewModel.saveSyncMode("merge") }
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Option 2: Overwrite Local with Remote
            SyncModeOption(
                title = "Overwrite Local Database",
                description = "Replaces local reports with the latest cloud entries. Warning: Unsaved offline items will be removed.",
                selected = viewModel.selectedSyncMode == "overwrite_local",
                onClick = { viewModel.saveSyncMode("overwrite_local") }
            )

            Spacer(modifier = Modifier.height(24.dp))

            if (viewModel.isSyncing) {
                CircularProgressIndicator(color = FlowAccent, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text("Syncing ledger streams...", color = FlowTextSecondary, fontSize = 12.sp)
            } else {
                Button(
                    onClick = {
                        viewModel.syncNow { success, msg ->
                            if (success) {
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Sync Failed: $msg", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FlowAccent),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "Sync Now")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sync with Cloud", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { viewModel.logoutBackend() },
                    border = BorderStroke(1.dp, FlowRed.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FlowRed),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Sign Out", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            // Log In / Register Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(FlowDarkBg3)
                    .padding(4.dp)
            ) {
                TabSelectorButton(
                    label = "Log In",
                    selected = isLoginTab,
                    modifier = Modifier.weight(1f),
                    onClick = { isLoginTab = true; errorMessage = ""; successMessage = "" }
                )
                TabSelectorButton(
                    label = "Register",
                    selected = !isLoginTab,
                    modifier = Modifier.weight(1f),
                    onClick = { isLoginTab = false; errorMessage = ""; successMessage = "" }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (errorMessage.isNotEmpty()) {
                Text(
                    text = errorMessage,
                    color = FlowRed,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            if (successMessage.isNotEmpty()) {
                Text(
                    text = successMessage,
                    color = FlowGreen,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            // Input Fields
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FlowAccent,
                    unfocusedBorderColor = FlowBorder,
                    focusedLabelColor = FlowAccent,
                    unfocusedLabelColor = FlowTextSecondary,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            if (!isLoginTab) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Your Full Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FlowAccent,
                        unfocusedBorderColor = FlowBorder,
                        focusedLabelColor = FlowAccent,
                        unfocusedLabelColor = FlowTextSecondary,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FlowAccent,
                    unfocusedBorderColor = FlowBorder,
                    focusedLabelColor = FlowAccent,
                    unfocusedLabelColor = FlowTextSecondary,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Expandable Server Host Details
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showServerConfig = !showServerConfig }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "ADVANCED SERVER HOST CONFIG",
                    fontSize = 11.sp,
                    color = FlowAccent,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Expand",
                    tint = FlowAccent,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer(rotationZ = if (showServerConfig) 180f else 0f)
                )
            }

            if (showServerConfig) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = customUrl,
                    onValueChange = { 
                        customUrl = it
                        viewModel.saveBackendUrl(it)
                    },
                    label = { Text("Cloud Sync Base URL") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FlowAccent,
                        unfocusedBorderColor = FlowBorder,
                        focusedLabelColor = FlowAccent,
                        unfocusedLabelColor = FlowTextSecondary,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    placeholder = { Text("https://api.flowtax.app") }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Keep defaults or supply a self-hosted custom server endpoint.",
                    color = FlowTextSecondary,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (viewModel.isSyncing) {
                CircularProgressIndicator(color = FlowAccent, modifier = Modifier.size(24.dp))
            } else {
                Button(
                    onClick = {
                        errorMessage = ""
                        successMessage = ""
                        if (email.trim().isEmpty() || password.trim().isEmpty()) {
                            errorMessage = "Please fill in all fields"
                            return@Button
                        }
                        if (isLoginTab) {
                            viewModel.loginToBackend(email.trim(), password) { success, msg ->
                                if (success) {
                                    successMessage = "Authorized! Sync active."
                                    Toast.makeText(context, "Log in completed", Toast.LENGTH_SHORT).show()
                                } else {
                                    errorMessage = msg
                                }
                            }
                        } else {
                            if (fullName.trim().isEmpty()) {
                                errorMessage = "Please enter your full name"
                                return@Button
                            }
                            viewModel.registerAtBackend(email.trim(), fullName.trim(), password) { success, msg ->
                                if (success) {
                                    successMessage = "Account registered!"
                                    Toast.makeText(context, "Welcome to FlowTax Cloud!", Toast.LENGTH_SHORT).show()
                                } else {
                                    errorMessage = msg
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FlowAccent),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (isLoginTab) "Connect Account" else "Register & Connect",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun TabSelectorButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) FlowAccent else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else FlowTextSecondary,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

@Composable
fun SyncModeOption(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) FlowAccent.copy(alpha = 0.05f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) FlowAccent else FlowBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = FlowAccent, unselectedColor = FlowTextSecondary)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (selected) Color.White else FlowText,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                color = FlowTextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}
