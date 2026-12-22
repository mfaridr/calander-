package com.example.ui.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.calendar.NumeralUtils
import com.example.core.holidays.OccasionsBundle
import com.example.data.settings.AppColorTheme
import com.example.data.settings.AppFontScale
import com.example.data.settings.AppThemeMode
import com.example.data.settings.CalendarSettings
import com.example.data.settings.CalendarSystemType
import com.example.data.settings.FirstDayOfWeek
import com.example.notifications.ReminderScheduler
import com.example.ui.theme.themePreviewSwatch

@Composable
fun SettingsScreen(
    settings: CalendarSettings,
    occasionsBundle: OccasionsBundle,
    onSetDefaultCalendar: (CalendarSystemType) -> Unit,
    onSetUsePersianNumerals: (Boolean) -> Unit,
    onSetShowGregorian: (Boolean) -> Unit,
    onSetShowIslamic: (Boolean) -> Unit,
    onSetShowHolidays: (Boolean) -> Unit,
    onSetHijriOffset: (Int) -> Unit,
    onSetFirstDayOfWeek: (FirstDayOfWeek) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetColorTheme: (AppColorTheme) -> Unit,
    onSetFontScale: (AppFontScale) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRefreshWidget: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val useFa = settings.usePersianNumerals
    val exactAlarmAllowed = ReminderScheduler.canScheduleExactAlarms(context)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "تنظیمات تقویم فارسی",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "شخصی‌سازی ظاهر، نمایش تاریخ‌ها، فونت و یادآورها",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Appearance & Theme
        item {
            SettingsSectionCard(title = "ظاهر و تم برنامه") {
                Text("حالت روشنایی", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.labelFa) },
                            modifier = Modifier.testTag("theme_mode_${mode.key}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text("پالت رنگی", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AppColorTheme.entries.forEach { palette ->
                        val selected = settings.colorTheme == palette
                        val swatch = themePreviewSwatch(palette)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSetColorTheme(palette) }
                                .padding(6.dp)
                                .testTag("color_theme_${palette.key}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 3.dp else 0.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "انتخاب شده",
                                        tint = Color.White
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = palette.labelFa,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text("اندازه فونت (وزیرمتن)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppFontScale.entries.forEach { scale ->
                        FilterChip(
                            selected = settings.fontScale == scale,
                            onClick = { onSetFontScale(scale) },
                            label = { Text(scale.labelFa) },
                            modifier = Modifier.testTag("font_scale_${scale.key}")
                        )
                    }
                }
            }
        }

        // Calendar Display
        item {
            SettingsSectionCard(title = "تنظیمات نمایش تقویم") {
                Text("تقویم پیش‌فرض", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CalendarSystemType.entries.forEach { sys ->
                        FilterChip(
                            selected = settings.defaultCalendar == sys,
                            onClick = { onSetDefaultCalendar(sys) },
                            label = { Text(sys.labelFa) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text("نخستین روز هفته", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FirstDayOfWeek.entries.forEach { fd ->
                        FilterChip(
                            selected = settings.firstDayOfWeek == fd,
                            onClick = { onSetFirstDayOfWeek(fd) },
                            label = { Text(fd.labelFa) }
                        )
                    }
                }

                SettingsSwitchRow(
                    title = "نمایش ارقام فارسی (۰۱۲۳۴۵۶۷۸۹)",
                    subtitle = "در صورت خاموش بودن، ارقام انگلیسی نمایش داده می‌شوند",
                    checked = settings.usePersianNumerals,
                    onCheckedChange = onSetUsePersianNumerals,
                    testTag = "setting_persian_numerals"
                )
                SettingsSwitchRow(
                    title = "نمایش تاریخ میلادی در خانه‌های تقویم",
                    checked = settings.showGregorianInCells,
                    onCheckedChange = onSetShowGregorian,
                    testTag = "setting_show_gregorian"
                )
                SettingsSwitchRow(
                    title = "نمایش تاریخ هجری قمری در خانه‌های تقویم",
                    checked = settings.showIslamicInCells,
                    onCheckedChange = onSetShowIslamic,
                    testTag = "setting_show_islamic"
                )
                SettingsSwitchRow(
                    title = "نمایش تعطیلات رسمی و مناسبت‌ها",
                    subtitle = "نمایش روزهای تعطیل رسمی ایران با رنگ قرمز",
                    checked = settings.showHolidays,
                    onCheckedChange = onSetShowHolidays,
                    testTag = "setting_show_holidays"
                )

                // Lunar offset control
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("تنظیم رؤیت هلال (قمری)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            text = "اختلاف روز تقویم قمری برای تطابق با اعلان رسمی",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onSetHijriOffset(settings.hijriOffsetDays - 1) },
                            enabled = settings.hijriOffsetDays > -2
                        ) {
                            Text("−", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            text = "${if (settings.hijriOffsetDays > 0) "+" else ""}${NumeralUtils.formatInt(settings.hijriOffsetDays, useFa)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        IconButton(
                            onClick = { onSetHijriOffset(settings.hijriOffsetDays + 1) },
                            enabled = settings.hijriOffsetDays < 2
                        ) {
                            Text("+", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }

        // Notifications & Exact Alarms
        item {
            SettingsSectionCard(title = "اعلان‌ها و یادآورهای دقیق") {
                SettingsSwitchRow(
                    title = "فعال بودن اعلان یادآورها",
                    subtitle = "ارسال اعلان در زمان رویدادهای شخصی ثبت‌شده",
                    checked = settings.notificationsEnabled,
                    onCheckedChange = onSetNotificationsEnabled,
                    testTag = "setting_notifications"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(
                            onClick = onRequestNotificationPermission,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("مجوز اعلان", maxLines = 1)
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !exactAlarmAllowed) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("زنگ دقیق", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Widget & Database info
        item {
            SettingsSectionCard(title = "ویجت و پایگاه داده") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("ویجت صفحه اصلی", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                text = "از منوی ویجت‌های گوشی، «تقویم فارسی» را به صفحه اصلی بیفزایید.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onRefreshWidget) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "به‌روزرسانی ویجت")
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "نسخه پایگاه مناسبت‌ها: ${NumeralUtils.formatInt(occasionsBundle.version, useFa)} (${NumeralUtils.formatInt(occasionsBundle.occasions.size, useFa)} مناسبت) • آخرین به‌روزرسانی: ${occasionsBundle.lastUpdated}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}
