package pl.oemunlock.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.oemunlock.assistant.domain.AnalysisRequest
import pl.oemunlock.assistant.domain.Brand
import pl.oemunlock.assistant.domain.BootloaderState
import pl.oemunlock.assistant.domain.CompatibilityEngine
import pl.oemunlock.assistant.domain.DeviceSnapshot
import pl.oemunlock.assistant.domain.ToggleAnswer
import pl.oemunlock.assistant.domain.Verdict
import pl.oemunlock.assistant.domain.catalog.BrandCatalog

class CompatibilityEngineTest {

    private fun device(
        manufacturer: String,
        model: String,
        brandName: String = manufacturer,
        codename: String = "x",
        sdk: Int = 35,
        oneUi: Double? = null,
        incremental: String = "1",
        region: String? = null,
        supported: String? = null,
        state: BootloaderState = BootloaderState.LOCKED
    ) = DeviceSnapshot(
        manufacturer, brandName, model, codename, null, "15", sdk, "2026-12-01",
        incremental, oneUi, region, supported, state, "test", false, false, 80
    )

    private fun run(brand: Brand, s: DeviceSnapshot? = null, model: String? = null) =
        CompatibilityEngine.analyze(AnalysisRequest(brand, s, model))

    @Test
    fun everyBrandHasPolicy() {
        Brand.values().forEach { BrandCatalog.policyFor(it) }
    }

    @Test
    fun samsungOneUi8IsBlockedWithoutCommands() {
        val r = run(Brand.SAMSUNG, device("samsung", "SM-S918B", oneUi = 8.0, sdk = 36))
        assertEquals(Verdict.NOT_SUPPORTED, r.verdict)
        assertTrue(r.steps.isEmpty() && r.commands.isEmpty())
        assertEquals("Galaxy S23 Ultra (SM-S918B)", r.modelName)
    }

    @Test
    fun samsungOneUi7IsConditionalAndUsModelBlocked() {
        assertEquals(Verdict.CONDITIONAL, run(Brand.SAMSUNG, device("samsung", "SM-S918B", oneUi = 7.0)).verdict)
        assertEquals(Verdict.NOT_SUPPORTED, run(Brand.SAMSUNG, model = "SM-S918U1").verdict)
    }

    @Test
    fun xiaomiChinaBlockedGlobalConditional() {
        val china = device("Xiaomi", "2304FPN6DC", incremental = "OS2.0.1.0.VMCCNXM")
        val global = device("Xiaomi", "2304FPN6DG", incremental = "OS2.0.1.0.VMCMIXM")
        assertEquals(Verdict.NOT_SUPPORTED, run(Brand.XIAOMI, china).verdict)
        assertEquals(Verdict.CONDITIONAL, run(Brand.XIAOMI, global).verdict)
    }

    @Test
    fun unsupportedPropertyBlocks() {
        val r = run(Brand.PIXEL, device("Google", "Pixel 8", codename = "shiba", supported = "0"))
        assertEquals(Verdict.NOT_SUPPORTED, r.verdict)
    }

    @Test
    fun unlockedIsReported() {
        val r = run(Brand.PIXEL, device("Google", "Pixel 5", codename = "redfin", state = BootloaderState.UNLOCKED))
        assertEquals(Verdict.ALREADY_UNLOCKED, r.verdict)
        assertTrue(r.commands.isEmpty())
    }

    @Test
    fun tempRootOnlyForDocumentedPixels() {
        val old = run(Brand.PIXEL, device("Google", "Pixel 5", codename = "redfin"))
        val new = run(Brand.PIXEL, device("Google", "Pixel 8", codename = "shiba"))
        assertTrue(old.tempRoot.startsWith("Warunkowo"))
        assertTrue(new.tempRoot.startsWith("Brak"))
    }

    @Test
    fun otherBrandSelectionIgnoresThisPhone() {
        val r = run(Brand.HUAWEI, device("samsung", "SM-S918B", oneUi = 8.0))
        assertTrue(!r.fromThisDevice)
        assertEquals(Verdict.NOT_SUPPORTED, r.verdict)
    }

    @Test
    fun brandDetection() {
        assertEquals(Brand.REDMI, Brand.detect("Xiaomi", "Redmi", "x"))
        assertEquals(Brand.POCO, Brand.detect("Xiaomi", "POCO", "x"))
        assertEquals(Brand.INFINIX, Brand.detect("INFINIX MOBILITY LIMITED", "Infinix", "x"))
        assertEquals(Brand.PIXEL, Brand.detect("Google", "google", "Pixel 9"))
        assertEquals(Brand.OTHER, Brand.detect("HONOR", "HONOR", "x"))
    }

    @Test
    fun toggleAdviceForEveryCombination() {
        Brand.values().forEach { b ->
            ToggleAnswer.values().forEach { a ->
                assertTrue(CompatibilityEngine.toggleAdvice(b, a).isNotBlank())
            }
        }
        assertNull(null)
    }
}
