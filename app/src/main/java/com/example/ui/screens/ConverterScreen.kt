package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Button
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.calendar.GregorianDate
import com.example.core.calendar.IslamicDate
import com.example.core.calendar.JalaliDate
import com.example.core.calendar.NumeralUtils
import com.example.core.calendar.PersianCalendarMath
import com.example.core.calendar.PersianCalendarNames
import com.example.data.settings.CalendarSystemType
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.shareText

@Composable
fun ConverterScreen(
    today: JalaliDate,
    hijriOffsetDays: Int,
    usePersianNumerals: Boolean,
    onOpenInCalendar: (JalaliDate) -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var sourceSystem by remember { mutableStateOf(CalendarSystemType.JALALI) }
    var yearInput by remember { mutableStateOf(today.year.toString()) }
    var monthInput by remember { mutableStateOf(today.month.toString()) }
    var dayInput by remember { mutableStateOf(today.day.toString()) }

    fun syncInputsToJalali(date: JalaliDate, targetSystem: CalendarSystemType) {
        sourceSystem = targetSystem
        when (targetSystem) {
            CalendarSystemType.JALALI -> {
                yearInput = date.year.toString()
                monthInput = date.month.toString()
                dayInput = date.day.toString()
            }
            CalendarSystemType.GREGORIAN -> {
                val g = date.toGregorian()
                yearInput = g.year.toString()
                monthInput = g.month.toString()
                dayInput = g.day.toString()
            }
            CalendarSystemType.ISLAMIC -> {
                val i = date.toIslamic(hijriOffsetDays)
                yearInput = i.year.toString()
                monthInput = i.month.toString()
                dayInput = i.day.toString()
            }
        }
    }

    val convertedJalali: JalaliDate? = remember(sourceSystem, yearInput, monthInput, dayInput, hijriOffsetDays) {
        val y = yearInput.toIntOrNull() ?: return@remember null
        val m = monthInput.toIntOrNull() ?: return@remember null
        val d = dayInput.toIntOrNull() ?: return@remember null
        when (sourceSystem) {
            CalendarSystemType.JALALI -> if (PersianCalendarMath.isValidJalaliDate(y, m, d)) {
                JalaliDate(y, m, d)
            } else null
            CalendarSystemType.GREGORIAN -> if (PersianCalendarMath.isValidGregorianDate(y, m, d)) {
                GregorianDate(y, m, d).toJalali()
            } else null
            CalendarSystemType.ISLAMIC -> if (PersianCalendarMath.isValidIslamicDate(y, m, d)) {
                IslamicDate(y, m, d).toJalali(hijriOffsetDays)
            } else null
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "تبدیل دقیق تاریخ",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "تبدیل لحظه‌ای بین تقویم‌های هجری شمسی، میلادی و هجری قمری",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Source Calendar Selector
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val systems = listOf(
                    CalendarSystemType.JALALI to "شمسی",
                    CalendarSystemType.GREGORIAN to "میلادی",
                    CalendarSystemType.ISLAMIC to "قمری"
                )
                systems.forEachIndexed { idx, (sys, label) ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(idx, systems.size),
                        selected = sourceSystem == sys,
                        onClick = {
                            val current = convertedJalali ?: today
                            syncInputsToJalali(current, sys)
                        },
                        modifier = Modifier.testTag("converter_source_${sys.key}")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        // Date input fields
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val monthNamePreview = monthInput.toIntOrNull()?.takeIf { it in 1..12 }?.let { m ->
                        when (sourceSystem) {
                            CalendarSystemType.JALALI -> PersianCalendarNames.jalaliMonths[m - 1]
                            CalendarSystemType.GREGORIAN -> PersianCalendarNames.gregorianMonthsPersian[m - 1]
                            CalendarSystemType.ISLAMIC -> PersianCalendarNames.islamicMonths[m - 1]
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = dayInput,
                            onValueChange = {
                                dayInput = NumeralUtils.toLatinDigits(it).filter { c -> c.isDigit() }.take(2)
                            },
                            label = { Text("روز") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("converter_day_input")
                        )
                        OutlinedTextField(
                            value = monthInput,
                            onValueChange = {
                                monthInput = NumeralUtils.toLatinDigits(it).filter { c -> c.isDigit() }.take(2)
                            },
                            label = { Text(monthNamePreview ?: "ماه") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("converter_month_input")
                        )
                        OutlinedTextField(
                            value = yearInput,
                            onValueChange = {
                                yearInput = NumeralUtils.toLatinDigits(it).filter { c -> c.isDigit() }.take(4)
                            },
                            label = { Text("سال") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("converter_year_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { syncInputsToJalali(today, sourceSystem) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Today, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("امروز")
                        }
                        if (convertedJalali != null) {
                            Button(
                                onClick = { onOpenInCalendar(convertedJalali) },
                                modifier = Modifier.weight(1.2f)
                            ) {
                                Text("نمایش در تقویم")
                            }
                        }
                    }
                }
            }
        }

        // Instant conversion results
        if (convertedJalali == null) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "تاریخ واردشده معتبر نیست. لطفاً روز، ماه و سال را بررسی کنید (برای مثال ۲۹ یا ۳۰ اسفند در سال‌های غیرکبیسه).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            val greg = convertedJalali.toGregorian()
            val isl = convertedJalali.toIslamic(hijriOffsetDays)

            item {
                ResultCalendarCard(
                    title = "هجری شمسی (جلالی)",
                    primaryValue = NumeralUtils.formatJalaliFull(convertedJalali, usePersianNumerals),
                    secondaryValue = NumeralUtils.formatJalaliShort(convertedJalali, usePersianNumerals),
                    highlighted = sourceSystem == CalendarSystemType.JALALI,
                    onCopy = {
                        copyTextToClipboard(
                            context,
                            "تاریخ شمسی",
                            NumeralUtils.formatJalaliFull(convertedJalali, usePersianNumerals)
                        )
                        onNotifyMessage("تاریخ شمسی کپی شد")
                    },
                    testTag = "converter_result_jalali"
                )
            }

            item {
                ResultCalendarCard(
                    title = "میلادی (Gregorian)",
                    primaryValue = "${NumeralUtils.formatInt(greg.day, usePersianNumerals)} ${greg.monthNamePersian()} ${NumeralUtils.formatInt(greg.year, usePersianNumerals)}  (${greg.monthNameEnglish()})",
                    secondaryValue = NumeralUtils.formatGregorianShort(greg, usePersianNumerals),
                    highlighted = sourceSystem == CalendarSystemType.GREGORIAN,
                    onCopy = {
                        copyTextToClipboard(
                            context,
                            "تاریخ میلادی",
                            NumeralUtils.formatGregorianShort(greg, usePersianNumerals)
                        )
                        onNotifyMessage("تاریخ میلادی کپی شد")
                    },
                    testTag = "converter_result_gregorian"
                )
            }

            item {
                ResultCalendarCard(
                    title = "هجری قمری (Islamic)",
                    primaryValue = NumeralUtils.formatIslamicMedium(isl, usePersianNumerals),
                    secondaryValue = "${NumeralUtils.formatInt(isl.year, usePersianNumerals)}/${
                        NumeralUtils.formatTwoDigits(isl.month, usePersianNumerals)
                    }/${NumeralUtils.formatTwoDigits(isl.day, usePersianNumerals)}${
                        if (hijriOffsetDays != 0) " (اصلاح: ${if (hijriOffsetDays > 0) "+" else ""}${NumeralUtils.formatInt(hijriOffsetDays, usePersianNumerals)} روز)" else ""
                    }",
                    highlighted = sourceSystem == CalendarSystemType.ISLAMIC,
                    onCopy = {
                        copyTextToClipboard(
                            context,
                            "تاریخ قمری",
                            NumeralUtils.formatIslamicMedium(isl, usePersianNumerals)
                        )
                        onNotifyMessage("تاریخ قمری کپی شد")
                    },
                    testTag = "converter_result_islamic"
                )
            }

            // Extra astronomical & calendar insights
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "اطلاعات تکمیلی تاریخ",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        InsightRow("روز هفته", convertedJalali.weekdayName())
                        InsightRow("فصل و برج", "${convertedJalali.seasonName()} • ${PersianCalendarNames.jalaliAnimalOrEmblem[convertedJalali.month - 1]}")
                        InsightRow(
                            "وضعیت سال شمسی",
                            if (convertedJalali.isLeapYear()) "کبیسه (۳۶۶ روز - اسفند ۳۰ روزه)" else "عادی (۳۶۵ روز - اسفند ۲۹ روزه)"
                        )
                        InsightRow(
                            "روز سال / باقی‌مانده",
                            "روز ${NumeralUtils.formatInt(convertedJalali.dayOfYear(), usePersianNumerals)} • ${NumeralUtils.formatInt(convertedJalali.daysRemainingInYear(), usePersianNumerals)} روز مانده تا نوروز"
                        )
                        InsightRow(
                            "وضعیت سال میلادی",
                            if (greg.isLeapYear()) "کبیسه (فوریه ۲۹ روزه)" else "عادی (فوریه ۲۸ روزه)"
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = {
                                val text = NumeralUtils.buildShareableDateText(
                                    convertedJalali,
                                    hijriOffsetDays,
                                    usePersianNumerals
                                )
                                shareText(context, text)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("اشتراک‌گذاری هر سه تاریخ")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultCalendarCard(
    title: String,
    primaryValue: String,
    secondaryValue: String,
    highlighted: Boolean,
    onCopy: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = primaryValue,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = secondaryValue,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "کپی $title",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun InsightRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}
