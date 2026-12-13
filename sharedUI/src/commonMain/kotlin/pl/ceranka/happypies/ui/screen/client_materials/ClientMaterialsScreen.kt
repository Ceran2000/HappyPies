package pl.ceranka.happypies.ui.screen.client_materials

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.materials_client_subtitle
import happypies.sharedui.generated.resources.materials_title
import org.jetbrains.compose.resources.stringResource
import pl.ceranka.happypies.ui.component.SignedInScreenScaffold

@Composable
fun ClientMaterialsScreen() {
    SignedInScreenScaffold { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Text(text = stringResource(Res.string.materials_title), style = MaterialTheme.typography.headlineLarge)
            Text(
                text = stringResource(Res.string.materials_client_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}