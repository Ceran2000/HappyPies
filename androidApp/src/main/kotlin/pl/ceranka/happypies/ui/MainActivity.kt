package pl.ceranka.happypies.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import pl.ceranka.happypies.App
import pl.ceranka.happypies.BuildConfig
import pl.ceranka.happypies.infrastructure.app_links.AppLinks

class MainActivity : ComponentActivity(), KoinComponent {

    private val appLinks: AppLinks by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            openLink(intent)
        }

        setContent {
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openLink(intent)
    }

    private fun openLink(intent: Intent) {
        if (intent.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        val link = when {
            isLinkOf(uri, BuildConfig.APP_LINK_HOST) -> uri
            isLinkOf(uri, BuildConfig.AUTH_LINK_HOST) -> uri.wrappedAuthLink() ?: return
            else -> return
        }
        val path = link.path ?: return
        appLinks.open(path, link.queryParameters())
    }

    private fun isLinkOf(uri: Uri, host: String): Boolean = uri.scheme == "https" && uri.host == host
}

// Firebase wraps the email action link: /__/auth/links?link=<action link>.
private fun Uri.wrappedAuthLink(): Uri? = getQueryParameter("link")?.let { Uri.parse(it) }

private fun Uri.queryParameters(): Map<String, String> =
    queryParameterNames.mapNotNull { name -> getQueryParameter(name)?.let { name to it } }.toMap()