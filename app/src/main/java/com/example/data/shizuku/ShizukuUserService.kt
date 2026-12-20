package com.example.data.shizuku

import android.os.Binder
import android.os.Parcel
import android.os.ParcelFileDescriptor
import androidx.annotation.Keep
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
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

    private fun runProcess(argv: Array<String>): ExecOutput {
        if (argv.isEmpty()) {
            return ExecOutput(-1, "", "Empty command")
        }
        return try {
            val process = ProcessBuilder(*argv).start()
            val stdout = process.inputStream.bufferedReader().use(BufferedReader::readText)
            val stderr = process.errorStream.bufferedReader().use(BufferedReader::readText)
            val finished = process.waitFor(45, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                ExecOutput(-1, stdout, "Command timed out")
            } else {
                ExecOutput(process.exitValue(), stdout.trim(), stderr.trim())
            }
        } catch (t: Throwable) {
            ExecOutput(-1, "", t.message ?: "Command failed")
        }
    }

    private fun installFromPfd(
        pfd: ParcelFileDescriptor?,
        totalBytes: Long,
        installerPackage: String?
    ): ExecOutput {
        if (pfd == null || totalBytes <= 0L) {
            return ExecOutput(-1, "", "Invalid APK descriptor or size")
        }
        return try {
            val cmd = buildList {
                add("pm")
                add("install")
                add("-r")
                if (!installerPackage.isNullOrBlank()) {
                    add("-i")
                    add(installerPackage)
                }
                add("-S")
                add(totalBytes.toString())
            }
            val process = ProcessBuilder(cmd).start()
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
            val stdout = InputStreamReader(process.inputStream).use { it.readText().trim() }
            val stderr = InputStreamReader(process.errorStream).use { it.readText().trim() }
            val finished = process.waitFor(120, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                ExecOutput(-1, stdout, "Package installation timed out")
            } else {
                ExecOutput(process.exitValue(), stdout, stderr)
            }
        } catch (e: IOException) {
            ExecOutput(-1, "", e.message ?: "Failed to stream APK into package installer")
        } catch (t: Throwable) {
            ExecOutput(-1, "", t.message ?: "Shizuku installation failed")
        }
    }
}
