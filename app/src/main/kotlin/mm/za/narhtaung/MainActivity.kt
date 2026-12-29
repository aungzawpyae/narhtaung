package mm.za.narhtaung

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import mm.za.narhtaung.ui.NarHtaungRoot
import mm.za.narhtaung.ui.theme.NarHtaungTheme

class MainActivity : ComponentActivity() {
    /** Text from Android's Share menu, waiting to be turned into a download. */
    private var sharedText by mutableStateOf<String?>(null)

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) readSharedText(intent)
        askForNotifications()
        setContent {
            NarHtaungTheme {
                NarHtaungRoot(sharedText = sharedText, onSharedTextHandled = { sharedText = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readSharedText(intent)
    }

    private fun readSharedText(intent: Intent) {
        if (intent.action == Intent.ACTION_SEND) sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
    }

    /** Download progress and playback controls are notifications; Android 13+ needs the user's consent. */
    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val isGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!isGranted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
