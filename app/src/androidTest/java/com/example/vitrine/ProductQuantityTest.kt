package com.example.vitrine

import android.content.Intent
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.vitrine.ui.products.ProductDetailActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProductQuantityTest {
    @Test
    fun quantityChangesSubtotalBeforeAddingToCart() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = Intent(context, ProductDetailActivity::class.java)
            .putExtra("PRODUCT_ID", "quantity-test")
            .putExtra("PRODUCT_NAME", "Test Product")
            .putExtra("PRODUCT_PRICE", 22.0)
            .putExtra("PRODUCT_AVAILABLE", true)
        ActivityScenario.launch<ProductDetailActivity>(intent).use { scenario ->
            scenario.onActivity { activity ->
                val quantity = activity.findViewById<TextView>(R.id.product_quantity)
                val subtotal = activity.findViewById<TextView>(R.id.product_subtotal)
                val plus = activity.findViewById<View>(R.id.increase_quantity)
                val minus = activity.findViewById<View>(R.id.decrease_quantity)
                assertFalse(minus.isEnabled)
                assertTrue(plus.performClick())
                assertTrue(plus.performClick())
                assertEquals("3", quantity.text.toString())
                assertEquals(activity.getString(R.string.product_subtotal, 66.0), subtotal.text.toString())
                assertTrue(minus.performClick())
                assertEquals("2", quantity.text.toString())
                assertEquals(activity.getString(R.string.product_subtotal, 44.0), subtotal.text.toString())
            }
            scenario.recreate()
            scenario.onActivity { activity ->
                assertEquals("2", activity.findViewById<TextView>(R.id.product_quantity).text.toString())
            }
        }
    }
}
