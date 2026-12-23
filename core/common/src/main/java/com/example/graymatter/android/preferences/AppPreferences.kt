package com.example.graymatter.android.preferences

import android.app.LocaleManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.LocaleList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class AppTheme {
    LIGHT, DARK, SYSTEM
}

enum class AppLanguage(
    val tag: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean = false
) {
    SYSTEM("system", "System Default", "Follow device language"),
    ENGLISH("en", "English", "English"),
    SPANISH("es", "Español", "Spanish"),
    FRENCH("fr", "Français", "French"),
    GERMAN("de", "Deutsch", "German"),
    ITALIAN("it", "Italiano", "Italian"),
    PORTUGUESE("pt", "Português", "Portuguese"),
    PORTUGUESE_BR("pt-BR", "Português (Brasil)", "Portuguese (Brazil)"),
    RUSSIAN("ru", "Русский", "Russian"),
    CHINESE_SIMPLIFIED("zh-CN", "简体中文", "Chinese (Simplified)"),
    CHINESE_TRADITIONAL("zh-TW", "繁體中文", "Chinese (Traditional)"),
    JAPANESE("ja", "日本語", "Japanese"),
    KOREAN("ko", "한국어", "Korean"),
    HINDI("hi", "हिन्दी", "Hindi"),
    URDU("ur", "اردو", "Urdu", isRtl = true),
    ARABIC("ar", "العربية", "Arabic", isRtl = true),
    PERSIAN("fa", "فارسی", "Persian", isRtl = true),
    HEBREW("he", "עברית", "Hebrew", isRtl = true),
    TURKISH("tr", "Türkçe", "Turkish"),
    DUTCH("nl", "Nederlands", "Dutch"),
    POLISH("pl", "Polski", "Polish"),
    SWEDISH("sv", "Svenska", "Swedish"),
    INDONESIAN("id", "Bahasa Indonesia", "Indonesian"),
    VIETNAMESE("vi", "Tiếng Việt", "Vietnamese"),
    THAI("th", "ไทย", "Thai"),
    BENGALI("bn", "বাংলা", "Bengali"),
    TAMIL("ta", "தமிழ்", "Tamil"),
    UKRAINIAN("uk", "Українська", "Ukrainian"),
    GREEK("el", "Ελληνικά", "Greek"),
    CZECH("cs", "Čeština", "Czech"),
    ROMANIAN("ro", "Română", "Romanian"),
    MALAY("ms", "Bahasa Melayu", "Malay");

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            if (tag.isNullOrBlank() || tag == SYSTEM.tag) return SYSTEM
            return entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) }
                ?: entries.firstOrNull { it != SYSTEM && tag.startsWith(it.tag.substringBefore("-"), ignoreCase = true) }
                ?: ENGLISH
        }
    }
}

