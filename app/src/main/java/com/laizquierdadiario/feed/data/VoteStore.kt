package com.laizquierdadiario.feed.data

import android.content.Context

class VoteStore(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun all(): Map<String, Int> = prefs.all.mapNotNull { (key, value) ->
        (value as? Int)?.let { key to it }
    }.toMap()

    fun set(postId: String, vote: Int) {
        prefs.edit().putInt(postId, vote).apply()
    }

    private companion object {
        const val PREFERENCES = "post_votes"
    }
}
