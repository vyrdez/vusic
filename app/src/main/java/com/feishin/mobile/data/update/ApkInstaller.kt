package com.feishin.mobile.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.feishin.mobile.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/** Verifies downloaded APK archive metadata/signing certificates and launches the system installer. */
@Singleton
class ApkInstaller @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    sealed interface ArchiveCheck {
        data object Valid : ArchiveCheck
        data class Invalid(val reason: String) : ArchiveCheck
    }

    sealed interface InstallResult {
        data object Launched : InstallResult
        data object NeedsPermission : InstallResult
        data class Failed(val reason: String) : InstallResult
    }

    /** Validates package name, monotonic versionCode, and signing certificate compatibility. */
    fun verifyArchive(
        apkFile: File,
        currentPackageName: String = context.packageName,
        currentVersionCode: Long = BuildConfig.VERSION_CODE.toLong(),
    ): ArchiveCheck {
        if (!apkFile.exists() || !apkFile.isFile || apkFile.length() <= 0L) {
            return ArchiveCheck.Invalid("Update file is missing or empty")
        }
        val pm = context.packageManager
        val flags = signingFlags()
        val archiveInfo = runCatching { pm.getPackageArchiveInfo(apkFile.absolutePath, flags) }
            .getOrNull()
            ?: return ArchiveCheck.Invalid("Downloaded file is not a valid Android package")

        if (archiveInfo.packageName != currentPackageName) {
            return ArchiveCheck.Invalid("Update package name doesn't match this app")
        }

        val archiveVersionCode = archiveInfo.compatLongVersionCode()
        if (archiveVersionCode <= currentVersionCode) {
            return ArchiveCheck.Invalid("Update version is not newer than the installed app")
        }

        val installedInfo = runCatching { pm.getPackageInfo(currentPackageName, flags) }
            .getOrNull()
            ?: return ArchiveCheck.Invalid("Could not verify installed app signature")

        if (!signaturesMatch(installedInfo, archiveInfo)) {
            return ArchiveCheck.Invalid("Update signature doesn't match this app")
        }

        return ArchiveCheck.Valid
    }

    fun canInstallPackages(): Boolean =
        runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)

    fun openUnknownSourcesSettings(activityOrContext: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { activityOrContext.startActivity(intent) }
    }

    fun launchInstall(apkFile: File): InstallResult {
        if (!apkFile.exists() || !apkFile.isFile || apkFile.length() <= 0L) {
            return InstallResult.Failed("Update file is missing")
        }
        if (!canInstallPackages()) {
            return InstallResult.NeedsPermission
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, APK_MIME_TYPE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            InstallResult.Launched
        }.getOrElse { e ->
            InstallResult.Failed(e.message ?: "Unable to launch package installer")
        }
    }

    @Suppress("DEPRECATION")
    private fun signingFlags(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }

    @Suppress("DEPRECATION")
    private fun PackageInfo.compatLongVersionCode(): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) longVersionCode else versionCode.toLong()

    @Suppress("DEPRECATION")
    private fun signaturesMatch(installed: PackageInfo, archive: PackageInfo): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val installedSigning = installed.signingInfo ?: return false
            val archiveSigning = archive.signingInfo ?: return false
            val installedCurrent = installedSigning.apkContentsSigners.orEmpty().toDigestSet()
            val archiveCurrent = archiveSigning.apkContentsSigners.orEmpty().toDigestSet()
            if (installedCurrent.isEmpty() || archiveCurrent.isEmpty()) return false
            if (installedSigning.hasMultipleSigners() || archiveSigning.hasMultipleSigners()) {
                installedCurrent == archiveCurrent
            } else {
                val archiveHistory = archiveSigning.signingCertificateHistory.orEmpty().toDigestSet()
                archiveCurrent == installedCurrent || installedCurrent.all { it in archiveHistory }
            }
        } else {
            val installedSet = installed.signatures.orEmpty().toDigestSet()
            val archiveSet = archive.signatures.orEmpty().toDigestSet()
            installedSet.isNotEmpty() && installedSet == archiveSet
        }
    }

    private fun Array<out Signature?>.toDigestSet(): Set<String> =
        mapNotNullTo(LinkedHashSet(size)) { sig ->
            if (sig == null) return@mapNotNullTo null
            val digest = MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
            digest.joinToString(separator = "") { "%02x".format(it) }
        }

    private companion object {
        const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    }
}
