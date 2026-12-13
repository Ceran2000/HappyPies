package pl.ceranka.happypies.ui.component.paging

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import org.jetbrains.compose.resources.stringResource
import pl.ceranka.happypies.ui.component.CenteredProgress
import pl.ceranka.happypies.ui.component.ErrorWithRetry
import pl.ceranka.happypies.ui.util.toUserMessage

val LazyPagingItems<*>.isEmpty: Boolean get() = itemCount == 0

val LazyPagingItems<*>.isRefreshing: Boolean get() = loadState.refresh is LoadState.Loading && !isEmpty

fun <T : Any> LazyListScope.pagingItems(
    items: LazyPagingItems<T>,
    key: (T) -> Any,
    contentType: (T) -> Any,
    emptyContent: @Composable () -> Unit,
    itemContent: @Composable (T) -> Unit
) {
    val refresh = items.loadState.refresh
    val append = items.loadState.append
    val isEmpty = items.isEmpty

    when (refresh) {
        is LoadState.Loading -> if (isEmpty) item(contentType = "progress") { CenteredProgress() }
        is LoadState.Error -> {
            item(contentType = "error") { PagingError(refresh, items) }
            return
        }
        is LoadState.NotLoading -> if (isEmpty) item(contentType = "empty") { emptyContent() }
    }
    items(
        count = items.itemCount,
        key = items.itemKey(key),
        contentType = items.itemContentType(contentType)
    ) { index ->
        items[index]?.let { itemContent(it) }
    }
    when (append) {
        is LoadState.Loading -> item(contentType = "progress") { CenteredProgress() }
        is LoadState.Error -> item(contentType = "error") { PagingError(append, items) }
        is LoadState.NotLoading -> Unit
    }
}

@Composable
private fun PagingError(error: LoadState.Error, items: LazyPagingItems<*>) {
    ErrorWithRetry(stringResource(error.error.toUserMessage()), onRetry = items::retry)
}