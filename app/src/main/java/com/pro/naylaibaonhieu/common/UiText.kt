package com.pro.naylaibaonhieu.common

import android.content.Context
import androidx.annotation.StringRes

sealed interface UiText {
    data class Resource(
        @param:StringRes val resId: Int,
        val args: List<Any> = emptyList()
    ) : UiText {
        constructor(@StringRes resId: Int, vararg args: Any) : this(resId, args.toList())
    }

    data class Dynamic(val text: String) : UiText

    fun resolve(context: Context): String = when (this) {
        is Resource -> {
            if (args.isEmpty()) context.getString(resId)
            else context.getString(resId, *args.toTypedArray())
        }
        is Dynamic -> text
    }
}
