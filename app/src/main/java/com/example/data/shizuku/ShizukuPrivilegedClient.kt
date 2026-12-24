package com.example.data.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.Parcel
import android.os.ParcelFileDescriptor
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import java.io.File
import kotlin.coroutines.resume

interface ShizukuPrivilegeBridge {
    fun isReady(): Boolean
    suspend fun installApk(apkFile: File): Result<String>
    suspend fun grantPermission(packageName: String, permission: String): Result<Unit>
    suspend fun revokePermission(packageName: String, permission: String): Result<Unit>
    suspend fun uninstallPackage(packageName: String): Result<Unit>
    suspend fun listPackagesWithPaths(): Result<List<Pair<String, String>>>
}

class LiveShizukuPrivilegeBridge(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ShizukuPrivilegeBridge {

    private val connectMutex = Mutex()

    @Volatile
    private var workerBinder: IBinder? = null

    private val userServiceArgs: Shizuku.UserServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShizukuUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("shizuku_worker")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }

    override fun isReady(): Boolean {
        return runCatching {
            Shizuku.pingBinder() &&
                !Shizuku.isPreV11() &&
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    override suspend fun installApk(apkFile: File): Result<String> = withContext(ioDispatcher) {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return@withContext Result.failure(IllegalArgumentException("Verified APK file is missing."))
        }
        var lastError: Throwable? = null
        repeat(2) { attempt ->
            val binder = acquireWorkerBinder()
                ?: return@withContext Result.failure(IllegalStateException("Shizuku privileged service is not connected."))

            val data = Parcel.obtain()
            val reply = Parcel.obtain()
            var pfd: ParcelFileDescriptor? = null
            try {
                pfd = ParcelFileDescriptor.open(apkFile, ParcelFileDescriptor.MODE_READ_ONLY)
                data.writeInterfaceToken(ShizukuUserService.DESCRIPTOR)
                data.writeParcelable(pfd, 0)
                data.writeLong(apkFile.length())
                data.writeString(context.packageName)
                binder.transact(ShizukuUserService.CODE_INSTALL_APK_FD, data, reply, 0)
                reply.readException()
                val exitCode = reply.readInt()
                val stdout = reply.readString().orEmpty()
                val stderr = reply.readString().orEmpty()
                val failedOutput = stdout.contains("Failure", ignoreCase = true) ||
                    stderr.contains("Failure", ignoreCase = true)
                return@withContext if (exitCode == 0 && !failedOutput) {
                    Result.success(stdout.ifBlank { "Update installed via Shizuku." })
                } else {
                    val reason = listOf(stderr, stdout).firstOrNull { it.isNotBlank() } ?: "Exit code $exitCode"
                    Result.failure(IllegalStateException("Shizuku install failed: $reason"))
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (dead: android.os.DeadObjectException) {
                workerBinder = null
                lastError = dead
                if (attempt == 1) {
                    return@withContext Result.failure(
                        IllegalStateException(dead.message ?: "Shizuku Binder connection dropped.", dead)
                    )
                }
            } catch (t: Throwable) {
                workerBinder = null
                return@withContext Result.failure(
                    IllegalStateException(t.message ?: "Shizuku Binder transaction failed.", t)
                )
            } finally {
                runCatching { pfd?.close() }
                data.recycle()
                reply.recycle()
            }
        }
        Result.failure(IllegalStateException(lastError?.message ?: "Shizuku Binder transaction failed.", lastError))
    }

    override suspend fun grantPermission(packageName: String, permission: String): Result<Unit> {
        return execSimple(arrayOf("pm", "grant", packageName, permission)).map { }
    }

    override suspend fun revokePermission(packageName: String, permission: String): Result<Unit> {
        return execSimple(arrayOf("pm", "revoke", packageName, permission)).map { }
    }

    override suspend fun uninstallPackage(packageName: String): Result<Unit> {
        val result = execSimple(arrayOf("pm", "uninstall", "--user", "0", packageName))
        if (result.isSuccess) return Result.success(Unit)
        return execSimple(arrayOf("pm", "uninstall", packageName)).map { }
    }

    override suspend fun listPackagesWithPaths(): Result<List<Pair<String, String>>> {
        return execSimple(
            argv = arrayOf("pm", "list", "packages", "-f"),
            failOnStdoutFailure = false
        ).map { output ->
            parsePackagesWithPaths(output)
        }
    }

    internal fun parsePackagesWithPaths(output: String): List<Pair<String, String>> {
        return output.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("package:") }
            .mapNotNull { line ->
                val payload = line.removePrefix("package:")
                val eqIdx = payload.lastIndexOf('=')
                if (eqIdx > 0 && eqIdx < payload.lastIndex) {
                    val path = payload.substring(0, eqIdx)
                    val pkg = payload.substring(eqIdx + 1).trim()
                    pkg to path
                } else {
                    null
                }
            }
            .toList()
    }

    private suspend fun execSimple(
        argv: Array<String>,
        failOnStdoutFailure: Boolean = true
    ): Result<String> = withContext(ioDispatcher) {
        val binder = acquireWorkerBinder()
            ?: return@withContext Result.failure(IllegalStateException("Shizuku privileged service is not connected."))
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(ShizukuUserService.DESCRIPTOR)
            data.writeStringArray(argv)
            binder.transact(ShizukuUserService.CODE_EXEC_COMMAND, data, reply, 0)
            reply.readException()
            val exitCode = reply.readInt()
            val stdout = reply.readString().orEmpty()
            val stderr = reply.readString().orEmpty()
            evaluateCommandResult(
                exitCode = exitCode,
                stdout = stdout,
                stderr = stderr,
                failOnStdoutFailure = failOnStdoutFailure
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            workerBinder = null
            Result.failure(IllegalStateException(t.message ?: "Shizuku command failed.", t))
        } finally {
            data.recycle()
            reply.recycle()
        }
    }

    internal fun evaluateCommandResult(
        exitCode: Int,
        stdout: String,
        stderr: String,
        failOnStdoutFailure: Boolean
    ): Result<String> {
        val stdoutFailed = failOnStdoutFailure && stdout.contains("Failure", ignoreCase = true)
        return if (exitCode == 0 && !stdoutFailed) {
            Result.success(stdout)
        } else {
            val reason = listOf(stderr, stdout).firstOrNull { it.isNotBlank() } ?: "Exit code $exitCode"
            Result.failure(IllegalStateException(reason))
        }
    }

    private suspend fun acquireWorkerBinder(): IBinder? = connectMutex.withLock {
        if (!isReady()) {
            workerBinder = null
            return null
        }
        val existing = workerBinder
        if (existing != null && existing.pingBinder()) {
            return existing
        }
        workerBinder = null

        return withTimeoutOrNull(8_000L) {
            suspendCancellableCoroutine { cont ->
                val connection = object : ServiceConnection {
                    override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                        if (!cont.isActive) {
                            runCatching { Shizuku.unbindUserService(userServiceArgs, this, false) }
                            return
                        }
                        if (service != null) {
                            runCatching {
                                service.linkToDeath({ workerBinder = null }, 0)
                            }
                            workerBinder = service
                        }
                        cont.resume(service)
                    }

                    override fun onServiceDisconnected(name: ComponentName?) {
                        workerBinder = null
                        if (cont.isActive) cont.resume(null)
                    }
                }
                cont.invokeOnCancellation {
                    runCatching { Shizuku.unbindUserService(userServiceArgs, connection, false) }
                }
                try {
                    Shizuku.bindUserService(userServiceArgs, connection)
                } catch (_: Throwable) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }
}
