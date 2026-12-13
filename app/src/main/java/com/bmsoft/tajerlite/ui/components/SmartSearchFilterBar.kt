package com.bmsoft.tajerlite.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class FilterPeriod { DAILY, MONTHLY, ALL, YEARLY }
enum class SortCriterion { DATE, AMOUNT, NAME }

data class SmartFilterState(
    val query: String = "",
    val period: FilterPeriod = FilterPeriod.ALL,
    val sortBy: SortCriterion = SortCriterion.DATE,
    val ascending: Boolean = false,
    val filterByCurrency: Boolean = false,
    val selectedCurrency: String = "ريال يمني",
    val fromDateMillis: Long = defaultYearStartMillis(),
    val toDateMillis: Long = endOfDayMillis(System.currentTimeMillis())
)

fun startOfDayMillis(timeMillis: Long): Long {
    return Calendar.getInstance().apply {
        timeInMillis = timeMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun endOfDayMillis(timeMillis: Long): Long {
    return Calendar.getInstance().apply {
        timeInMillis = timeMillis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}

fun defaultYearStartMillis(): Long {
    return Calendar.getInstance().apply {
        set(Calendar.MONTH, Calendar.JANUARY)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun applyPeriodPreset(period: FilterPeriod, anchorMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
    val cal = Calendar.getInstance().apply { timeInMillis = anchorMillis }
    return when (period) {
        FilterPeriod.DAILY -> startOfDayMillis(anchorMillis) to endOfDayMillis(anchorMillis)
        FilterPeriod.MONTHLY -> {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            val start = startOfDayMillis(cal.timeInMillis)
            cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
            val end = endOfDayMillis(cal.timeInMillis)
            start to end
        }
        FilterPeriod.YEARLY -> {
            cal.set(Calendar.MONTH, Calendar.JANUARY)
            cal.set(Calendar.DAY_OF_MONTH, 1)
            val start = startOfDayMillis(cal.timeInMillis)
            cal.set(Calendar.MONTH, Calendar.DECEMBER)
            cal.set(Calendar.DAY_OF_MONTH, 31)
            val end = endOfDayMillis(cal.timeInMillis)
            start to end
        }
        FilterPeriod.ALL -> 0L to endOfDayMillis(System.currentTimeMillis())
    }
}

fun shiftFilterDates(state: SmartFilterState, direction: Int): SmartFilterState {
    val calFrom = Calendar.getInstance().apply {
        timeInMillis = if (state.fromDateMillis > 0L) state.fromDateMillis else System.currentTimeMillis()
    }
    val calTo = Calendar.getInstance().apply { timeInMillis = state.toDateMillis }

    val field = when (state.period) {
        FilterPeriod.DAILY -> Calendar.DAY_OF_MONTH
        FilterPeriod.MONTHLY -> Calendar.MONTH
        FilterPeriod.YEARLY -> Calendar.YEAR
        FilterPeriod.ALL -> Calendar.DAY_OF_MONTH
    }
    val amount = if (state.period == FilterPeriod.ALL) direction * 7 else direction
    calFrom.add(field, amount)
    calTo.add(field, amount)
    return state.copy(
        fromDateMillis = startOfDayMillis(calFrom.timeInMillis),
        toDateMillis = endOfDayMillis(calTo.timeInMillis)
    )
}

val SUPPORTED_CURRENCIES = listOf(
    "ريال يمني",
    "ريال سعودي",
    "دولار أمريكي",
    "درهم إماراتي",
    "جنيه مصري",
    "دينار عراقي",
    "ر.ي",
    "ر.س",
    "$"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartSearchFilterPanel(
    state: SmartFilterState,
    onStateChange: (SmartFilterState) -> Unit,
    searchVisible: Boolean,
    filterVisible: Boolean,
    sortOptions: List<Pair<SortCriterion, String>>,
    availableCurrencies: List<String> = SUPPORTED_CURRENCIES,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val dateFmt = remember { SimpleDateFormat("d/M/yyyy", Locale.US) }

    var sortMenuExpanded by remember { mutableStateOf(false) }
    var currencyMenuExpanded by remember { mutableStateOf(false) }
    var pickingFromDate by remember { mutableStateOf(false) }
    var pickingToDate by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(visible = searchVisible) {
            OutlinedTextField(
                value = state.query,
                onValueChange = { onStateChange(state.copy(query = it)) },
                placeholder = { Text(strings.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = if (state.query.isNotEmpty()) {
                    {
                        IconButton(onClick = { onStateChange(state.copy(query = "")) }) {
                            Icon(Icons.Filled.Close, contentDescription = "مسح")
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        AnimatedVisibility(visible = filterVisible) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Row 1: Daily / Monthly / All / Yearly radio buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                FilterPeriod.DAILY to strings.periodDaily,
                                FilterPeriod.MONTHLY to strings.periodMonthly,
                                FilterPeriod.ALL to strings.periodAll,
                                FilterPeriod.YEARLY to strings.periodYearly
                            ).forEach { (period, label) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val (start, end) = applyPeriodPreset(period)
                                            onStateChange(
                                                state.copy(
                                                    period = period,
                                                    fromDateMillis = start,
                                                    toDateMillis = end
                                                )
                                            )
                                        }
                                        .padding(horizontal = 2.dp, vertical = 2.dp)
                                ) {
                                    RadioButton(
                                        selected = state.period == period,
                                        onClick = {
                                            val (start, end) = applyPeriodPreset(period)
                                            onStateChange(
                                                state.copy(
                                                    period = period,
                                                    fromDateMillis = start,
                                                    toDateMillis = end
                                                )
                                            )
                                        },
                                        colors = RadioButtonDefaults.colors(selectedColor = BrandGold),
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        // Row 2: Sort By Dropdown + Ascending/Descending Radio Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                val currentSortLabel = sortOptions.find { it.first == state.sortBy }?.second
                                    ?: sortOptions.first().second
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .clickable { sortMenuExpanded = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            currentSortLabel,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                                    }
                                }
                                DropdownMenu(
                                    expanded = sortMenuExpanded,
                                    onDismissRequest = { sortMenuExpanded = false }
                                ) {
                                    sortOptions.forEach { (criterion, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                onStateChange(state.copy(sortBy = criterion))
                                                sortMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { onStateChange(state.copy(ascending = true)) }
                                    ) {
                                        RadioButton(
                                            selected = state.ascending,
                                            onClick = { onStateChange(state.copy(ascending = true)) },
                                            colors = RadioButtonDefaults.colors(selectedColor = BrandGold),
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Text(strings.sortAsc, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { onStateChange(state.copy(ascending = false)) }
                                    ) {
                                        RadioButton(
                                            selected = !state.ascending,
                                            onClick = { onStateChange(state.copy(ascending = false)) },
                                            colors = RadioButtonDefaults.colors(selectedColor = BrandGold),
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Text(strings.sortDesc, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }

                        // Row 3: Currency Dropdown + "By Currency" Checkbox
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    strings.currencyLabel,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp)
                                        .clickable { currencyMenuExpanded = true }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            state.selectedCurrency,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                                    }
                                    DropdownMenu(
                                        expanded = currencyMenuExpanded,
                                        onDismissRequest = { currencyMenuExpanded = false }
                                    ) {
                                        availableCurrencies.distinct().forEach { curr ->
                                            DropdownMenuItem(
                                                text = { Text(curr) },
                                                onClick = {
                                                    onStateChange(state.copy(selectedCurrency = curr))
                                                    currencyMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable {
                                        onStateChange(state.copy(filterByCurrency = !state.filterByCurrency))
                                    }
                                ) {
                                    Checkbox(
                                        checked = state.filterByCurrency,
                                        onCheckedChange = {
                                            onStateChange(state.copy(filterByCurrency = it))
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = BrandGold),
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Text(strings.filterByCurrency, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }

                    // Bottom Date Range Bar (Dark bar with white date pills and step arrows)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF101520))
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable { onStateChange(shiftFilterDates(state, -1)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "الفترة السابقة",
                                tint = Color.Black,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Text(strings.fromLabel, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            modifier = Modifier.clickable { pickingFromDate = true }
                        ) {
                            Text(
                                text = if (state.fromDateMillis <= 0L) "البداية" else dateFmt.format(Date(state.fromDateMillis)),
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        Text(strings.toLabel, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            modifier = Modifier.clickable { pickingToDate = true }
                        ) {
                            Text(
                                text = dateFmt.format(Date(state.toDateMillis)),
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable { onStateChange(shiftFilterDates(state, 1)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "الفترة التالية",
                                tint = Color.Black,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (pickingFromDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = if (state.fromDateMillis > 0L) state.fromDateMillis else System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { pickingFromDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        onStateChange(
                            state.copy(
                                fromDateMillis = startOfDayMillis(it),
                                period = if (state.period == FilterPeriod.ALL) FilterPeriod.DAILY else state.period
                            )
                        )
                    }
                    pickingFromDate = false
                }) { Text(strings.saveLabel) }
            },
            dismissButton = { TextButton(onClick = { pickingFromDate = false }) { Text(strings.cancelLabel) } }
        ) { DatePicker(state = pickerState) }
    }

    if (pickingToDate) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = state.toDateMillis)
        DatePickerDialog(
            onDismissRequest = { pickingToDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        onStateChange(state.copy(toDateMillis = endOfDayMillis(it)))
                    }
                    pickingToDate = false
                }) { Text(strings.saveLabel) }
            },
            dismissButton = { TextButton(onClick = { pickingToDate = false }) { Text(strings.cancelLabel) } }
        ) { DatePicker(state = pickerState) }
    }
}

enum class CompactDatePreset { ALL, TODAY, WEEK, MONTH, YEAR, SPECIFIC_DATE, RANGE }
enum class CompactSortBy { DATE, AMOUNT, NAME }

data class CompactFilterState(
    val query: String = "",
    val preset: CompactDatePreset = CompactDatePreset.ALL,
    val fromMillis: Long = 0L,
    val toMillis: Long = endOfDayMillis(System.currentTimeMillis()),
    val sortBy: CompactSortBy = CompactSortBy.DATE,
    val ascending: Boolean = false,
    val filterByCurrency: Boolean = false,
    val selectedCurrency: String = "ريال يمني"
)

fun applyCompactPreset(preset: CompactDatePreset, anchor: Long = System.currentTimeMillis()): Pair<Long, Long> {
    val cal = Calendar.getInstance().apply { timeInMillis = anchor }
    return when (preset) {
        CompactDatePreset.ALL -> 0L to endOfDayMillis(System.currentTimeMillis())
        CompactDatePreset.TODAY -> startOfDayMillis(anchor) to endOfDayMillis(anchor)
        CompactDatePreset.WEEK -> {
            val end = endOfDayMillis(anchor)
            cal.add(Calendar.DAY_OF_YEAR, -6)
            startOfDayMillis(cal.timeInMillis) to end
        }
        CompactDatePreset.MONTH -> {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            val start = startOfDayMillis(cal.timeInMillis)
            cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
            start to endOfDayMillis(cal.timeInMillis)
        }
        CompactDatePreset.YEAR -> {
            cal.set(Calendar.MONTH, Calendar.JANUARY)
            cal.set(Calendar.DAY_OF_MONTH, 1)
            val start = startOfDayMillis(cal.timeInMillis)
            cal.set(Calendar.MONTH, Calendar.DECEMBER)
            cal.set(Calendar.DAY_OF_MONTH, 31)
            start to endOfDayMillis(cal.timeInMillis)
        }
        CompactDatePreset.SPECIFIC_DATE -> startOfDayMillis(anchor) to endOfDayMillis(anchor)
        CompactDatePreset.RANGE -> startOfDayMillis(anchor - 7 * 86_400_000L) to endOfDayMillis(anchor)
    }
}

fun matchesCompactFilter(
    dateMillis: Long?,
    searchableTexts: List<String>,
    filter: CompactFilterState,
    currency: String? = null
): Boolean {
    val matchesText = filter.query.isBlank() || searchableTexts.any {
        it.contains(filter.query.trim(), ignoreCase = true)
    }
    if (!matchesText) return false
    if (filter.filterByCurrency && !currency.isNullOrBlank() && currency != filter.selectedCurrency) {
        return false
    }
    if (filter.preset == CompactDatePreset.ALL || dateMillis == null) return true
    return dateMillis in filter.fromMillis..filter.toMillis
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompactSearchFilterBar(
    state: CompactFilterState,
    onStateChange: (CompactFilterState) -> Unit,
    visible: Boolean,
    modifier: Modifier = Modifier,
    showSortControls: Boolean = true,
    showCurrencyFilter: Boolean = false,
    availableCurrencies: List<String> = SUPPORTED_CURRENCIES
) {
    val strings = LocalAppStrings.current
    val dateFmt = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }
    var pickingSpecific by remember { mutableStateOf(false) }
    var pickingFrom by remember { mutableStateOf(false) }
    var pickingTo by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var currencyMenuExpanded by remember { mutableStateOf(false) }

    AnimatedVisibility(visible = visible, modifier = modifier.fillMaxWidth()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = { onStateChange(state.copy(query = it)) },
                    placeholder = { Text(strings.searchHint, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = if (state.query.isNotEmpty()) {
                        {
                            IconButton(onClick = { onStateChange(state.copy(query = "")) }) {
                                Icon(Icons.Filled.Close, contentDescription = strings.cancelLabel, modifier = Modifier.size(18.dp))
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val chips = listOf(
                        CompactDatePreset.ALL to strings.periodAll,
                        CompactDatePreset.TODAY to strings.periodToday,
                        CompactDatePreset.WEEK to strings.periodWeek,
                        CompactDatePreset.MONTH to strings.periodMonth,
                        CompactDatePreset.YEAR to strings.periodYear,
                        CompactDatePreset.SPECIFIC_DATE to strings.periodSpecificDate,
                        CompactDatePreset.RANGE to strings.periodRange
                    )
                    items(chips.size) { index ->
                        val (preset, label) = chips[index]
                        androidx.compose.material3.FilterChip(
                            selected = state.preset == preset,
                            onClick = {
                                val (s, e) = applyCompactPreset(preset)
                                onStateChange(state.copy(preset = preset, fromMillis = s, toMillis = e))
                                if (preset == CompactDatePreset.SPECIFIC_DATE) pickingSpecific = true
                            },
                            label = { Text(label, fontSize = 11.sp, maxLines = 1) }
                        )
                    }
                }

                if (showSortControls) {
                    val sortLabels = listOf(
                        CompactSortBy.DATE to strings.sortByDate,
                        CompactSortBy.AMOUNT to strings.sortByAmount,
                        CompactSortBy.NAME to strings.sortByName
                    )
                    val currentSortName = sortLabels.find { it.first == state.sortBy }?.second ?: strings.sortByDate
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp)
                                    .clickable { sortMenuExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "${strings.sortByLabel}: $currentSortName",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                sortLabels.forEach { (criterion, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label, fontSize = 13.sp) },
                                        onClick = {
                                            onStateChange(state.copy(sortBy = criterion))
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        androidx.compose.material3.FilterChip(
                            selected = state.ascending,
                            onClick = { onStateChange(state.copy(ascending = true)) },
                            label = { Text(strings.sortAsc, fontSize = 11.sp, maxLines = 1) }
                        )
                        androidx.compose.material3.FilterChip(
                            selected = !state.ascending,
                            onClick = { onStateChange(state.copy(ascending = false)) },
                            label = { Text(strings.sortDesc, fontSize = 11.sp, maxLines = 1) }
                        )
                    }
                }

                if (showCurrencyFilter) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                strings.currencyLabel,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                                    .clickable { currencyMenuExpanded = true }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        state.selectedCurrency,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                DropdownMenu(
                                    expanded = currencyMenuExpanded,
                                    onDismissRequest = { currencyMenuExpanded = false }
                                ) {
                                    availableCurrencies.distinct().forEach { curr ->
                                        DropdownMenuItem(
                                            text = { Text(curr, fontSize = 13.sp) },
                                            onClick = {
                                                onStateChange(state.copy(selectedCurrency = curr, filterByCurrency = true))
                                                currencyMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable {
                                    onStateChange(state.copy(filterByCurrency = !state.filterByCurrency))
                                }
                            ) {
                                Checkbox(
                                    checked = state.filterByCurrency,
                                    onCheckedChange = {
                                        onStateChange(state.copy(filterByCurrency = it))
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = BrandGold),
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(strings.filterByCurrency, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }

                if (state.preset == CompactDatePreset.SPECIFIC_DATE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${strings.periodSpecificDate}:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.clickable { pickingSpecific = true }
                        ) {
                            Text(
                                text = dateFmt.format(Date(state.fromMillis.takeIf { it > 0L } ?: System.currentTimeMillis())),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                } else if (state.preset == CompactDatePreset.RANGE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.fromLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.clickable { pickingFrom = true }
                        ) {
                            Text(
                                text = dateFmt.format(Date(state.fromMillis.takeIf { it > 0L } ?: System.currentTimeMillis())),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Text(strings.toLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.clickable { pickingTo = true }
                        ) {
                            Text(
                                text = dateFmt.format(Date(state.toMillis)),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (pickingSpecific) {
        val ps = rememberDatePickerState(initialSelectedDateMillis = state.fromMillis.takeIf { it > 0L } ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { pickingSpecific = false },
            confirmButton = {
                TextButton(onClick = {
                    ps.selectedDateMillis?.let {
                        onStateChange(
                            state.copy(
                                preset = CompactDatePreset.SPECIFIC_DATE,
                                fromMillis = startOfDayMillis(it),
                                toMillis = endOfDayMillis(it)
                            )
                        )
                    }
                    pickingSpecific = false
                }) { Text(strings.saveLabel) }
            },
            dismissButton = { TextButton(onClick = { pickingSpecific = false }) { Text(strings.cancelLabel) } }
        ) { DatePicker(state = ps) }
    }

    if (pickingFrom) {
        val ps = rememberDatePickerState(initialSelectedDateMillis = state.fromMillis.takeIf { it > 0L } ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { pickingFrom = false },
            confirmButton = {
                TextButton(onClick = {
                    ps.selectedDateMillis?.let {
                        onStateChange(state.copy(preset = CompactDatePreset.RANGE, fromMillis = startOfDayMillis(it)))
                    }
                    pickingFrom = false
                }) { Text(strings.saveLabel) }
            },
            dismissButton = { TextButton(onClick = { pickingFrom = false }) { Text(strings.cancelLabel) } }
        ) { DatePicker(state = ps) }
    }

    if (pickingTo) {
        val ps = rememberDatePickerState(initialSelectedDateMillis = state.toMillis)
        DatePickerDialog(
            onDismissRequest = { pickingTo = false },
            confirmButton = {
                TextButton(onClick = {
                    ps.selectedDateMillis?.let {
                        onStateChange(state.copy(preset = CompactDatePreset.RANGE, toMillis = endOfDayMillis(it)))
                    }
                    pickingTo = false
                }) { Text(strings.saveLabel) }
            },
            dismissButton = { TextButton(onClick = { pickingTo = false }) { Text(strings.cancelLabel) } }
        ) { DatePicker(state = ps) }
    }
}
