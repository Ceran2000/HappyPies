package pl.ceranka.happypies.firebase.firestore

import androidx.paging.PagingSource
import androidx.paging.PagingState
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException

class FirestorePagingSource<T : Any>(
    private val gateway: FirestoreGateway,
    private val firstPageQuery: (limit: Int) -> CollectionQuery,
    private val toItem: (FirestoreDocument) -> T,
    private val onCachedRefresh: () -> Unit
) : PagingSource<PageCursor, T>() {

    private val log = Logger.withTag("FirestorePagingSource")

    override suspend fun load(params: LoadParams<PageCursor>): LoadResult<PageCursor, T> =
        try {
            val page = (params.key?.nextPage(params.loadSize)
                ?: gateway.queryPage(query = firstPageQuery(params.loadSize))).pageOrThrow()

            if (params is LoadParams.Refresh && page.isFromCache) onCachedRefresh()

            LoadResult.Page(
                data = page.documents.map { toItem(it) },
                prevKey = null,
                nextKey = page.next.takeIf { page.documents.size == params.loadSize }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log.e(e) { "Loading a page of ${firstPageQuery(params.loadSize).collection} failed" }
            LoadResult.Error(e)
        }

    override fun getRefreshKey(state: PagingState<PageCursor, T>): PageCursor? = null
}