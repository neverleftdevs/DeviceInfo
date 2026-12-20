package com.example.data.hardware

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20
import android.os.Build
import com.example.model.GpuInfo

class GpuInfoCollector(private val context: Context) {

    @Volatile
    private var cachedGpuInfo: GpuInfo? = null

    internal fun peekCached(): GpuInfo? = cachedGpuInfo

    fun collect(forceRefresh: Boolean = false): GpuInfo {
        if (!forceRefresh) {
            cachedGpuInfo?.let { return it }
        }
        return probeGpu().also { cachedGpuInfo = it }
    }

    private fun probeGpu(): GpuInfo {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val glEsVersionFromConfig = activityManager?.deviceConfigurationInfo?.glEsVersion ?: "Unknown"

        var renderer = "Unavailable"
        var vendor = "Unavailable"
        var glVersion = "OpenGL ES $glEsVersionFromConfig"
        var glslVersion: String? = null
        var maxTextureSize: Int? = null
        val capabilities = mutableListOf<String>()

        // Offscreen EGL14 pbuffer context probe to query real GL_RENDERER / GL_VENDOR / GL_VERSION
        var display = EGL14.EGL_NO_DISPLAY
        var eglContext = EGL14.EGL_NO_CONTEXT
        var surface = EGL14.EGL_NO_SURFACE
        try {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display != EGL14.EGL_NO_DISPLAY) {
                val version = IntArray(2)
                if (EGL14.eglInitialize(display, version, 0, version, 1)) {
                    val configAttribs = intArrayOf(
                        EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                        EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                        EGL14.EGL_RED_SIZE, 8,
                        EGL14.EGL_GREEN_SIZE, 8,
                        EGL14.EGL_BLUE_SIZE, 8,
                        EGL14.EGL_ALPHA_SIZE, 8,
                        EGL14.EGL_NONE
                    )
                    val configs = arrayOfNulls<EGLConfig>(1)
                    val numConfigs = IntArray(1)
                    if (EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0) &&
                        numConfigs[0] > 0 && configs[0] != null
                    ) {
                        val pbufferAttribs = intArrayOf(
                            EGL14.EGL_WIDTH, 1,
                            EGL14.EGL_HEIGHT, 1,
                            EGL14.EGL_NONE
                        )
                        surface = EGL14.eglCreatePbufferSurface(display, configs[0], pbufferAttribs, 0)
                        val contextAttribs = intArrayOf(
                            EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
                            EGL14.EGL_NONE
                        )
                        eglContext = EGL14.eglCreateContext(
                            display,
                            configs[0],
                            EGL14.EGL_NO_CONTEXT,
                            contextAttribs,
                            0
                        )
                        if (surface != EGL14.EGL_NO_SURFACE &&
                            eglContext != EGL14.EGL_NO_CONTEXT &&
                            EGL14.eglMakeCurrent(display, surface, surface, eglContext)
                        ) {
                            GLES20.glGetString(GLES20.GL_RENDERER)?.takeIf { it.isNotBlank() }?.let { renderer = it }
                            GLES20.glGetString(GLES20.GL_VENDOR)?.takeIf { it.isNotBlank() }?.let { vendor = it }
                            GLES20.glGetString(GLES20.GL_VERSION)?.takeIf { it.isNotBlank() }?.let { glVersion = it }
                            glslVersion = GLES20.glGetString(GLES20.GL_SHADING_LANGUAGE_VERSION)
                                ?.takeIf { it.isNotBlank() }

                            val texSize = IntArray(1)
                            GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, texSize, 0)
                            if (texSize[0] > 0) maxTextureSize = texSize[0]

                            val extensions = GLES20.glGetString(GLES20.GL_EXTENSIONS).orEmpty()
                            if (extensions.contains("GL_KHR_texture_compression_astc_ldr")) {
                                capabilities.add("ASTC Texture Compression")
                            }
                            if (extensions.contains("GL_OES_EGL_image_external")) {
                                capabilities.add("External EGL Image")
                            }
                            if (extensions.contains("GL_EXT_color_buffer_half_float")) {
                                capabilities.add("Half-Float Color Buffer")
                            }
                            if (extensions.contains("GL_OES_vertex_array_object")) {
                                capabilities.add("Vertex Array Objects")
                            }
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            // Fall back cleanly to DeviceConfigurationInfo
        } finally {
            try {
                if (display != EGL14.EGL_NO_DISPLAY) {
                    EGL14.eglMakeCurrent(
                        display,
                        EGL14.EGL_NO_SURFACE,
                        EGL14.EGL_NO_SURFACE,
                        EGL14.EGL_NO_CONTEXT
                    )
                    if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
                    if (eglContext != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, eglContext)
                    EGL14.eglTerminate(display)
                }
            } catch (_: Throwable) {
                // Ignore cleanup failure
            }
        }

        val pm = context.packageManager
        val hasVulkanLevel = pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)
        val hasVulkanVersion = pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION)
        val vulkanSupported = hasVulkanLevel || hasVulkanVersion

        val vulkanLevel = when {
            pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL, 1) -> "Hardware Level 1 (Full)"
            hasVulkanLevel -> "Hardware Level 0 (Base)"
            else -> null
        }

        if (vulkanSupported) capabilities.add("Vulkan API")
        if (pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_COMPUTE)) {
            capabilities.add("Vulkan Compute")
        }
        if (pm.hasSystemFeature(PackageManager.FEATURE_OPENGLES_EXTENSION_PACK)) {
            capabilities.add("OpenGL ES Extension Pack (AEP)")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_DEQP_LEVEL)
        ) {
            capabilities.add("Vulkan dEQP Verified")
        }

        return GpuInfo(
            renderer = renderer,
            vendor = vendor,
            openGlEsVersion = glVersion,
            glslVersion = glslVersion,
            maxTextureSize = maxTextureSize,
            vulkanSupported = vulkanSupported,
            vulkanLevel = vulkanLevel,
            capabilities = capabilities.distinct()
        )
    }
}
