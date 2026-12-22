package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.calendar.NumeralUtils
import com.example.core.calendar.PersianCalendarNames
import com.example.core.holidays.Occasion
import com.example.core.holidays.OccasionCalendarType
import com.example.core.holidays.OccasionCategory
import com.example.core.holidays.OccasionsBundle
import com.example.ui.components.EmptyStateView
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.LocalExtendedColors
import kotlinx.coroutines.launch

private enum class OccasionTypeFilter(val labelFa: String) {
    ALL("همه"),
    SOLAR("شمسی (ثابت)"),
    LUNAR("قمری (متغیر)")
}

@Composable
fun OccasionsScreen(
    bundle: OccasionsBundle,
    usePersianNumerals: Boolean,
    onImportJson: (String) -> Unit,
    onResetToBundled: () -> Unit,
    onExportJson: suspend () -> String,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extendedColors = LocalExtendedColors.current

    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf(OccasionTypeFilter.ALL) }
    var onlyHolidays by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<OccasionCategory?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    val filtered = remember(bundle.occasions, searchQuery, typeFilter, onlyHolidays, selectedCategory) {
        val q = searchQuery.trim()
        bundle.occasions
            .filter { occ ->
                when (typeFilter) {
                    OccasionTypeFilter.ALL -> true
                    OccasionTypeFilter.SOLAR -> occ.calendarType == OccasionCalendarType.SOLAR
                    OccasionTypeFilter.LUNAR -> occ.calendarType == OccasionCalendarType.LUNAR
                }
            }
            .filter { if (onlyHolidays) it.isHoliday else true }
            .filter { if (selectedCategory != null) it.category == selectedCategory else true }
            .filter {
                if (q.isBlank()) true
                else it.title.contains(q, ignoreCase = true) ||
                    it.note.contains(q, ignoreCase = true) ||
                    it.category.labelFa.contains(q, ignoreCase = true)
            }
            .sortedWith(compareBy({ it.calendarType.ordinal }, { it.month }, { it.day }))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "مناسبت‌ها و تعطیلات رسمی",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "نسخه پایگاه: ${NumeralUtils.formatInt(bundle.version, usePersianNumerals)} • ${
                        NumeralUtils.formatInt(bundle.occasions.size, usePersianNumerals)
                    } مناسبت${if (bundle.isCustomOverride) " (به‌روزشده)" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { showUpdateDialog = true },
                modifier = Modifier.testTag("update_occasions_db_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudUpload,
                    contentDescription = "به‌روزرسانی پایگاه مناسبت‌ها",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("جستجو در مناسبت‌ها (مثلاً نوروز، حافظ، فطر)...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Outlined.Close, contentDescription = "پاک کردن جستجو")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("occasions_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Solar vs Lunar separation
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            OccasionTypeFilter.entries.forEachIndexed { idx, filter ->
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(idx, OccasionTypeFilter.entries.size),
                    selected = typeFilter == filter,
                    onClick = { typeFilter = filter },
                    modifier = Modifier.testTag("occasions_type_${filter.name.lowercase()}")
                ) {
                    Text(
                        text = filter.labelFa,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Holiday & category filter chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = onlyHolidays,
                onClick = { onlyHolidays = !onlyHolidays },
                label = { Text("فقط تعطیلات رسمی") },
                modifier = Modifier.testTag("filter_holidays_only_chip")
            )
            listOf(
                OccasionCategory.NATIONAL,
                OccasionCategory.RELIGIOUS,
                OccasionCategory.CULTURAL,
                OccasionCategory.HISTORICAL
            ).forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = {
                        selectedCategory = if (selectedCategory == cat) null else cat
                    },
                    label = { Text(cat.labelFa) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Info note on lunar dates
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = extendedColors.occasionGoldContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "توجه: تاریخ‌های قمری وابسته به رؤیت هلال ماه هستند و در بخش تنظیمات می‌توانید اختلاف ±۲ روز را اعمال کنید.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.Celebration,
                title = "مناسبتی یافت نشد",
                subtitle = "عبارت جستجو یا فیلترهای انتخاب‌شده را تغییر دهید."
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { occ ->
                    OccasionCard(
                        occasion = occ,
                        usePersianNumerals = usePersianNumerals
                    )
                }
            }
        }
    }

    if (showUpdateDialog) {
        OccasionsUpdateDialog(
            bundle = bundle,
            onDismiss = { showUpdateDialog = false },
            onImportJson = {
                onImportJson(it)
                showUpdateDialog = false
            },
            onReset = {
                onResetToBundled()
                showUpdateDialog = false
            },
            onCopyCurrentJson = {
                scope.launch {
                    val json = onExportJson()
                    copyTextToClipboard(context, "occasions_ir.json", json)
                    onNotifyMessage("فایل JSON مناسبت‌های فعلی کپی شد")
                }
            }
        )
    }
}

@Composable
private fun OccasionCard(
    occasion: Occasion,
    usePersianNumerals: Boolean
) {
    val extendedColors = LocalExtendedColors.current
    val monthName = if (occasion.calendarType == OccasionCalendarType.SOLAR) {
        PersianCalendarNames.jalaliMonths[occasion.month - 1]
    } else {
        PersianCalendarNames.islamicMonths[occasion.month - 1]
    }
    val dayText = NumeralUtils.formatInt(occasion.day, usePersianNumerals)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (occasion.isHoliday) {
            extendedColors.holidayRedContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("occasion_card_${occasion.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (occasion.isHoliday) {
                    extendedColors.holidayRed
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                modifier = Modifier.width(66.dp)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = dayText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (occasion.isHoliday) {
                            androidx.compose.ui.graphics.Color.White
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                    Text(
                        text = monthName,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (occasion.isHoliday) {
                            androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f)
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = occasion.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (occasion.isHoliday) FontWeight.Bold else FontWeight.Medium,
                    color = if (occasion.isHoliday) extendedColors.holidayRed else MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = occasion.calendarType.labelFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("•", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (occasion.isHoliday) "تعطیل رسمی" else occasion.category.labelFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (occasion.isHoliday) extendedColors.holidayRed else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (occasion.note.isNotBlank()) {
                    Text(
                        text = occasion.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun OccasionsUpdateDialog(
    bundle: OccasionsBundle,
    onDismiss: () -> Unit,
    onImportJson: (String) -> Unit,
    onReset: () -> Unit,
    onCopyCurrentJson: () -> Unit
) {
    var jsonInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "به‌روزرسانی پایگاه مناسبت‌ها",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = bundle.sourceNote.ifBlank {
                        "می‌توانید فایل JSON به‌روزشده مناسبت‌ها را جایگذاری و ذخیره کنید تا بدون آپدیت برنامه، مناسبت‌ها و تعطیلات جدید اعمال شوند."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onCopyCurrentJson,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("کپی JSON", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onReset,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("پیش‌فرض", maxLines = 1)
                    }
                }
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("متن JSON جدید") },
                    placeholder = { Text("{\"version\": 2, \"occasions\": [...]}") },
                    minLines = 4,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onImportJson(jsonInput) },
                enabled = jsonInput.isNotBlank()
            ) {
                Text("اعمال به‌روزرسانی")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن")
            }
        }
    )
}
