package glsl.plugin.utils

import glsl.data.ShaderType
import glsl.data.ShaderType.GLSL

object GlslBuiltinUtils {
    fun getShaderType(fileExtension: String?): ShaderType {
        if (fileExtension == null) return GLSL
        return try {
            ShaderType.valueOf(fileExtension.lowercase())
        } catch (_: IllegalArgumentException) {
            GLSL
        }
    }
}
