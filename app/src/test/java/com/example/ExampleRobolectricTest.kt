package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("FlowTax", appName)
  }

  @Test
  fun `start MainActivity`() {
    val controller = Robolectric.buildActivity(MainActivity::class.java)
    controller.setup()
    val activity = controller.get()
    assertNotNull(activity)

    // Verify view model and screen transitions are clean
    val viewModel = MainActivity::class.java.declaredFields.firstOrNull {
        it.name == "viewModel" || it.name.startsWith("viewModel")
    }?.let { field ->
        field.isAccessible = true
        val obj = field.get(activity)
        if (obj is com.example.ui.FinanceViewModel) obj
        else {
            // Handle Kotlin by lazy / viewModels() delegate
            val lazyVal = obj as Lazy<*>
            lazyVal.value as com.example.ui.FinanceViewModel
        }
    }!!

    // Test transition to Expenses screen
    viewModel.currentScreen = "expenses"
    assertNotNull(viewModel.expenses.value)

    // Test transition to Invoice screen
    viewModel.currentScreen = "invoice"
    assertNotNull(viewModel.invoices.value)

    // Test transition to Tax screen
    viewModel.currentScreen = "tax"

    // Test transition to AI chat screen
    viewModel.currentScreen = "ai"

    // Back to home
    viewModel.currentScreen = "home"
  }
}

