package com.example.core

import com.example.domain.PhoneActionPlan
import com.example.domain.PhoneActionType
import com.example.domain.PlannedPhoneAction

/**
 * Deterministic instant-dispatch parser for common English & Hinglish phone control commands.
 * Provides zero-latency execution for direct system commands and supports offline local LLM mode.
 */
object PhoneCommandFastParser {

    fun tryFastParse(rawCommand: String): PhoneActionPlan? {
        val cmd = rawCommand.trim()
        val lower = cmd.lowercase()

        // Smart Hinglish/English YouTube search (supports compound phrases like "YouTube kholo aur ... search karo")
        if ("youtube" in lower && ("search" in lower || "play" in lower || "chalao" in lower || "baja" in lower)) {
            val ytQuery = cmd
                .replace(Regex("(?i)\\b(youtube|on youtube|youtube par|youtube pe|youtube mein|youtube me|kholo|open|karo|and|aur|search|play|chalao|bajao)\\b"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (ytQuery.isNotBlank()) {
                return PhoneActionPlan(
                    shouldReplyInChat = false,
                    summaryForBoss = "Searching '$ytQuery' on YouTube, Boss.",
                    actions = listOf(PlannedPhoneAction(PhoneActionType.YOUTUBE_SEARCH, target = ytQuery))
                )
            }
        }

        // Only short-circuit unambiguous single-intent device commands; let other complex/compound prompts go to AI planner.
        val isCompound = " and " in lower || " aur " in lower || "," in lower
        if (isCompound) return null

        return when {
            lower in setOf("back", "back jao", "go back", "piche jao") ->
                plan("Navigating back, Boss.", PhoneActionType.GLOBAL_BACK)

            lower in setOf("home", "home jao", "go home", "home screen") ->
                plan("Returning to home screen, Boss.", PhoneActionType.GLOBAL_HOME)

            lower in setOf("recents", "recent apps", "recent apps kholo") ->
                plan("Opening recent applications, Boss.", PhoneActionType.GLOBAL_RECENTS)

            "notification" in lower && ("open" in lower || "kholo" in lower || "show" in lower) ->
                plan("Opening notifications, Boss.", PhoneActionType.GLOBAL_NOTIFICATIONS)

            "quick settings" in lower ->
                plan("Opening quick settings, Boss.", PhoneActionType.GLOBAL_QUICK_SETTINGS)

            "screenshot" in lower ->
                plan("Capturing screenshot, Boss.", PhoneActionType.TAKE_SCREENSHOT)

            "lock screen" in lower || "phone lock" in lower || "screen lock" in lower ->
                plan("Locking screen, Boss.", PhoneActionType.LOCK_SCREEN)

            lower in setOf("scroll down", "niche scroll karo", "neeche scroll karo", "swipe up") ->
                plan("Scrolling down, Boss.", PhoneActionType.SCROLL_DOWN)

            lower in setOf("scroll up", "upar scroll karo", "oopar scroll karo", "swipe down") ->
                plan("Scrolling up, Boss.", PhoneActionType.SCROLL_UP)

            ("torch" in lower || "flashlight" in lower || "flash" in lower) &&
                ("on" in lower || "chalu" in lower || "jala" in lower) ->
                plan("Flashlight engaged, Boss.", PhoneActionType.TORCH_ON)

            ("torch" in lower || "flashlight" in lower || "flash" in lower) &&
                ("off" in lower || "band" in lower || "bujha" in lower) ->
                plan("Flashlight disengaged, Boss.", PhoneActionType.TORCH_OFF)

            ("volume" in lower || "awaz" in lower || "sound" in lower) &&
                ("up" in lower || "badhao" in lower || "increase" in lower || "tez" in lower) ->
                plan("Increasing media volume, Boss.", PhoneActionType.VOLUME_UP)

            ("volume" in lower || "awaz" in lower || "sound" in lower) &&
                ("down" in lower || "kam" in lower || "decrease" in lower || "ghatao" in lower) ->
                plan("Lowering media volume, Boss.", PhoneActionType.VOLUME_DOWN)

            "mute" in lower || "silent" in lower ->
                plan("Muting media audio, Boss.", PhoneActionType.VOLUME_MUTE)

            "next song" in lower || "next track" in lower || "agla gana" in lower ->
                plan("Skipping to next track, Boss.", PhoneActionType.MEDIA_NEXT)

            "previous song" in lower || "previous track" in lower || "pichla gana" in lower ->
                plan("Returning to previous track, Boss.", PhoneActionType.MEDIA_PREVIOUS)

            lower in setOf("pause", "play", "pause music", "play music", "gana roko", "gana chalao") ->
                plan("Toggling media playback, Boss.", PhoneActionType.MEDIA_PLAY_PAUSE)

            lower.startsWith("tap ") || lower.startsWith("click ") -> {
                val target = cmd.substringAfter(" ").trim()
                if (target.isNotBlank()) {
                    PhoneActionPlan(
                        shouldReplyInChat = false,
                        summaryForBoss = "Tapping '$target', Boss.",
                        actions = listOf(PlannedPhoneAction(PhoneActionType.TAP_TEXT, target = target))
                    )
                } else null
            }

            lower.startsWith("type ") -> {
                val text = cmd.substringAfter(" ").trim()
                if (text.isNotBlank()) {
                    PhoneActionPlan(
                        shouldReplyInChat = false,
                        summaryForBoss = "Typing input text, Boss.",
                        actions = listOf(PlannedPhoneAction(PhoneActionType.TYPE_TEXT, target = text))
                    )
                } else null
            }

            (lower.startsWith("open ") || lower.endsWith(" kholo") || lower.endsWith(" open karo")) &&
                "youtube" !in lower && "setting" !in lower && "wifi" !in lower && "bluetooth" !in lower -> {
                val cleaned = lower
                    .removePrefix("open ")
                    .removeSuffix(" kholo")
                    .removeSuffix(" open karo")
                    .trim()
                if (cleaned.isNotBlank() && cleaned.split(" ").size <= 3) {
                    PhoneActionPlan(
                        shouldReplyInChat = false,
                        summaryForBoss = "Launching $cleaned, Boss.",
                        actions = listOf(PlannedPhoneAction(PhoneActionType.LAUNCH_APP, target = cleaned))
                    )
                } else null
            }

            else -> null
        }
    }

    private fun plan(summary: String, type: PhoneActionType) = PhoneActionPlan(
        shouldReplyInChat = false,
        summaryForBoss = summary,
        actions = listOf(PlannedPhoneAction(type))
    )
}
