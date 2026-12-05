package com.pro.naylaibaonhieu.common

import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import com.google.android.material.appbar.MaterialToolbar

object EdgeToEdgeHelper {

    fun applyToolbarAndContentInsets(
        activity: AppCompatActivity,
        rootView: View,
        toolbar: MaterialToolbar,
        bottomPaddedView: View? = null,
        floatingActionButton: View? = null
    ) {
        WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            .isAppearanceLightStatusBars = false

        val initialToolbarLeft = toolbar.paddingLeft
        val initialToolbarTop = toolbar.paddingTop
        val initialToolbarRight = toolbar.paddingRight

        val initialBottomLeft = bottomPaddedView?.paddingLeft ?: 0
        val initialBottomRight = bottomPaddedView?.paddingRight ?: 0
        val initialBottomPad = bottomPaddedView?.paddingBottom ?: 0

        val initialFabBottomMargin =
            (floatingActionButton?.layoutParams as? ViewGroup.MarginLayoutParams)?.bottomMargin ?: 0
        val initialFabRightMargin =
            (floatingActionButton?.layoutParams as? ViewGroup.MarginLayoutParams)?.rightMargin ?: 0

        ViewCompat.setOnApplyWindowInsetsListener(rootView) { _, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            toolbar.setPadding(
                initialToolbarLeft + systemBars.left,
                initialToolbarTop + systemBars.top,
                initialToolbarRight + systemBars.right,
                toolbar.paddingBottom
            )

            bottomPaddedView?.setPadding(
                initialBottomLeft + systemBars.left,
                bottomPaddedView.paddingTop,
                initialBottomRight + systemBars.right,
                initialBottomPad + systemBars.bottom
            )

            floatingActionButton?.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                bottomMargin = initialFabBottomMargin + systemBars.bottom
                rightMargin = initialFabRightMargin + systemBars.right
            }

            insets
        }
    }
}