class AppPreferences private constructor(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("graymatter_app_prefs", Context.MODE_PRIVATE)


    var recentTopicColorsList: List<String>
        get() {
            val str = prefs.getString("recent_topic_colors", "") ?: ""
            return if (str.isEmpty()) emptyList() else str.split(",")
        }
        set(value) {
            prefs.edit().putString("recent_topic_colors", value.joinToString(",")).apply()
            _recentTopicColorsState.value = value
        }
        
    private val _recentTopicColorsState = MutableStateFlow(recentTopicColorsList)
    val recentTopicColors: StateFlow<List<String>> = _recentTopicColorsState.asStateFlow()
    
    fun addRecentTopicColor(hexColor: String) {
        val current = recentTopicColorsList.toMutableList()
        current.remove(hexColor)
        current.add(0, hexColor)
        while(current.size > 18) {
            current.removeLast()
        }
        recentTopicColorsList = current
    }

    var appTheme: AppTheme
        get() {
            val themeString = prefs.getString("app_theme", AppTheme.SYSTEM.name) ?: AppTheme.SYSTEM.name
            return try {
                AppTheme.valueOf(themeString)
            } catch (e: IllegalArgumentException) {
                AppTheme.SYSTEM
            }
        }
        set(value) {
            prefs.edit().putString("app_theme", value.name).apply()
            _themeState.value = value
        }

    private val _themeState = MutableStateFlow(appTheme)
    val themeState: StateFlow<AppTheme> = _themeState.asStateFlow()

    var appLanguage: AppLanguage
        get() {
            val tag = prefs.getString("app_language", AppLanguage.SYSTEM.tag)
            return AppLanguage.fromTag(tag)
        }
        set(value) {
            prefs.edit().putString("app_language", value.tag).apply()
            _languageState.value = value
        }

    private val _languageState = MutableStateFlow(appLanguage)
    val languageState: StateFlow<AppLanguage> = _languageState.asStateFlow()

    fun resolveEffectiveLanguage(context: Context): AppLanguage {
        val selected = appLanguage
        if (selected != AppLanguage.SYSTEM) return selected
        return try {
            val systemLocale = context.resources.configuration.locales[0]
            val resolved = AppLanguage.fromTag(systemLocale.toLanguageTag())
            if (resolved == AppLanguage.SYSTEM) AppLanguage.ENGLISH else resolved
        } catch (_: Exception) {
            AppLanguage.ENGLISH
        }
    }

    fun applyAppLocale(context: Context, language: AppLanguage) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val localeManager = context.getSystemService(LocaleManager::class.java)
                localeManager?.applicationLocales = if (language == AppLanguage.SYSTEM) {
                    LocaleList.getEmptyLocaleList()
                } else {
                    LocaleList.forLanguageTags(language.tag)
                }
            } else {
                val locale = if (language == AppLanguage.SYSTEM) {
                    Locale.getDefault()
                } else {
                    Locale.forLanguageTag(language.tag)
                }
                Locale.setDefault(locale)
            }
        } catch (_: Exception) {
            // Keep running safely on devices without LocaleManager support
        }
    }

    var isKeepScreenAwakeEnabled: Boolean
        get() = prefs.getBoolean("keep_screen_awake", true) // Default is ON per user request
        set(value) {
            prefs.edit().putBoolean("keep_screen_awake", value).apply()
            _keepScreenAwakeState.value = value
        }

    private val _keepScreenAwakeState = MutableStateFlow(isKeepScreenAwakeEnabled)
    val keepScreenAwakeState: StateFlow<Boolean> = _keepScreenAwakeState.asStateFlow()

    var isConfirmBeforeDeleteEnabled: Boolean
        get() = prefs.getBoolean("confirm_before_delete", true)
        set(value) {
            prefs.edit().putBoolean("confirm_before_delete", value).apply()
        }

    var defaultPdfTheme: String
        get() = prefs.getString("default_pdf_theme", "daylight") ?: "daylight"
        set(value) {
            prefs.edit().putString("default_pdf_theme", value).apply()
        }

    var lookupUrl: String
        get() = prefs.getString("lookup_url", "https://duckduckgo.com/?q=") ?: "https://duckduckgo.com/?q="
        set(value) {
            prefs.edit().putString("lookup_url", value).apply()
        }

    var hasSeenTutorial: Boolean
        get() = prefs.getBoolean("has_seen_tutorial", false)
        set(value) {
            prefs.edit().putBoolean("has_seen_tutorial", value).apply()
        }

    var librarySortOption: String
        get() = prefs.getString("library_sort_option", "CUSTOM") ?: "CUSTOM"
        set(value) = prefs.edit().putString("library_sort_option", value).apply()

    var libraryGroupOption: String
        get() = prefs.getString("library_group_option", "NONE") ?: "NONE"
        set(value) = prefs.edit().putString("library_group_option", value).apply()

    fun getTopicSortOption(topicId: String): String {
        return prefs.getString("topic_sort_$topicId", "DATE_MODIFIED") ?: "DATE_MODIFIED"
    }

    fun setTopicSortOption(topicId: String, value: String) {
        prefs.edit().putString("topic_sort_$topicId", value).apply()
    }

    fun getTopicGroupOption(topicId: String): String {
        return prefs.getString("topic_group_$topicId", "NONE") ?: "NONE"
    }

    fun setTopicGroupOption(topicId: String, value: String) {
        prefs.edit().putString("topic_group_$topicId", value).apply()
    }

    companion object {
        @Volatile
        private var INSTANCE: AppPreferences? = null

        fun getInstance(context: Context): AppPreferences {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppPreferences(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
