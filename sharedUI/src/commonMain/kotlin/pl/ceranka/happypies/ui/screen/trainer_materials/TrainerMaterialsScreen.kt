package pl.ceranka.happypies.ui.screen.trainer_materials

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.materials_add
import happypies.sharedui.generated.resources.materials_title
import happypies.sharedui.generated.resources.materials_trainer_subtitle
import org.jetbrains.compose.resources.stringResource
import pl.ceranka.happypies.ui.common.SignedInScreenScaffold

@Composable
fun TrainerMaterialsScreen(onAddMaterialClick: () -> Unit) {
    SignedInScreenScaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddMaterialClick,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(Res.string.materials_add)) }
            )
        }
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Text(text = stringResource(Res.string.materials_title), style = MaterialTheme.typography.headlineLarge)
            Text(
                text = stringResource(Res.string.materials_trainer_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}