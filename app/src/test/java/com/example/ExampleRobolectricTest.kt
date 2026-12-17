package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Sankalp Focus", appName)
  }

  @Test
  fun `hidden rank thresholds are strictly increasing`() {
    val thresholds = com.example.domain.PoliticalRank.generateHiddenThresholds()
    assertEquals(9, thresholds.size)
    for (i in 1 until thresholds.size) {
      assert(thresholds[i].requiredSemesterCoins > thresholds[i - 1].requiredSemesterCoins)
    }
  }
}
