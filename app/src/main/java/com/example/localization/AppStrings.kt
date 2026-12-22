package com.example.localization

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.model.AppLanguage
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.SpeciesEntity
import java.time.DayOfWeek

interface AppStrings {
    val language: AppLanguage
    val appName: String
    // Navigation
    val navDashboard: String
    val navLibrary: String
    val navStudio: String
    val navScheduler: String
    val navProfiles: String
    val navHistory: String
    val navSettings: String
    val navMore: String
    // Common
    val save: String
    val cancel: String
    val delete: String
    val edit: String
    val close: String
    val add: String
    val duplicate: String
    val rename: String
    val search: String
    val confirm: String
    val ok: String
    val copySuffix: String
    val none: String
    val all: String
    val favorites: String
    val enabled: String
    val disabled: String
    val play: String
    val pause: String
    val resume: String
    val stop: String
    val emergencyStop: String
    val next: String
    val previous: String
    val skip: String
    val preview: String
    val secondsUnit: String
    val minutesUnit: String
    val itemsUnit: String
    val unknown: String
    val missingFile: String
    val reimportFile: String
    val removeEntry: String
    val removeEntryWarning: String
    val sortNameAsc: String
    val sortNameDesc: String
    val sortDateNewest: String
    val sortDateOldest: String
    val sortDuration: String
    // Dashboard
    val dashboardTagline: String
    val currentlyPlaying: String
    val nothingPlaying: String
    val nextScheduled: String
    val noUpcomingSchedule: String
    val recentSequences: String
    val noSequencesYet: String
    val quickActions: String
    val playNow: String
    val createSequence: String
    val importAudio: String
    val scheduleSession: String
    val todaySessions: String
    val todayPlaybackTime: String
    val dailyLimitLabel: String
    val libraryCountLabel: String
    val profilesCountLabel: String
    val welfareTitle: String
    val welfareBody: String
    val welfareAcknowledge: String
    val openStudio: String
    val openLibrary: String
    val openProfiles: String
    // Song Library
    val libraryTitle: String
    val importSingle: String
    val importMultiple: String
    val manageCategories: String
    val emptyLibraryTitle: String
    val emptyLibraryBody: String
    val categoryGroupMainSong: String
    val categoryGroupCalls: String
    val categoryGroupOther: String
    val newCategory: String
    val categoryName: String
    val categoryGroup: String
    val displayName: String
    val originalFilename: String
    val description: String
    val tagsHint: String
    val category: String
    val durationLabel: String
    val fileUnavailableBanner: String
    val importedCountFormat: (Int) -> String
    val reimportSuccess: String
    val reimportFailed: String
    val verifyFiles: String
    // Sequence Studio
    val studioTitle: String
    val sequenceName: String
    val emptyStudioTitle: String
    val emptyStudioBody: String
    val addAudioItem: String
    val addSilenceItem: String
    val silenceLabel: String
    val noItemsInSequence: String
    val addItemsHint: String
    val overviewItems: String
    val overviewDuration: String
    val overviewReps: String
    val overviewSilences: String
    val indefiniteLabel: String
    val itemSettingsTitle: String
    val labelOverride: String
    val trimmingSection: String
    val startPosMs: String
    val endPosMs: String
    val customDurationMs: String
    val playCompleteFile: String
    val previewSection: String
    val speedSection: String
    val customSpeedLabel: String
    val preservePitch: String
    val preservePitchDesc: String
    val repetitionSection: String
    val repOnce: String
    val repCount: String
    val repIndefinite: String
    val repMaxDuration: String
    val repeatTimesLabel: String
    val maxRepeatSecondsLabel: String
    val silenceSection: String
    val noSilence: String
    val customSilenceSeconds: String
    val silenceAfterItem: String
    val silenceAfterEachRep: String
    val volumeSection: String
    val volumeLabel: String
    val muteItem: String
    val fadeInMsLabel: String
    val fadeOutMsLabel: String
    val crossfadeLabel: String
    val highVolumeWarning: String
    val moveUp: String
    val moveDown: String
    val dragToReorder: String
    val selectAudioTitle: String
    val noAudioInLibraryPrompt: String
    val editSequenceInfo: String
    val deleteSequenceConfirm: String
    // Now Playing
    val nowPlayingTitle: String
    val elapsedLabel: String
    val remainingLabel: String
    val nextItemLabel: String
    val etaLabel: String
    val speedLabel: String
    val repetitionProgress: (Int, Int?) -> String
    val silenceCountdown: (String) -> String
    val sessionLimitWarning: String
    // Scheduler
    val schedulerTitle: String
    val newSchedule: String
    val editSchedule: String
    val emptySchedulerTitle: String
    val emptySchedulerBody: String
    val scheduleName: String
    val selectSequence: String
    val nextSequenceOptional: String
    val selectProfileOptional: String
    val startTime: String
    val endTime: String
    val sessionDurationMin: String
    val repeatTypeLabel: String
    val repeatOneTime: String
    val repeatDaily: String
    val repeatWeekly: String
    val repeatCustom: String
    val endModeLabel: String
    val endWhenFinishes: String
    val endAtFixedTime: String
    val endAfterDuration: String
    val repeatUntilEnd: String
    val startNow: String
    val weekdaysLabel: String
    val exactAlarmGranted: String
    val exactAlarmMissingTitle: String
    val exactAlarmMissingBody: String
    val openExactAlarmSettings: String
    val batteryGuidanceTitle: String
    val batteryGuidanceBody: String
    val openBatterySettings: String
    val deleteScheduleConfirm: String
    val nightQuietHoursActive: String
    val needSequenceFirst: String
    // Bird Profiles
    val profilesTitle: String
    val newProfile: String
    val editProfile: String
    val emptyProfilesTitle: String
    val emptyProfilesBody: String
    val birdName: String
    val speciesLabel: String
    val ageLabel: String
    val notesLabel: String
    val preferredVolumeLabel: String
    val manageSpecies: String
    val addSpecies: String
    val speciesNameHint: String
    val associatedSequences: String
    val associatedSchedules: String
    val deleteProfileConfirm: String
    val profileOrgNote: String
    // History
    val historyTitle: String
    val emptyHistoryTitle: String
    val emptyHistoryBody: String
    val clearHistory: String
    val clearHistoryConfirm: String
    val statusCompleted: String
    val statusInterrupted: String
    val statusStoppedUser: String
    val statusStoppedLimit: String
    val statusSkippedNight: String
    val statusError: String
    val filterAllDates: String
    val filterToday: String
    val filterLast7Days: String
    val filterLast30Days: String
    val itemsPlayedLabel: String
    val scheduledBadge: String
    val manualBadge: String
    // Settings
    val settingsTitle: String
    val languageLabel: String
    val themeLabel: String
    val themeLight: String
    val themeDark: String
    val themeSystem: String
    val defaultsSection: String
    val notificationsSection: String
    val enableNotifications: String
    val notifyOnScheduleStart: String
    val notificationPermissionButton: String
    val welfareSection: String
    val maxSessionDurationLabel: String
    val dailyPlaybackLimitLabel: String
    val highVolumeThresholdLabel: String
    val nightRestrictionLabel: String
    val nightStartHourLabel: String
    val nightEndHourLabel: String
    val backupSection: String
    val exportMetadataBackup: String
    val exportCompleteBackup: String
    val importBackup: String
    val restoreConfirmTitle: String
    val restoreMergeOption: String
    val restoreReplaceOption: String
    val backupSuccessExport: (Int) -> String
    val backupSuccessImport: (Int, Int) -> String
    val backupInvalidError: String
    val storageSection: String
    val aboutSection: String
    val appVersionLabel: String
    val offlineNotice: String
    val shortDays: Map<DayOfWeek, String>

