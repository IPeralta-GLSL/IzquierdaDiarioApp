package com.laizquierdadiario.feed.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.laizquierdadiario.feed.data.Post

fun sharePost(context: Context, post: Post) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, post.title)
        putExtra(Intent.EXTRA_TEXT, "${post.title}\n${post.url}")
    }
    try {
        context.startActivity(Intent.createChooser(send, "Compartir"))
    } catch (e: ActivityNotFoundException) {
    }
}

fun openInBrowser(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: ActivityNotFoundException) {
    }
}
