package com.example.data.shizuku

import android.os.Binder
import android.os.Parcel
import android.os.ParcelFileDescriptor
import androidx.annotation.Keep
import com.example.util.ProcessUtils
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.system.exitProcess

/**
 * Privileged Shizuku UserService hosted in Shizuku's app_process (uid=2000 ADB shell or uid=0 root).
 *
 * Uses a pure Binder protocol with explicit interface token validation so no AIDL codegen changes
 * are needed and APK installation streams bytes over a ParcelFileDescriptor without exposing
 * app-private cache paths.
 */
@Keep
class ShizukuUserService : Binder() {

    companion object {
        const val DESCRIPTOR = "com.example.data.shizuku.IShizukuWorker"
        const val CODE_EXEC_COMMAND = FIRST_CALL_TRANSACTION + 1
        const val CODE_INSTALL_APK_FD = FIRST_CALL_TRANSACTION + 2
        const val CODE_DESTROY = FIRST_CALL_TRANSACTION + 99
    }

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        return when (code) {
            CODE_EXEC_COMMAND -> {
                data.enforceInterface(DESCRIPTOR)
                val argv = data.createStringArray() ?: emptyArray()
                val result = runProcess(argv)
                reply?.writeNoException()
                reply?.writeInt(result.exitCode)
                reply?.writeString(result.stdout)
                reply?.writeString(result.stderr)
                true
            }
            CODE_INSTALL_APK_FD -> {
                data.enforceInterface(DESCRIPTOR)
                val pfd = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    data.readParcelable(ParcelFileDescriptor::class.java.classLoader, ParcelFileDescriptor::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    data.readParcelable(ParcelFileDescriptor::class.java.classLoader)
                }
                val totalBytes = data.readLong()
                val installerPackage = data.readString()
                val result = installFromPfd(pfd, totalBytes, installerPackage)
                reply?.writeNoException()
                reply?.writeInt(result.exitCode)
                reply?.writeString(result.stdout)
                reply?.writeString(result.stderr)
                true
            }
            CODE_DESTROY -> {
                data.enforceInterface(DESCRIPTOR)
                reply?.writeNoException()
                exitProcess(0)
            }
            else -> super.onTransact(code, data, reply, flags)
        }
    }

    private data class ExecOutput(
        val exitCode: Int,
        val stdout: String,
        val stderr: String
    )

    private fun drainStreamAsync(stream: InputStream, target: AtomicReference<String>, name: String): Thread {
        return Thread {
            val text = runCatching {
                stream.bufferedReader().use { it.readText() }
            }.getOrDefault("")
            target.set(text)
        }.apply {
            isDaemon = true
            this.name = name
            start()
        }
    }

    private fun awaitProcessOutput(
        process: Process,
        timeoutSeconds: Long,
        timeoutMessage: String
    ): ExecOutput {
        val stdoutRef = AtomicReference("")
        val stderrRef = AtomicReference("")
        val stdoutThread = drainStreamAsync(process.inputStream, stdoutRef, "bonnet-shizuku-stdout")
        val stderrThread = drainStreamAsync(process.errorStream, stderrRef, "bonnet-shizuku-stderr")

        val finished = ProcessUtils.waitForCompat(process, timeoutSeconds, TimeUnit.SECONDS)
        if (!finished) {
            ProcessUtils.destroyForciblyCompat(process)
            stdoutThread.join(1_000)
            stderrThread.join(1_000)
            return ExecOutput(-1, stdoutRef.get().trim(), timeoutMessage)
        }
        stdoutThread.join(2_000)
        stderrThread.join(2_000)
        return ExecOutput(process.exitValue(), stdoutRef.get().trim(), stderrRef.get().trim())
    }

    private fun runProcess(argv: Array<String>): ExecOutput {
        if (argv.isEmpty()) {
            return ExecOutput(-1, "", "Empty command")
        }
        return try {
            val process = ProcessBuilder(*argv).start()
            awaitProcessOutput(process, timeoutSeconds = 45, timeoutMessage = "Command timed out")
        } catch (t: Throwable) {
            ExecOutput(-1, "", t.message ?: "Command failed")
        }
    }

    internal fun buildInstallCommand(totalBytes: Long): List<String> = listOf(
        "pm",
        "install",
        "-r",
        "-S",
        totalBytes.toString()
    )

    private fun installFromPfd(
        pfd: ParcelFileDescriptor?,
        totalBytes: Long,
        @Suppress("UNUSED_PARAMETER") installerPackage: String?
    ): ExecOutput {
        if (pfd == null || totalBytes <= 0L) {
            runCatching { pfd?.close() }
            return ExecOutput(-1, "", "Invalid APK descriptor or size")
        }
        return try {
            // Do not pass `-i <appPackage>`: under ADB/Wireless Debugging Shizuku (uid=2000),
            // PackageInstallerService rejects third-party installer packages via AppOps checkPackage.
            val cmd = buildInstallCommand(totalBytes)
            val process = ProcessBuilder(cmd).start()
            val stdoutRef = AtomicReference("")
            val stderrRef = AtomicReference("")
            val stdoutThread = drainStreamAsync(process.inputStream, stdoutRef, "bonnet-pm-stdout")
            val stderrThread = drainStreamAsync(process.errorStream, stderrRef, "bonnet-pm-stderr")

            try {
                ParcelFileDescriptor.AutoCloseInputStream(pfd).use { input ->
                    process.outputStream.use { out ->
                        val buffer = ByteArray(16 * 1024)
                        var read = input.read(buffer)
                        while (read != -1) {
                            out.write(buffer, 0, read)
                            read = input.read(buffer)
                        }
                        out.flush()
                    }
                }
            } catch (e: IOException) {
                val exitedEarly = runCatching { ProcessUtils.waitForCompat(process, 2, TimeUnit.SECONDS) }.getOrDefault(false)
                if (!exitedEarly) {
                    ProcessUtils.destroyForciblyCompat(process)
                }
                stdoutThread.join(1_000)
                stderrThread.join(1_000)
                val outText = stdoutRef.get().trim()
                val errText = stderrRef.get().trim()
                val code = if (exitedEarly) process.exitValue() else -1
                return ExecOutput(
                    exitCode = code,
                    stdout = outText,
                    stderr = errText.ifBlank {
                        outText.ifBlank { e.message ?: "Failed to stream APK into package installer" }
                    }
                )
            }

            val finished = ProcessUtils.waitForCompat(process, 120, TimeUnit.SECONDS)
            if (!finished) {
                ProcessUtils.destroyForciblyCompat(process)
                stdoutThread.join(1_000)
                stderrThread.join(1_000)
                ExecOutput(-1, stdoutRef.get().trim(), "Package installation timed out")
            } else {
                stdoutThread.join(2_000)
                stderrThread.join(2_000)
                ExecOutput(process.exitValue(), stdoutRef.get().trim(), stderrRef.get().trim())
            }
        } catch (t: Throwable) {
            ExecOutput(-1, "", t.message ?: "Shizuku installation failed")
        } finally {
            runCatching { pfd.close() }
        }
    }
}