    fun categoryDisplayName(category: CategoryEntity?): String {
        if (category == null) return unknown
        return if (language == AppLanguage.PERSIAN && category.nameFa.isNotBlank()) category.nameFa else category.name
    }

    fun groupDisplayName(groupKey: String): String = when (CategoryGroup.fromKey(groupKey)) {
        CategoryGroup.MAIN_SONG -> categoryGroupMainSong
        CategoryGroup.CALLS -> categoryGroupCalls
        CategoryGroup.OTHER -> categoryGroupOther
    }

    fun speciesDisplayName(species: SpeciesEntity): String =
        if (language == AppLanguage.PERSIAN && species.nameFa.isNotBlank()) species.nameFa else species.name
}

object EnglishStrings : AppStrings {
    override val language = AppLanguage.ENGLISH
    override val appName = "Bird Song Studio"
    override val navDashboard = "Home"
    override val navLibrary = "Library"
    override val navStudio = "Studio"
    override val navScheduler = "Schedule"
    override val navProfiles = "Birds"
    override val navHistory = "History"
    override val navSettings = "Settings"
    override val navMore = "More"
    override val save = "Save"
    override val cancel = "Cancel"
    override val delete = "Delete"
    override val edit = "Edit"
    override val close = "Close"
    override val add = "Add"
    override val duplicate = "Duplicate"
    override val rename = "Rename"
    override val search = "Search"
    override val confirm = "Confirm"
    override val ok = "OK"
    override val copySuffix = "Copy"
    override val none = "None"
    override val all = "All"
    override val favorites = "Favorites"
    override val enabled = "Enabled"
    override val disabled = "Disabled"
    override val play = "Play"
    override val pause = "Pause"
    override val resume = "Resume"
    override val stop = "Stop"
    override val emergencyStop = "Emergency Stop"
    override val next = "Next"
    override val previous = "Previous"
    override val skip = "Skip"
    override val preview = "Preview"
    override val secondsUnit = "s"
    override val minutesUnit = "min"
    override val itemsUnit = "items"
    override val unknown = "Uncategorized"
    override val missingFile = "Missing file"
    override val reimportFile = "Re-import file"
    override val removeEntry = "Remove from library"
    override val removeEntryWarning = "This removes only the library entry. Your original audio file will NOT be deleted."
    override val sortNameAsc = "Name (A–Z)"
    override val sortNameDesc = "Name (Z–A)"
    override val sortDateNewest = "Newest first"
    override val sortDateOldest = "Oldest first"
    override val sortDuration = "Longest first"
    override val dashboardTagline = "Offline acoustic sanctuary for songbird training"
    override val currentlyPlaying = "Currently Playing"
    override val nothingPlaying = "No active playback session"
    override val nextScheduled = "Next Scheduled Session"
    override val noUpcomingSchedule = "No upcoming schedule enabled"
    override val recentSequences = "Recent Sequences"
    override val noSequencesYet = "Create your first song sequence in Studio"
    override val quickActions = "Quick Actions"
    override val playNow = "Play Now"
    override val createSequence = "Create Sequence"
    override val importAudio = "Import Audio"
    override val scheduleSession = "Schedule Session"
    override val todaySessions = "Today's Sessions"
    override val todayPlaybackTime = "Played today"
    override val dailyLimitLabel = "Daily limit"
    override val libraryCountLabel = "Recordings"
    override val profilesCountLabel = "Birds"
    override val welfareTitle = "Bird Hearing & Welfare Reminder"
    override val welfareBody = "Birds have sensitive hearing. Keep playback gentle, include silence intervals, observe your bird's comfort, and adjust duration and volume to the individual species and age."
    override val welfareAcknowledge = "Got it"
    override val openStudio = "Open Studio"
    override val openLibrary = "Open Library"
    override val openProfiles = "Bird Profiles"
    override val libraryTitle = "Song Library"
    override val importSingle = "Import file"
    override val importMultiple = "Import files"
    override val manageCategories = "Categories"
    override val emptyLibraryTitle = "Your audio library is empty"
    override val emptyLibraryBody = "Import MP3, WAV, M4A, AAC, OGG, or FLAC recordings directly from your phone using the system file picker."
    override val categoryGroupMainSong = "Main song"
    override val categoryGroupCalls = "Calls"
    override val categoryGroupOther = "Other"
    override val newCategory = "New category"
    override val categoryName = "Category name"
    override val categoryGroup = "Group"
    override val displayName = "Display title"
    override val originalFilename = "Original file"
    override val description = "Description"
    override val tagsHint = "Tags (comma separated)"
    override val category = "Category"
    override val durationLabel = "Duration"
    override val fileUnavailableBanner = "This recording could not be accessed. Use Re-import to reconnect it."
    override val importedCountFormat: (Int) -> String = { n -> "Imported $n audio file(s)" }
    override val reimportSuccess = "File reconnected successfully"
    override val reimportFailed = "Could not access selected file"
    override val verifyFiles = "Verify files"
    override val studioTitle = "Sequence Studio"
    override val sequenceName = "Sequence name"
    override val emptyStudioTitle = "No sequences yet"
    override val emptyStudioBody = "Combine bird songs, calls, and natural silence intervals with custom trim, speed, pitch, repeats, and fades."
    override val addAudioItem = "Add Audio"
    override val addSilenceItem = "Add Silence"
    override val silenceLabel = "Silence"
    override val noItemsInSequence = "This sequence is empty"
    override val addItemsHint = "Add audio recordings or pure silence intervals to build your training session."
    override val overviewItems = "Items"
    override val overviewDuration = "Est. duration"
    override val overviewReps = "Total reps"
    override val overviewSilences = "Silences"
    override val indefiniteLabel = "∞"
    override val itemSettingsTitle = "Item Playback Settings"
    override val labelOverride = "Custom label (optional)"
    override val trimmingSection = "Duration & Trimming"
    override val startPosMs = "Start position (sec)"
    override val endPosMs = "End position (sec)"
    override val customDurationMs = "Max clip duration (sec)"
    override val playCompleteFile = "Reset to full file"
    override val previewSection = "Preview selected section"
    override val speedSection = "Playback Speed & Pitch"
    override val customSpeedLabel = "Speed"
    override val preservePitch = "Preserve audio pitch"
    override val preservePitchDesc = "Keep natural bird tone when changing speed"
    override val repetitionSection = "Repetition"
    override val repOnce = "Once"
    override val repCount = "Repeat count"
    override val repIndefinite = "Indefinite"
    override val repMaxDuration = "Max duration"
    override val repeatTimesLabel = "Number of repetitions"
    override val maxRepeatSecondsLabel = "Max repetition time (sec)"
    override val silenceSection = "Silence Interval"
    override val noSilence = "None"
    override val customSilenceSeconds = "Custom (sec)"
    override val silenceAfterItem = "After complete item"
    override val silenceAfterEachRep = "After each repetition"
    override val volumeSection = "Volume & Transitions"
    override val volumeLabel = "Item volume"
    override val muteItem = "Mute this item"
    override val fadeInMsLabel = "Fade-in (ms)"
    override val fadeOutMsLabel = "Fade-out (ms)"
    override val crossfadeLabel = "Allow gentle transition overlap"
    override val highVolumeWarning = "High volume warning: verify speaker distance and comfort for your bird."
    override val moveUp = "Move up"
    override val moveDown = "Move down"
    override val dragToReorder = "Drag to reorder"
    override val selectAudioTitle = "Choose Audio from Library"
    override val noAudioInLibraryPrompt = "Import audio files in Song Library first."
    override val editSequenceInfo = "Edit sequence details"
    override val deleteSequenceConfirm = "Delete this sequence? Original audio files in your library will remain untouched."
    override val nowPlayingTitle = "Now Playing"
    override val elapsedLabel = "Elapsed"
    override val remainingLabel = "Remaining"
    override val nextItemLabel = "Up next"
    override val etaLabel = "Est. finish"
    override val speedLabel = "Speed"
    override val repetitionProgress: (Int, Int?) -> String = { cur, tot -> if (tot != null) "Rep $cur / $tot" else "Rep $cur / ∞" }
    override val silenceCountdown: (String) -> String = { t -> "Silence • $t" }
    override val sessionLimitWarning = "Session exceeds your configured welfare maximum duration."
    override val schedulerTitle = "Automatic Scheduler"
    override val newSchedule = "New Schedule"
    override val editSchedule = "Edit Schedule"
    override val emptySchedulerTitle = "No scheduled sessions"
    override val emptySchedulerBody = "Schedule automated morning or afternoon playback windows using AlarmManager and the foreground audio service."
    override val scheduleName = "Schedule name"
    override val selectSequence = "Sequence"
    override val nextSequenceOptional = "Follow-up sequence (optional)"
    override val selectProfileOptional = "Bird profile (optional)"
    override val startTime = "Start time"
    override val endTime = "Finish time"
    override val sessionDurationMin = "Session duration (min)"
    override val repeatTypeLabel = "Recurrence"
    override val repeatOneTime = "One-time"
    override val repeatDaily = "Daily"
    override val repeatWeekly = "Weekly"
    override val repeatCustom = "Custom days"
    override val endModeLabel = "Stop condition"
    override val endWhenFinishes = "When sequence finishes"
    override val endAtFixedTime = "At fixed finish time"
    override val endAfterDuration = "After duration"
    override val repeatUntilEnd = "Repeat sequence until finish time"
    override val startNow = "Start now"
    override val weekdaysLabel = "Days of week"
    override val exactAlarmGranted = "Exact alarm permission active"
    override val exactAlarmMissingTitle = "Exact alarms unavailable"
    override val exactAlarmMissingBody = "Android requires permission for exact start/stop times. Without it, the app uses an inexact fallback that may shift slightly for battery savings."
    override val openExactAlarmSettings = "Grant exact alarm"
    override val batteryGuidanceTitle = "Reliability & battery settings"
    override val batteryGuidanceBody = "Some phones restrict background alarms. Set battery usage to Unrestricted for best scheduling reliability."
    override val openBatterySettings = "Battery settings"
    override val deleteScheduleConfirm = "Delete this schedule? It will immediately cancel any pending alarms."
    override val nightQuietHoursActive = "Night quiet hours enabled"
    override val needSequenceFirst = "Create a sequence in Studio before scheduling."
    override val profilesTitle = "Bird Profiles"
    override val newProfile = "Add Bird Profile"
    override val editProfile = "Edit Bird Profile"
    override val emptyProfilesTitle = "No bird profiles yet"
    override val emptyProfilesBody = "Organize sequences, schedules, preferred volume, and notes for each bird."
    override val birdName = "Bird name or ID"
    override val speciesLabel = "Species"
    override val ageLabel = "Age"
    override val notesLabel = "Notes"
    override val preferredVolumeLabel = "Preferred volume"
    override val manageSpecies = "Species"
    override val addSpecies = "Add species"
    override val speciesNameHint = "Custom species name"
    override val associatedSequences = "Sequences"
    override val associatedSchedules = "Schedules"
    override val deleteProfileConfirm = "Delete this bird profile? Associated sequences and recordings will NOT be deleted."
    override val profileOrgNote = "Profiles are organizational tools. Always adapt settings to the individual bird."
    override val historyTitle = "Playback History"
    override val emptyHistoryTitle = "No sessions recorded yet"
    override val emptyHistoryBody = "Completed, interrupted, and scheduled playback sessions appear here automatically."
    override val clearHistory = "Clear history"
    override val clearHistoryConfirm = "Delete all playback history logs?"
    override val statusCompleted = "Completed"
    override val statusInterrupted = "Interrupted"
    override val statusStoppedUser = "Stopped"
    override val statusStoppedLimit = "Welfare limit"
    override val statusSkippedNight = "Skipped (night)"
    override val statusError = "Error"
    override val filterAllDates = "All time"
    override val filterToday = "Today"
    override val filterLast7Days = "7 days"
    override val filterLast30Days = "30 days"
    override val itemsPlayedLabel = "Items played"
    override val scheduledBadge = "Scheduled"
    override val manualBadge = "Manual"
    override val settingsTitle = "Settings"
    override val languageLabel = "Language"
    override val themeLabel = "Appearance"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val themeSystem = "System"
    override val defaultsSection = "Default Playback Parameters"
    override val notificationsSection = "Notifications"
    override val enableNotifications = "Enable session notifications"
    override val notifyOnScheduleStart = "Notify when scheduled session starts"
    override val notificationPermissionButton = "Allow notifications"
    override val welfareSection = "Animal Welfare Safeguards"
    override val maxSessionDurationLabel = "Max session duration (min)"
    override val dailyPlaybackLimitLabel = "Daily playback limit (min)"
    override val highVolumeThresholdLabel = "High volume warning threshold"
    override val nightRestrictionLabel = "Block scheduled playback at night"
    override val nightStartHourLabel = "Quiet hours start"
    override val nightEndHourLabel = "Quiet hours end"
    override val backupSection = "Local Backup & Restore"
    override val exportMetadataBackup = "Export metadata ZIP"
    override val exportCompleteBackup = "Export complete ZIP (with audio)"
    override val importBackup = "Restore from ZIP"
    override val restoreConfirmTitle = "Restore Backup?"
    override val restoreMergeOption = "Merge with existing data"
    override val restoreReplaceOption = "Replace existing data"
    override val backupSuccessExport: (Int) -> String = { n -> "Backup saved ($n audio file(s) embedded)" }
    override val backupSuccessImport: (Int, Int) -> String = { s, a -> "Restored $s sequence(s) and $a embedded audio file(s)" }
    override val backupInvalidError = "Invalid or corrupted Bird Song Studio backup file."
    override val storageSection = "Local Storage Info"
    override val aboutSection = "About"
    override val appVersionLabel = "Version 1.0"
    override val offlineNotice = "All data is stored strictly on your device. No account or internet connection required."
    override val shortDays = mapOf(
        DayOfWeek.MONDAY to "Mo",
        DayOfWeek.TUESDAY to "Tu",
        DayOfWeek.WEDNESDAY to "We",
        DayOfWeek.THURSDAY to "Th",
        DayOfWeek.FRIDAY to "Fr",
        DayOfWeek.SATURDAY to "Sa",
        DayOfWeek.SUNDAY to "Su"
    )
}

