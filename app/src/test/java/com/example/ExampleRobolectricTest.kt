package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.data.firebase.SpiritualShopRepository
import com.example.viewmodel.AppViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches brand configuration`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("The Spiritual Shop", appName)
    }

    @Test
    fun `single launcher activity is registered`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName)
        val activities = context.packageManager.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
        assertEquals("Expected exactly one LAUNCHER activity", 1, activities.size)
        assertEquals(MainActivity::class.java.name, activities.first().activityInfo.name)
    }

    @Test
    fun `view model and repository expose zero-arg constructors`() {
        assertNotNull(AppViewModel::class.java.getDeclaredConstructor())
        assertNotNull(SpiritualShopRepository::class.java.getDeclaredConstructor())
    }
}
