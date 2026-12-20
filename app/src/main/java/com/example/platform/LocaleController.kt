package com.example.platform

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.example.data.SettingsRepository
import com.example.domain.AppLanguage
import java.util.Locale

/**
 * Applies per-app language strictly among EN, ZH_CN, and ZH_TW.
 * Uses Android's native LocaleManager on API 33+ and a ConfigurationContext wrapper on API 24-32.
 */
object LocaleController {

  /**
   * Resolves the language the platform is actually rendering.
   *
   * API 33+: the first supported tag in [LocaleManager.getApplicationLocales] when a per-app
   * locale is set; otherwise the effective resource configuration locale (so a Chinese system
   * with no per-app locale reports ZH_CN / ZH_TW instead of the English storage default).
   * API 24-32: the cached boot locale tag when present; otherwise the effective resource
   * configuration locale. Unsupported system locales map to EN because resources fall back to
   * the default English strings.
   */
  fun currentLanguage(context: Context): AppLanguage {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val manager = context.getSystemService(LocaleManager::class.java)
      val appLocales = manager?.applicationLocales
      if (appLocales != null && appLocales.size() > 0) {
        return resolveFirstSupported(appLocales) ?: AppLanguage.EN
      }
    } else {
      val cached = SettingsRepository.readCachedLocaleTag(context.applicationContext)
      if (!cached.isNullOrBlank()) {
        return AppLanguage.fromTag(cached)
      }
    }
    return resolveFirstSupported(context.resources.configuration.locales) ?: AppLanguage.EN
  }

  private fun resolveFirstSupported(locales: LocaleList): AppLanguage? {
    for (index in 0 until locales.size()) {
      val locale: Locale = locales.get(index)
      when (locale.language.lowercase(Locale.ROOT)) {
        "zh", "en" -> return AppLanguage.fromTag(locale.toLanguageTag())
      }
    }
    return null
  }

  /**
   * Applies [language] at runtime. Returns true if the caller Activity should call recreate()
   * (needed on API 24-32; on API 33+ the platform recreates automatically).
   */
  fun applyLanguage(context: Context, language: AppLanguage): Boolean {
    SettingsRepository.writeCachedLocaleTag(context.applicationContext, language.tag)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val manager = context.getSystemService(LocaleManager::class.java)
      manager.applicationLocales = LocaleList.forLanguageTags(language.tag)
      false
    } else {
      true
    }
  }

  /**
   * Wraps [base] in the stored locale configuration for API 24-32 or background services.
   */
  fun wrapContextForSavedLocale(base: Context): Context {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
    val cached = SettingsRepository.readCachedLocaleTag(base) ?: return base
    return wrapContext(base, AppLanguage.fromTag(cached))
  }

  fun wrapContext(base: Context, language: AppLanguage): Context {
    val locale = Locale.forLanguageTag(language.tag)
    val config = Configuration(base.resources.configuration)
    config.setLocale(locale)
    config.setLocales(LocaleList(locale))
    return base.createConfigurationContext(config)
  }
}
