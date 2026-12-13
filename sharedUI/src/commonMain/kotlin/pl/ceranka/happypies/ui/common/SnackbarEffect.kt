package pl.ceranka.happypies.ui.common

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

@Composable
fun SnackbarEffect(messages: Flow<StringResource>, snackbarHostState: SnackbarHostState) {
    val scope = rememberCoroutineScope()
    EventEffect(messages) { message ->
        scope.launch { snackbarHostState.showSnackbar(getString(message)) }
    }
}