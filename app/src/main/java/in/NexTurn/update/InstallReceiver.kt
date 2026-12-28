package in.NexTurn.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import in.NexTurn.util.AppLog

/** Receives the installer's result and shows Android's "Update this app?" prompt. */
class InstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION") intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                }
                if (confirm != null) {
                    // Kept, as Android doesn't show it while another app is open.
                    Updater.prompt = confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    try {
                        context.startActivity(confirm)
                    } catch (e: Exception) {
                        AppLog.d("Update", "Couldn't show the install prompt: $e")
                    }
                } else {
                    Updater.finished(false, "Android didn't show the install prompt.")
                }
            }
            PackageInstaller.STATUS_SUCCESS -> {
                AppLog.d("Update", "Installed ${intent.getStringExtra(EXTRA_VERSION)}")
                Updater.finished(true, null)
            }
<<<<<<< HEAD:app/src/main/java/in/NexTurn/update/InstallReceiver.kt
            PackageInstaller.STATUS_FAILURE_CONFLICT -> {
                // Signed with a different key from the installed app, which
                // happens once when the app moves to its release key.
                AppLog.d("Update", "Install ended: signature conflict, $message")
                Updater.finished(
                    false,
                    "This update is signed with NexTurn's new release key, so Android can't install it over this " +
                        "version. Uninstall NexTurn, then install the new version from GitHub. This is needed only once.",
                )
            }
=======
>>>>>>> d045037d5d5ba95c19544afda61765ad71b633d8:app/src/main/java/com/th4rv4/zukinav/update/InstallReceiver.kt
            else -> {
                AppLog.d("Update", "Install ended: status $status, $message")
                Updater.finished(false, InstallErrors.explain(status, message))
            }
        }
    }

    companion object {
        const val EXTRA_VERSION = "version"
    }
}
