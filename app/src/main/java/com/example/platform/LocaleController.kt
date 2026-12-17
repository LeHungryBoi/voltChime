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
