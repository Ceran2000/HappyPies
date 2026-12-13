package pl.ceranka.happypies.data.material

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import pl.ceranka.happypies.data.media.MediaItem

interface MaterialRepository {

    /** The trainer's materials, newest first, in pages; a malformed one comes as [MaterialEntry.Unreadable]. */
    fun trainerMaterials(trainerId: String): Flow<PagingData<MaterialEntry>>

    /** The materials the client has access to, newest first, in pages; a malformed one comes as [MaterialEntry.Unreadable]. */
    fun clientMaterials(clientId: String): Flow<PagingData<MaterialEntry>>

    /** Emits when a material list reloaded from the device cache because the server was unreachable. */
    val cachedReloads: Flow<Unit>

    /** Emits after this app deleted a material. */
    val materialDeletions: Flow<Unit>

    /** Emits the id of a material this app updated. */
    val materialUpdates: Flow<String>

    @Throws(Exception::class)
    suspend fun getMaterial(materialId: String): Material

    @Throws(Exception::class)
    suspend fun createMaterial(material: NewMaterial): String

    @Throws(Exception::class)
    suspend fun updateMaterial(materialId: String, title: String, description: String?, media: List<MediaItem>)

    @Throws(Exception::class)
    suspend fun updateMaterialAccess(materialId: String, clientIds: List<String>)

    @Throws(Exception::class)
    suspend fun deleteMaterial(materialId: String)
}