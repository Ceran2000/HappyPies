package pl.ceranka.happypies.ui.feature.material_access

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.client_access_count
import happypies.sharedui.generated.resources.client_access_done
import happypies.sharedui.generated.resources.client_access_empty
import happypies.sharedui.generated.resources.client_access_hint
import happypies.sharedui.generated.resources.client_access_select_all
import org.jetbrains.compose.resources.stringResource
import pl.ceranka.happypies.ui.component.InitialsAvatar
import pl.ceranka.happypies.ui.component.ProgressButton

@Composable
fun ClientAccessList(
    state: ClientAccessUiState.ShowContent,
    onClientClick: (clientId: String) -> Unit,
    onSelectAllClick: () -> Unit,
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        header()
        if (state.showEmptyMessage) {
            Text(text = stringResource(Res.string.client_access_empty), style = MaterialTheme.typography.bodyLarge)
        } else {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                CheckRow(checked = state.allSelected, onClick = onSelectAllClick) {
                    Text(
                        text = stringResource(Res.string.client_access_select_all),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(Res.string.client_access_count, state.selectedCount, state.totalCount),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                state.clients.forEach { client ->
                    CheckRow(checked = client.selected, onClick = { onClientClick(client.id) }) {
                        InitialsAvatar(name = client.name, colorKey = client.id, modifier = Modifier.size(36.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = client.name, style = MaterialTheme.typography.titleSmall)
                            if (client.showDogNames) {
                                Text(
                                    text = client.dogNames,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        Text(
            text = stringResource(Res.string.client_access_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

@Composable
private fun CheckRow(checked: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onClick() })
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        content()
    }
}

@Composable
fun ClientAccessDoneBar(isSaving: Boolean, enabled: Boolean, onDoneClick: () -> Unit) {
    Box(
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        ProgressButton(text = stringResource(Res.string.client_access_done), isLoading = isSaving, enabled = enabled, onClick = onDoneClick)
    }
}