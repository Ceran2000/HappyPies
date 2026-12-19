package pl.ceranka.happypies.firebase.firestore

import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.testing.TestPager
import kotlinx.coroutines.test.runTest
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.firebase.firestore.FakeFirestoreGateway.PageRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class FirestorePagingSourceTest {

    private val gateway = FakeFirestoreGateway()
    private val config = PagingConfig(pageSize = 10, initialLoadSize = 20)
    private var cachedRefreshes = 0

    private fun query(limit: Int) = CollectionQuery(collection = "things", limit = limit)

    private fun pager() = TestPager(
        config,
        FirestorePagingSource(gateway, firstPageQuery = { query(it) }, toItem = { it.id }, onCachedRefresh = { cachedRefreshes++ })
    )

    private fun documents(count: Int) = (1..count).map { FirestoreDocument("d$it", emptyMap()) }

    @Test
    fun firstPageUsesTheQueryAndTheNextOneTheCursor() = runTest {
        gateway.pageDocuments = documents(25)
        val pager = pager()

        pager.refresh()
        val second = assertIs<PagingSource.LoadResult.Page<PageCursor, String>>(pager.append())

        assertEquals(listOf(query(20)), gateway.pageQueries)
        assertEquals(listOf(PageRequest(0, 20), PageRequest(20, 10)), gateway.pageRequests)
        assertEquals((21..25).map { "d$it" }, second.data)
        assertNull(second.nextKey)
    }

    @Test
    fun readFailureIsALoadError() = runTest {
        gateway.pageError = DataException.PermissionDenied("denied")

        val result = assertIs<PagingSource.LoadResult.Error<PageCursor, String>>(pager().refresh())

        assertIs<DataException.PermissionDenied>(result.throwable)
    }

    @Test
    fun refreshFromCacheIsReported() = runTest {
        gateway.pageDocuments = documents(30)
        gateway.pageFromCache = true
        val pager = pager()

        pager.refresh()
        pager.append()

        assertEquals(1, cachedRefreshes)
    }

    @Test
    fun refreshFromServerIsNotReported() = runTest {
        gateway.pageDocuments = documents(30)

        pager().refresh()

        assertEquals(0, cachedRefreshes)
    }
}