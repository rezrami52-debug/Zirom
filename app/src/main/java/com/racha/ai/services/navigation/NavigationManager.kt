package com.racha.ai.services.navigation

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

object NavigationManager {

    fun isNavigationRequest(text: String): Boolean {
        val lower = text.lowercase()

        val navigationWords = listOf(
            "ملاحة",
            "الملاحة",
            "خذيني",
            "خذني",
            "أوصليني",
            "أوصلني",
            "دليني",
            "دلني",
            "وجهيني",
            "وجهني",
            "روحي بيا",
            "روح بي",
            "كيف اذهب",
            "كيف أذهب",
            "كيف امشي",
            "كيف أمشي",
            "كيف اوصل",
            "كيف أوصل",
            "من موقعي إلى",
            "من موقعي الى",
            "من مكاني إلى",
            "من مكاني الى",
            "طريق إلى",
            "طريق ل",
            "اذهب إلى",
            "إذهب إلى",
            "امشي إلى",
            "مشيني إلى",
            "أقرب طريق",
            "الطريق المعبد",
            "طريق معبد",
            "طريق رئيسي",
            "طريق عام",
            "طريق فلاحي",
            "طريق فرعي"
        )

        return navigationWords.any { lower.contains(it) }
    }

    suspend fun handleRequest(
        context: Context,
        text: String
    ): String? {
        if (!isNavigationRequest(text)) return null

        return if (isNearestRoadRequest(text)) {
            openNearestMainRoad(context)
        } else {
            val destination = extractDestination(text)

            if (destination.isBlank()) {
                "إلى أين تريد أن أوجهك يا رمزي؟"
            } else {
                openNavigationTo(context, destination)
            }
        }
    }

    private fun isNearestRoadRequest(text: String): Boolean {
        val lower = text.lowercase()

        return lower.contains("أقرب طريق") ||
            lower.contains("اقرب طريق") ||
            lower.contains("الطريق المعبد") ||
            lower.contains("طريق معبد") ||
            lower.contains("الطريق الرئيسي") ||
            lower.contains("طريق رئيسي") ||
            lower.contains("الخروج من الطريق الفلاحي") ||
            lower.contains("الخروج من الطريق الفرعي") ||
            lower.contains("اخرجني من الطريق")
    }

    private fun extractDestination(text: String): String {
        var result = text.trim()

        val prefixes = listOf(
            "خذيني إلى",
            "خذني إلى",
            "أوصليني إلى",
            "أوصلني إلى",
            "دليني إلى",
            "دلني إلى",
            "وجهيني إلى",
            "وجهني إلى",
            "اذهب إلى",
            "إذهب إلى",
            "امشي إلى",
            "مشيني إلى",
            "روحي بيا إلى",
            "روح بي إلى",
            "كيف اذهب إلى",
            "كيف أذهب إلى",
            "كيف امشي إلى",
            "كيف أمشي إلى",
            "كيف اوصل إلى",
            "كيف أوصل إلى",
            "من موقعي إلى",
            "من موقعي الى",
            "من مكاني إلى",
            "من مكاني الى",
            "ملاحة إلى",
            "الملاحة إلى",
            "طريق إلى",
            "طريق ل"
        )

        for (prefix in prefixes) {
            if (result.startsWith(prefix, ignoreCase = true)) {
                result = result.removePrefixIgnoreCase(prefix).trim()
                break
            }
        }

        result = result
            .replace(
                Regex(
                    "(?i)^(افتحي|افتح|شغلي|شغّل|شغل|شغّلي|ابدئي|ابدأ)\\s+(الملاحة|الخريطة|الخارطة)\\s*"
                ),
                ""
            )
            .replace(
                Regex("(?i)^(كيف\\s+)?(اذهب|إذهب|امشي|أمشي|اوصل|أوصل)\\s+(إلى|الى)\\s+"),
                ""
            )
            .replace(
                Regex("(?i)^(من\\s+)?(موقعي|مكاني)\\s+(إلى|الى)\\s+"),
                ""
            )
            .trim()

        return result
            .removeSuffix("يا رمزي")
            .removeSuffix("رمزي")
            .trim()
    }

    private suspend fun openNearestMainRoad(context: Context): String {
        return startLocalNavigation(context, "أقرب طريق معبد أو طريق رئيسي")
    }

    private fun openNavigationTo(
        context: Context,
        destination: String
    ): String {
        return startLocalNavigation(context, destination)
    }

    private fun startLocalNavigation(context: Context, destination: String): String {
        return try {
            OfflineNavigationSession.start(destination)
            OfflineNavigationSession.setRouteStatus(ready = false, mapDataReady = false)
            val serviceIntent = Intent(context, OfflineNavigationService::class.java).apply {
                action = OfflineNavigationService.ACTION_START
                putExtra(OfflineNavigationService.EXTRA_DESTINATION, destination)
            }
            ContextCompat.startForegroundService(context, serviceIntent)
            "بدأت جلسة الملاحة المحلية إلى $destination."
        } catch (error: Exception) {
            OfflineNavigationSession.stop()
            "تعذر بدء الملاحة المحلية: ${error.message ?: "خطأ غير معروف"}"
        }
    }

    private fun String.removePrefixIgnoreCase(prefix: String): String {
        return if (startsWith(prefix, ignoreCase = true)) {
            substring(prefix.length)
        } else {
            this
        }
    }
}
