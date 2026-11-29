package com.zpi.slowomir.utils

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import com.zpi.slowomir.utils.ApplicationUtils.ApplicationLookupResult
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever

class ApplicationUtilsTest {

    private val packages = mock<PackageManager>()
    private val context = mock<Context> {
        on { packageManager }.thenReturn(packages)
    }
    private val lookup = ApplicationUtils(context)

    @Test
    fun `empty query skips the package manager and unrelated labels never auto launch`() {
        assertEquals(ApplicationLookupResult.EmptyQuery, lookup.lookup("  "))
        verifyNoInteractions(packages)

        installed(app("Kalkulator", "com.example.calc"))
        assertEquals(ApplicationLookupResult.NotFound, lookup.lookup("Spotify"))
    }

    @Test
    fun `exact label takes priority over a substring regardless of case or app order`() {
        installed(
            app("Muzyka offline", "com.example.offline"),
            app("Muzyka", "com.example.music"),
        )

        assertEquals(ApplicationLookupResult.Found("com.example.music"), lookup.lookup("mUZYKa"))
    }

    @Test
    fun `equal top labels offer one option per package and keep the candidate limit`() {
        val first = app("Mapy", "com.example.app0")
        val duplicates = (0..6).map { app("Mapy", "com.example.app$it") }
        installed(first, *duplicates.toTypedArray())

        val result = lookup.lookup("Mapy") as ApplicationLookupResult.Ambiguous
        assertEquals((0..4).map { "com.example.app$it" }, result.options.map { it.packageName })
    }

    @Test
    fun `low confidence offers a choice even when there is only one plausible candidate`() {
        installed(app("Spotify", "com.example.spotify"), app("Mapy", "com.example.maps"))

        val result = lookup.lookup("spotiya") as ApplicationLookupResult.Ambiguous
        assertEquals(listOf("com.example.spotify"), result.options.map { it.packageName })
    }

    @Suppress("DEPRECATION")
    private fun installed(vararg apps: ResolveInfo) {
        // The local Android stub exposes SDK_INT = 0.
        whenever(packages.queryIntentActivities(any<Intent>(), eq(0))).thenReturn(apps.toList())
    }

    private fun app(label: String, pkg: String): ResolveInfo {
        val icon = mock<Drawable>()
        return mock<ResolveInfo> {
            on { loadLabel(packages) }.thenReturn(label)
            on { loadIcon(packages) }.thenReturn(icon)
        }.apply {
            activityInfo = ActivityInfo().also { it.packageName = pkg }
        }
    }
}
