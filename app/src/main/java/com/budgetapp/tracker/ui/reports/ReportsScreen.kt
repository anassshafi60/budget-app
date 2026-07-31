package com.budgetapp.tracker.ui.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.budgetapp.tracker.BudgetApp
import com.budgetapp.tracker.data.dao.CategoryTotal
import com.budgetapp.tracker.data.repository.MonthlyReport
import com.budgetapp.tracker.data.repository.WeeklyReport
import com.budgetapp.tracker.data.repository.YearlyReport
import com.budgetapp.tracker.ui.components.SimpleBarChart
import com.budgetapp.tracker.viewmodel.ReportTab
import com.budgetapp.tracker.viewmodel.ReportsViewModel
import com.budgetapp.tracker.viewmodel.ReportsViewModelFactory
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as BudgetApp
    val viewModel: ReportsViewModel = viewModel(
        factory = ReportsViewModelFactory(app.repository)
    )
    val uiState by viewModel.uiState.collectAsState()
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Reports") })

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReportTab.entries.forEach { tab ->
                FilterChip(
                    selected = uiState.selectedTab == tab,
                    onClick = { viewModel.selectTab(tab) },
                    label = {
                        Text(
                            when (tab) {
                                ReportTab.WEEKLY -> "Weekly"
                                ReportTab.MONTHLY -> "Monthly"
                                ReportTab.YEARLY -> "Yearly"
                            }
                        )
                    }
                )
            }
        }

        if (uiState.isLoading) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (uiState.selectedTab) {
                    ReportTab.WEEKLY -> uiState.weekly?.let {
                        WeeklyReportContent(it, formatter)
                    }
                    ReportTab.MONTHLY -> uiState.monthly?.let {
                        MonthlyReportContent(it, formatter)
                    }
                    ReportTab.YEARLY -> uiState.yearly?.let {
                        YearlyReportContent(it, formatter)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyReportContent(report: WeeklyReport, formatter: NumberFormat) {
    StatCard(
        title = "This Week",
        value = "Rs. ${formatter.format(report.thisWeek)}"
    )
    StatCard(
        title = "Previous Week",
        value = "Rs. ${formatter.format(report.previousWeek)}"
    )
    ChangeCard(report.changePercent)

    ChartSection(
        labels = listOf("Prev Week", "This Week"),
        values = listOf(report.previousWeek, report.thisWeek)
    )
}

@Composable
private fun MonthlyReportContent(report: MonthlyReport, formatter: NumberFormat) {
    StatCard(
        title = "This Month",
        value = "Rs. ${formatter.format(report.thisMonth)}"
    )
    StatCard(
        title = "Previous Month",
        value = "Rs. ${formatter.format(report.previousMonth)}"
    )
    ChangeCard(report.changePercent)

    Text("By Category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    CategoryList(report.byCategory, formatter)

    if (report.byCategory.isNotEmpty()) {
        ChartSection(
            labels = report.byCategory.map { it.category.take(8) },
            values = report.byCategory.map { it.total }
        )
    }
}

@Composable
private fun YearlyReportContent(report: YearlyReport, formatter: NumberFormat) {
    StatCard(
        title = "Year to Date",
        value = "Rs. ${formatter.format(report.yearTotal)}"
    )

    Text("Monthly Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    if (report.monthlyBreakdown.isNotEmpty()) {
        ChartSection(
            labels = report.monthlyBreakdown.map { it.month.takeLast(2) },
            values = report.monthlyBreakdown.map { it.total }
        )
    }

    Text("Top Categories", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    CategoryList(report.topCategories, formatter)
}

@Composable
private fun StatCard(title: String, value: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ChangeCard(changePercent: Double) {
    val sign = if (changePercent >= 0) "+" else ""
    val color = if (changePercent >= 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Change: $sign${"%.1f".format(changePercent)}%",
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.titleMedium,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun CategoryList(categories: List<CategoryTotal>, formatter: NumberFormat) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        categories.forEach { item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(item.category)
                Text("Rs. ${formatter.format(item.total)}", fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun ChartSection(labels: List<String>, values: List<Double>) {
    if (values.isEmpty() || values.all { it == 0.0 }) {
        Text("No data to chart", color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }

    SimpleBarChart(values = values)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        labels.forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
