package glsl.plugin.services

import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiFileFactory
import com.intellij.psi.util.PsiTreeUtil.findChildOfType
import com.intellij.psi.util.PsiTreeUtil.findChildrenOfType
import com.intellij.psi.util.findParentOfType
import glsl.data.ShaderType
import glsl.data.ShaderType.GLSL
import glsl.plugin.language.GlslFile
import glsl.plugin.language.GlslFileType
import glsl.plugin.psi.named.GlslNamedVariable
import glsl.plugin.psi.named.types.user.GlslNamedStructSpecifier
import glsl.plugin.utils.GlslBuiltinUtils.getShaderType
import glsl.plugin.utils.GlslUtils.getResourceFileAsString
import glsl.psi.interfaces.GlslDeclaration
import glsl.psi.interfaces.GlslFunctionDeclarator
import glsl.psi.interfaces.GlslSingleDeclaration
import glsl.psi.interfaces.GlslStructSpecifier
import java.util.EnumMap

@Service(Service.Level.PROJECT)
class GlslBuiltinRegistry(private val project: Project) {

    val builtinFuncs: Map<String, List<GlslFunctionDeclarator>> by lazy {
        val funcs = mutableMapOf<String, MutableList<GlslFunctionDeclarator>>()
        val builtinFile = getBuiltinFile("glsl-builtin-functions")
        val declarations = findChildrenOfType(builtinFile, GlslDeclaration::class.java)
        for (declaration in declarations) {
            val funcName = findChildOfType(declaration, GlslFunctionDeclarator::class.java)?.name ?: continue
            val functionDeclarator = declaration.functionDeclarator ?: continue
            funcs.getOrPut(funcName) { mutableListOf() }.add(functionDeclarator)
        }
        funcs
    }

    val vecStructs: Map<String, Map<String, GlslNamedVariable>> by lazy {
        val builtinFile = getBuiltinFile("glsl-vector-structs")
        val structSpecifiers = findChildrenOfType(builtinFile, GlslStructSpecifier::class.java).toList()
        val lengthFunc = findChildOfType(builtinFile, GlslFunctionDeclarator::class.java)
        val vectors = hashMapOf<String, MutableMap<String, GlslNamedVariable>>()
        for (structSpecifier in structSpecifiers) {
            val vecName = structSpecifier.name?.lowercase() ?: continue
            for (structDeclaration in structSpecifier.structDeclarationList) {
                val structDeclarator = structDeclaration.structDeclaratorList.first()
                val structDeclaratorName = structDeclarator.name ?: continue
                vectors.getOrPut(vecName) { hashMapOf() }[structDeclaratorName] = structDeclarator
            }
            if (lengthFunc != null && lengthFunc.name == "length") {
                vectors[vecName]?.set("length", lengthFunc)
            }
        }
        vectors
    }

    val builtinConstants: Map<String, GlslNamedVariable> by lazy {
        val builtinFile = getBuiltinFile("glsl-builtin-constants")
        val singleDeclarations = findChildrenOfType(builtinFile, GlslSingleDeclaration::class.java).toList()
        val constants = hashMapOf<String, GlslNamedVariable>()
        for (child in singleDeclarations) {
            val childName = child.name ?: continue
            constants[childName] = child
        }
        constants
    }

    private val shaderVariablesByType: Pair<Map<String, GlslNamedVariable>, EnumMap<ShaderType, Map<String, GlslNamedVariable>>> by lazy {
        val shaderVariablesFile = getBuiltinFile("glsl-shader-variables")
        val structSpecifiers = findChildrenOfType(shaderVariablesFile, GlslStructSpecifier::class.java)
            .filter { it.findParentOfType<GlslStructSpecifier>() == null }
            .toList()
        val shaderVariables = EnumMap<ShaderType, Map<String, GlslNamedVariable>>(ShaderType::class.java)
        val defaultShaderVariables = hashMapOf<String, GlslNamedVariable>()
        for (structSpecifier in structSpecifiers) {
            val namedStruct = structSpecifier as GlslNamedStructSpecifier
            val structDeclarators = hashMapOf<String, GlslNamedVariable>()
            for (structMember in structSpecifier.getStructMembers()) {
                val memberName = structMember.name ?: continue
                structDeclarators[memberName] = structMember
                defaultShaderVariables[memberName] = structMember
            }
            shaderVariables[getShaderType(namedStruct.name)] = structDeclarators
        }
        defaultShaderVariables to shaderVariables
    }

    fun getShaderVariables(fileExtension: String? = null): Map<String, GlslNamedVariable> {
        val (defaultShaderVariables, shaderVariables) = shaderVariablesByType
        val shaderType = getShaderType(fileExtension)
        return if (shaderType == GLSL) defaultShaderVariables else shaderVariables[shaderType] ?: emptyMap()
    }

    fun isBuiltin(name: String?, fileExtension: String? = null): Boolean {
        if (name == null) return false
        return isBuiltinFunction(name) || isBuiltinShaderVariable(name, fileExtension) || isBuiltinConstant(name)
    }

    fun isBuiltinFunction(name: String?): Boolean {
        if (name == null) return false
        return name in builtinFuncs
    }

    fun isBuiltinConstant(name: String): Boolean {
        return name in builtinConstants
    }

    fun isBuiltinShaderVariable(variable: String, fileExtension: String?): Boolean {
        if (fileExtension == null) return false
        val (defaultShaderVariables, shaderVariables) = shaderVariablesByType
        val shaderType = getShaderType(fileExtension)
        return if (shaderType == GLSL) {
            variable in defaultShaderVariables
        } else {
            variable in (shaderVariables[shaderType]?.keys ?: emptySet())
        }
    }

    private fun getBuiltinFile(fileName: String): GlslFile {
        val fileText = getResourceFileAsString("builtin-objects/$fileName.glsl")
            ?: error("Missing built-in resource: $fileName.glsl")
        return PsiFileFactory.getInstance(project)
            .createFileFromText(fileName, GlslFileType(), fileText) as GlslFile
    }
}
