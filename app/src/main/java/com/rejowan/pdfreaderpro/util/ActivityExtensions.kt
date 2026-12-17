package com.rejowan.pdfreaderpro.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/**
 * Safely unwraps [ContextWrapper] chains (e.g., Compose/AppCompat locale wrappers)
 * to resolve the hosting [Activity].
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
