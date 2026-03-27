package glsl.plugin.editor.highlighting

import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.components.service
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.psi.PsiElement
import glsl.plugin.psi.GlslIdentifier
import glsl.plugin.psi.named.GlslNamedElement
import glsl.plugin.psi.named.types.builtins.GlslBuiltinType
import glsl.plugin.services.GlslBuiltinRegistry
import glsl.psi.interfaces.GlslLayoutQualifierId


/**
 *
 */
class GlslHighlightingAnnotator : Annotator {

    /**
     *
     */
    override fun annotate(element: PsiElement, holder: AnnotationHolder) {
        if (element !is GlslIdentifier || element is GlslBuiltinType) return
        val extension = holder.currentAnnotationSession.file.virtualFile.extension
        val elementName = element.getName()
        val builtinRegistry = element.project.service<GlslBuiltinRegistry>()
        if (builtinRegistry.isBuiltinFunction(elementName) || builtinRegistry.isBuiltinShaderVariable(elementName, extension)) {
            createAnnotation(holder, GlslTextAttributes.BUILTIN_NAME_TEXT_ATTR)
        } else if (builtinRegistry.isBuiltinConstant(elementName)) {
            createAnnotation(holder, GlslTextAttributes.BUILTIN_GLOBAL_CONSTANTS)
        } else {
            val reference = element.resolveReference()
            if (reference != null) {
                setReferenceHighlighting(reference, holder)
            } else {
                setDeclarationHighlighting(element, holder)
            }
        }

    }

    /**
     *
     */
    private fun setReferenceHighlighting(element: GlslNamedElement, holder: AnnotationHolder) {
        val textAttr = element.getHighlightTextAttr()
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
            .textAttributes(textAttr)
            .create()
    }

    /**
     *
     */
    private fun setDeclarationHighlighting(element: GlslIdentifier, holder: AnnotationHolder) {
        if (element.parent is GlslLayoutQualifierId) {
            createAnnotation(holder, GlslTextAttributes.VARIABLE_TEXT_ATTR)
            return
        }
        val declaration = element.getDeclaration() ?: return
        createAnnotation(holder, declaration.getHighlightTextAttr())
    }

    /**
     *
     */
    private fun createAnnotation(holder: AnnotationHolder, textAttr: TextAttributesKey?) {
        if (textAttr == null) return
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
            .textAttributes(textAttr)
            .create()
    }
}
