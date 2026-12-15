package com.calcfloat

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build

class UpdateInstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_INSTALL_RESULT) return

        val language = AppLocalization.loadLanguage(context)
        val strings = AppLocalization.strings(language)
        val status = intent.getIntExtra(
            PackageInstaller.EXTRA_STATUS,
            PackageInstaller.STATUS_FAILURE
        )

        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }

                if (confirmIntent == null) {
                    UpdateChecker.cleanupCachedUpdates(context)
                    UpdateChecker.emitInstallEvent(
                        UpdateInstallEvent.Error(strings.installerOpenError)
                    )
                    return
                }

                try {
                    confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(confirmIntent)
                    UpdateChecker.emitInstallEvent(UpdateInstallEvent.PendingUserConfirmation)
                } catch (_: Exception) {
                    UpdateChecker.cleanupCachedUpdates(context)
                    UpdateChecker.emitInstallEvent(
                        UpdateInstallEvent.Error(strings.installerOpenError)
                    )
                }
            }

            PackageInstaller.STATUS_SUCCESS -> {
                UpdateChecker.cleanupCachedUpdates(context)
                UpdateChecker.emitInstallEvent(UpdateInstallEvent.Success)
            }

            PackageInstaller.STATUS_FAILURE_ABORTED -> {
                UpdateChecker.cleanupCachedUpdates(context)
                UpdateChecker.emitInstallEvent(UpdateInstallEvent.Cancelled)
            }

            PackageInstaller.STATUS_FAILURE_STORAGE -> {
                UpdateChecker.cleanupCachedUpdates(context)
                UpdateChecker.emitInstallEvent(
                    UpdateInstallEvent.Error(strings.updateStorageError)
                )
            }

            PackageInstaller.STATUS_FAILURE_CONFLICT,
            PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> {
                UpdateChecker.cleanupCachedUpdates(context)
                UpdateChecker.emitInstallEvent(
                    UpdateInstallEvent.Error(strings.updateConflictError)
                )
            }

            PackageInstaller.STATUS_FAILURE_INVALID -> {
                UpdateChecker.cleanupCachedUpdates(context)
                UpdateChecker.emitInstallEvent(
                    UpdateInstallEvent.Error(strings.invalidUpdatePackageError)
                )
            }

            PackageInstaller.STATUS_FAILURE_BLOCKED -> {
                UpdateChecker.cleanupCachedUpdates(context)
                UpdateChecker.emitInstallEvent(
                    UpdateInstallEvent.Error(strings.unknownSourcesPermissionRequired)
                )
            }

            else -> {
                UpdateChecker.cleanupCachedUpdates(context)
                UpdateChecker.emitInstallEvent(
                    UpdateInstallEvent.Error(strings.installerOpenError)
                )
            }
        }
    }

    companion object {
        const val ACTION_INSTALL_RESULT = "com.calcfloat.action.INSTALL_RESULT"
        const val EXTRA_SESSION_ID = "com.calcfloat.extra.SESSION_ID"
    }
}