object PersianStrings : AppStrings {
    override val language = AppLanguage.PERSIAN
    override val appName = "استودیو آواز پرنده"
    override val navDashboard = "خانه"
    override val navLibrary = "کتابخانه"
    override val navStudio = "استودیو"
    override val navScheduler = "زمان‌بندی"
    override val navProfiles = "پرندگان"
    override val navHistory = "تاریخچه"
    override val navSettings = "تنظیمات"
    override val navMore = "بیشتر"
    override val save = "ذخیره"
    override val cancel = "انصراف"
    override val delete = "حذف"
    override val edit = "ویرایش"
    override val close = "بستن"
    override val add = "افزودن"
    override val duplicate = "تکثیر"
    override val rename = "تغییر نام"
    override val search = "جستجو"
    override val confirm = "تأیید"
    override val ok = "باشه"
    override val copySuffix = "کپی"
    override val none = "هیچکدام"
    override val all = "همه"
    override val favorites = "علاقه‌مندی‌ها"
    override val enabled = "فعال"
    override val disabled = "غیرفعال"
    override val play = "پخش"
    override val pause = "مکث"
    override val resume = "ادامه"
    override val stop = "توقف"
    override val emergencyStop = "توقف اضطراری"
    override val next = "بعدی"
    override val previous = "قبلی"
    override val skip = "رد کردن"
    override val preview = "پیش‌شنیدن"
    override val secondsUnit = "ثانیه"
    override val minutesUnit = "دقیقه"
    override val itemsUnit = "مورد"
    override val unknown = "بدون دسته‌بندی"
    override val missingFile = "فایل در دسترس نیست"
    override val reimportFile = "انتخاب مجدد فایل"
    override val removeEntry = "حذف از کتابخانه"
    override val removeEntryWarning = "این کار فقط مورد را از کتابخانه حذف می‌کند. فایل صوتی اصلی روی گوشی شما حذف نمی‌شود."
    override val sortNameAsc = "نام (الف تا ی)"
    override val sortNameDesc = "نام (ی تا الف)"
    override val sortDateNewest = "جدیدترین"
    override val sortDateOldest = "قدیمی‌ترین"
    override val sortDuration = "طولانی‌ترین"
    override val dashboardTagline = "استودیوی آفلاین سازماندهی و پخش آواز پرندگان"
    override val currentlyPlaying = "در حال پخش"
    override val nothingPlaying = "پخش فعالی وجود ندارد"
    override val nextScheduled = "جلسه زمان‌بندی‌شده بعدی"
    override val noUpcomingSchedule = "هیچ زمان‌بندی فعالی تنظیم نشده"
    override val recentSequences = "توالی‌های اخیر"
    override val noSequencesYet = "اولین توالی خود را در استودیو بسازید"
    override val quickActions = "دسترسی سریع"
    override val playNow = "پخش فوری"
    override val createSequence = "ساخت توالی"
    override val importAudio = "افزودن صوت"
    override val scheduleSession = "زمان‌بندی جلسه"
    override val todaySessions = "جلسات امروز"
    override val todayPlaybackTime = "پخش امروز"
    override val dailyLimitLabel = "سقف روزانه"
    override val libraryCountLabel = "فایل‌ها"
    override val profilesCountLabel = "پرندگان"
    override val welfareTitle = "توصیه رفاه و شنوایی پرنده"
    override val welfareBody = "پرندگان شنوایی حساسی دارند. صدا را ملایم نگه دارید، فواصل سکوت قرار دهید، رفتار پرنده را زیر نظر داشته باشید و مدت و بلندی پخش را متناسب با گونه و سن هر پرنده تنظیم کنید."
    override val welfareAcknowledge = "متوجه شدم"
    override val openStudio = "ورود به استودیو"
    override val openLibrary = "باز کردن کتابخانه"
    override val openProfiles = "پروفایل پرندگان"
    override val libraryTitle = "کتابخانه آواز"
    override val importSingle = "افزودن یک فایل"
    override val importMultiple = "افزودن چند فایل"
    override val manageCategories = "دسته‌بندی‌ها"
    override val emptyLibraryTitle = "کتابخانه صوتی خالی است"
    override val emptyLibraryBody = "فایل‌های MP3، WAV، M4A، AAC، OGG یا FLAC را با انتخاب‌گر سیستم از گوشی خود اضافه کنید."
    override val categoryGroupMainSong = "آواز اصلی"
    override val categoryGroupCalls = "صداها و نداها"
    override val categoryGroupOther = "سایر"
    override val newCategory = "دسته جدید"
    override val categoryName = "نام دسته"
    override val categoryGroup = "گروه"
    override val displayName = "عنوان نمایشی"
    override val originalFilename = "نام فایل اصلی"
    override val description = "توضیحات"
    override val tagsHint = "برچسب‌ها (جدا شده با ویرگول)"
    override val category = "دسته‌بندی"
    override val durationLabel = "مدت"
    override val fileUnavailableBanner = "دسترسی به این فایل امکان‌پذیر نیست. برای اتصال مجدد گزینه انتخاب مجدد فایل را بزنید."
    override val importedCountFormat: (Int) -> String = { n -> "$n فایل صوتی اضافه شد" }
    override val reimportSuccess = "فایل با موفقیت دوباره متصل شد"
    override val reimportFailed = "دسترسی به فایل انتخاب‌شده ممکن نشد"
    override val verifyFiles = "بررسی فایل‌ها"
    override val studioTitle = "استودیو توالی"
    override val sequenceName = "نام توالی"
    override val emptyStudioTitle = "هنوز توالی نساخته‌اید"
    override val emptyStudioBody = "آوازها، صداها و فواصل سکوت را با تنظیم برش، سرعت، زیروبمی، تکرار و محو صدا ترکیب کنید."
    override val addAudioItem = "افزودن صوت"
    override val addSilenceItem = "افزودن سکوت"
    override val silenceLabel = "سکوت"
    override val noItemsInSequence = "این توالی خالی است"
    override val addItemsHint = "برای ساخت جلسه تمرین، فایل صوتی یا فاصله سکوت اضافه کنید."
    override val overviewItems = "تعداد"
    override val overviewDuration = "مدت تخمینی"
    override val overviewReps = "کل تکرار"
    override val overviewSilences = "سکوت‌ها"
    override val indefiniteLabel = "∞"
    override val itemSettingsTitle = "تنظیمات پخش آیتم"
    override val labelOverride = "عنوان سفارشی (اختیاری)"
    override val trimmingSection = "مدت و برش"
    override val startPosMs = "زمان شروع (ثانیه)"
    override val endPosMs = "زمان پایان (ثانیه)"
    override val customDurationMs = "حداکثر مدت پخش (ثانیه)"
    override val playCompleteFile = "بازگشت به کل فایل"
    override val previewSection = "پیش‌شنیدن بخش انتخاب‌شده"
    override val speedSection = "سرعت پخش و زیروبمی"
    override val customSpeedLabel = "سرعت"
    override val preservePitch = "حفظ زیروبمی طبیعی صدا"
    override val preservePitchDesc = "ثابت نگه داشتن تُن صدای پرنده هنگام تغییر سرعت"
    override val repetitionSection = "تکرار"
    override val repOnce = "یک بار"
    override val repCount = "تعداد مشخص"
    override val repIndefinite = "نامحدود"
    override val repMaxDuration = "حداکثر زمان"
    override val repeatTimesLabel = "تعداد دفعات تکرار"
    override val maxRepeatSecondsLabel = "حداکثر مدت تکرار (ثانیه)"
    override val silenceSection = "فاصله سکوت"
    override val noSilence = "بدون سکوت"
    override val customSilenceSeconds = "سفارشی (ثانیه)"
    override val silenceAfterItem = "پس از پایان کل آیتم"
    override val silenceAfterEachRep = "پس از هر تکرار"
    override val volumeSection = "بلندی صدا و انتقال"
    override val volumeLabel = "صدای آیتم"
    override val muteItem = "بی‌صدا کردن این آیتم"
    override val fadeInMsLabel = "محو ورودی (میلی‌ثانیه)"
    override val fadeOutMsLabel = "محو خروجی (میلی‌ثانیه)"
    override val crossfadeLabel = "اجازه هم‌پوشانی ملایم"
    override val highVolumeWarning = "هشدار صدای زیاد: فاصله بلندگو و آرامش پرنده را بررسی کنید."
    override val moveUp = "انتقال به بالا"
    override val moveDown = "انتقال به پایین"
    override val dragToReorder = "کشیدن برای جابه‌جایی"
    override val selectAudioTitle = "انتخاب صوت از کتابخانه"
    override val noAudioInLibraryPrompt = "ابتدا در کتابخانه آواز فایل صوتی اضافه کنید."
    override val editSequenceInfo = "ویرایش مشخصات توالی"
    override val deleteSequenceConfirm = "این توالی حذف شود؟ فایل‌های صوتی اصلی در کتابخانه باقی می‌مانند."
    override val nowPlayingTitle = "در حال پخش"
    override val elapsedLabel = "سپری‌شده"
    override val remainingLabel = "باقی‌مانده"
    override val nextItemLabel = "مورد بعدی"
    override val etaLabel = "پایان تخمینی"
    override val speedLabel = "سرعت"
    override val repetitionProgress: (Int, Int?) -> String = { cur, tot -> if (tot != null) "تکرار $cur از $tot" else "تکرار $cur از ∞" }
    override val silenceCountdown: (String) -> String = { t -> "سکوت • $t" }
    override val sessionLimitWarning = "مدت جلسه از سقف رفاهی تنظیم‌شده بیشتر است."
    override val schedulerTitle = "زمان‌بندی خودکار"
    override val newSchedule = "زمان‌بندی جدید"
    override val editSchedule = "ویرایش زمان‌بندی"
    override val emptySchedulerTitle = "جلسه زمان‌بندی‌شده‌ای نیست"
    override val emptySchedulerBody = "جلسات صبحگاهی یا عصرگاهی را با AlarmManager و سرویس پیش‌زمینه به‌صورت خودکار اجرا کنید."
    override val scheduleName = "نام زمان‌بندی"
    override val selectSequence = "توالی"
    override val nextSequenceOptional = "توالی بعدی (اختیاری)"
    override val selectProfileOptional = "پروفایل پرنده (اختیاری)"
    override val startTime = "زمان شروع"
    override val endTime = "زمان پایان"
    override val sessionDurationMin = "مدت جلسه (دقیقه)"
    override val repeatTypeLabel = "تکرار برنامه"
    override val repeatOneTime = "یک بار"
    override val repeatDaily = "روزانه"
    override val repeatWeekly = "هفتگی"
    override val repeatCustom = "روزهای دلخواه"
    override val endModeLabel = "شرط توقف"
    override val endWhenFinishes = "پس از پایان توالی"
    override val endAtFixedTime = "در ساعت پایان مشخص"
    override val endAfterDuration = "پس از مدت مشخص"
    override val repeatUntilEnd = "تکرار توالی تا ساعت پایان"
    override val startNow = "شروع فوری"
    override val weekdaysLabel = "روزهای هفته"
    override val exactAlarmGranted = "مجوز آلارم دقیق فعال است"
    override val exactAlarmMissingTitle = "آلارم دقیق در دسترس نیست"
    override val exactAlarmMissingBody = "اندروید برای زمان‌بندی دقیق نیاز به مجوز دارد. بدون این مجوز از حالت تقریبی استفاده می‌شود که ممکن است کمی جابه‌جا شود."
    override val openExactAlarmSettings = "فعال‌سازی آلارم دقیق"
    override val batteryGuidanceTitle = "پایداری و تنظیمات باتری"
    override val batteryGuidanceBody = "برخی گوشی‌ها آلارم‌های پس‌زمینه را محدود می‌کنند. برای اطمینان بیشتر حالت باتری را روی بدون محدودیت بگذارید."
    override val openBatterySettings = "تنظیمات باتری"
    override val deleteScheduleConfirm = "این زمان‌بندی حذف شود؟ آلارم‌های آینده آن لغو خواهد شد."
    override val nightQuietHoursActive = "محدودیت ساعات شب فعال است"
    override val needSequenceFirst = "ابتدا در استودیو یک توالی ایجاد کنید."
    override val profilesTitle = "پروفایل پرندگان"
    override val newProfile = "افزودن پروفایل پرنده"
    override val editProfile = "ویرایش پروفایل پرنده"
    override val emptyProfilesTitle = "هنوز پروفایلی ثبت نشده"
    override val emptyProfilesBody = "توالی‌ها، زمان‌بندی‌ها، صدای ترجیحی و یادداشت هر پرنده را جداگانه مدیریت کنید."
    override val birdName = "نام یا شناسه پرنده"
    override val speciesLabel = "گونه"
    override val ageLabel = "سن"
    override val notesLabel = "یادداشت‌ها"
    override val preferredVolumeLabel = "بلندی صدای ترجیحی"
    override val manageSpecies = "گونه‌ها"
    override val addSpecies = "افزودن گونه"
    override val speciesNameHint = "نام گونه جدید"
    override val associatedSequences = "توالی‌ها"
    override val associatedSchedules = "زمان‌بندی‌ها"
    override val deleteProfileConfirm = "این پروفایل حذف شود؟ توالی‌ها و فایل‌های مرتبط حذف نخواهند شد."
    override val profileOrgNote = "پروفایل‌ها ابزار سازماندهی هستند. تنظیمات را همیشه متناسب با شرایط هر پرنده انتخاب کنید."
    override val historyTitle = "تاریخچه پخش"
    override val emptyHistoryTitle = "هنوز جلسه‌ای ثبت نشده"
    override val emptyHistoryBody = "جلسات تکمیل‌شده، متوقف‌شده و زمان‌بندی‌شده به‌صورت خودکار اینجا ثبت می‌شوند."
    override val clearHistory = "پاک کردن تاریخچه"
    override val clearHistoryConfirm = "همه رکوردهای تاریخچه پخش حذف شوند؟"
    override val statusCompleted = "تکمیل‌شده"
    override val statusInterrupted = "متوقف/قطع‌شده"
    override val statusStoppedUser = "توقف دستی"
    override val statusStoppedLimit = "سقف رفاهی"
    override val statusSkippedNight = "رد شده (شب)"
    override val statusError = "خطا"
    override val filterAllDates = "همه زمان‌ها"
    override val filterToday = "امروز"
    override val filterLast7Days = "۷ روز اخیر"
    override val filterLast30Days = "۳۰ روز اخیر"
    override val itemsPlayedLabel = "تعداد پخش‌شده"
    override val scheduledBadge = "زمان‌بندی‌شده"
    override val manualBadge = "دستی"
    override val settingsTitle = "تنظیمات"
    override val languageLabel = "زبان"
    override val themeLabel = "پوسته ظاهری"
    override val themeLight = "روشن"
    override val themeDark = "تیره"
    override val themeSystem = "مطابق سیستم"
    override val defaultsSection = "پیش‌فرض‌های پخش"
    override val notificationsSection = "اعلان‌ها"
    override val enableNotifications = "فعال‌سازی اعلان جلسات"
    override val notifyOnScheduleStart = "اعلان هنگام شروع جلسه زمان‌بندی‌شده"
    override val notificationPermissionButton = "اعطای مجوز اعلان"
    override val welfareSection = "حفاظت و رفاه حیوانات"
    override val maxSessionDurationLabel = "حداکثر مدت هر جلسه (دقیقه)"
    override val dailyPlaybackLimitLabel = "سقف پخش روزانه (دقیقه)"
    override val highVolumeThresholdLabel = "آستانه هشدار صدای زیاد"
    override val nightRestrictionLabel = "مسدودسازی پخش خودکار در شب"
    override val nightStartHourLabel = "شروع ساعات سکوت"
    override val nightEndHourLabel = "پایان ساعات سکوت"
    override val backupSection = "پشتیبان‌گیری و بازیابی محلی"
    override val exportMetadataBackup = "خروجی ZIP متادیتا"
    override val exportCompleteBackup = "خروجی ZIP کامل (با فایل‌های صوتی)"
    override val importBackup = "بازیابی از فایل ZIP"
    override val restoreConfirmTitle = "بازیابی نسخه پشتیبان؟"
    override val restoreMergeOption = "ادغام با داده‌های فعلی"
    override val restoreReplaceOption = "جایگزینی کل داده‌ها"
    override val backupSuccessExport: (Int) -> String = { n -> "فایل پشتیبان ذخیره شد ($n فایل صوتی شامل شده)" }
    override val backupSuccessImport: (Int, Int) -> String = { s, a -> "$s توالی و $a فایل صوتی بازیابی شد" }
    override val backupInvalidError = "فایل پشتیبان نامعتبر یا خراب است."
    override val storageSection = "اطلاعات حافظه محلی"
    override val aboutSection = "درباره برنامه"
    override val appVersionLabel = "نسخه ۱.۰"
    override val offlineNotice = "تمام داده‌ها فقط روی دستگاه شما ذخیره می‌شوند و نیازی به اینترنت یا حساب کاربری نیست."
    override val shortDays = mapOf(
        DayOfWeek.MONDAY to "د",
        DayOfWeek.TUESDAY to "س",
        DayOfWeek.WEDNESDAY to "چ",
        DayOfWeek.THURSDAY to "پ",
        DayOfWeek.FRIDAY to "ج",
        DayOfWeek.SATURDAY to "ش",
        DayOfWeek.SUNDAY to "ی"
    )
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.ENGLISH -> EnglishStrings
    AppLanguage.PERSIAN -> PersianStrings
}
