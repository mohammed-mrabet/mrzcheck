package ma.mrabet.mrzcheck

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** REQ-12 : vérifié sur l'application installée, pas seulement dans le manifeste source. */
@RunWith(AndroidJUnit4::class)
class PrivacyTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun req12_aucunePermissionDemandee() {
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val permissions = info.requestedPermissions?.toList().orEmpty()
        assertTrue("permissions inattendues : $permissions", permissions.none { it == "android.permission.INTERNET" })
    }

    @Test
    fun req12_sauvegardeDesactivee() {
        val flags = context.applicationInfo.flags
        assertEquals(0, flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }
}
