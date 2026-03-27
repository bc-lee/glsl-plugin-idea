import glsl.plugin.editor.style.GlslCodeStyleProvider
import glsl.plugin.language.GlslLanguage
import junit.framework.TestCase.assertEquals

class GlslCodeStyleProviderTest {

    fun testConfigurableIdIsDerivedFromLanguage() {
        val provider = GlslCodeStyleProvider()
        assertEquals(GlslLanguage.INSTANCE, provider.getLanguage())
        val configurableId = provider.javaClass.getMethod("getConfigurableId").invoke(provider) as String
        assertEquals(
            "preferences.sourceCode.${GlslLanguage.INSTANCE.id}",
            configurableId,
        )
    }
}
