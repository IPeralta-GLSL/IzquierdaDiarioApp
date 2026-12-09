package com.laizquierdadiario.feed.util

import java.util.concurrent.TimeUnit

object TimeAgo {

    fun format(publishedAt: Long): String {
        if (publishedAt <= 0L) return ""
        val diff = System.currentTimeMillis() - publishedAt
        if (diff < 0L) return "ahora"
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff)
        val days = TimeUnit.MILLISECONDS.toDays(diff)
        return when {
            minutes < 1L -> "ahora"
            minutes < 60L -> "hace $minutes min"
            hours < 24L -> "hace $hours h"
            days < 7L -> "hace $days d"
            days < 30L -> {
                val weeks = days / 7L
                if (weeks == 1L) "hace 1 sem" else "hace $weeks sem"
            }
            days < 365L -> {
                val months = days / 30L
                if (months == 1L) "hace 1 mes" else "hace $months meses"
            }
            else -> {
                val years = days / 365L
                if (years == 1L) "hace 1 año" else "hace $years años"
            }
        }
    }
}
