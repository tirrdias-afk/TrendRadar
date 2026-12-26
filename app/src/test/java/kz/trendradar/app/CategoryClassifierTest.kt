package kz.trendradar.app

import kz.trendradar.app.domain.Category
import kz.trendradar.app.domain.CategoryClassifier.classify
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryClassifierTest {
    @Test
    fun `real titles get expected category`() {
        assertEquals(Category.AI, classify("GPT and other LLMs compared"))
        assertEquals(Category.SECURITY, classify("OpenWrt 25.12.7 fixes critical vulnerability"))
        assertEquals(Category.STARTUP, classify("How a founder reached first customers"))
        assertEquals(Category.DEV, classify("Rust Tokio Mutex vs. Std Mutex"))
        assertEquals(Category.SCIENCE, classify("Starship Flight 16"))
        assertEquals(Category.OTHER, classify("Clint Eastwood has died"))
    }

    @Test
    fun `titles that used to fall into OTHER are recognised`() {
        assertEquals(Category.AI, classify("Neutrino-2: Frontier 26B Reasoning in 4.8 GB"))
        assertEquals(Category.AI, classify("New Inkling Interaction Model"))
        assertEquals(Category.AI, classify("GLM-5.4 Weights Released"))
        assertEquals(Category.DEV, classify("VioletOS: Smartphone operating system built on seL4"))
    }

    @Test
    fun `keyword inside another word does not match`() {
        assertEquals(Category.OTHER, classify("How to maintain a garden"))
        assertEquals(Category.OTHER, classify("The digital trail"))
    }

    @Test
    fun `security wins over AI when both match`() {
        assertEquals(Category.SECURITY, classify("AI agent exploit found"))
    }

    @Test
    fun `symbols in keyword are handled`() {
        assertEquals(Category.DEV, classify("Modern C++ tricks"))
    }
}
