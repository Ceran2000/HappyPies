package pl.ceranka.happypies.data.material

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow

interface MaterialRepository {

    /** The trainer's materials, newest first, in pages; a malformed one comes as [MaterialEntry.Unreadable]. */
    fun trainerMaterials(trainerId: String): Flow<PagingData<MaterialEntry>>

    /** Emits when [trainerMaterials] reloaded from the device cache because the server was unreachable. */
    val cachedReloads: Flow<Unit>

    /** Emits after this app deleted a material. */
    val materialDeletions: Flow<Unit>

    @Throws(Exception::class)
    suspend fun getMaterial(materialId: String): Material

    @Throws(Exception::class)
    suspend fun createMaterial(material: NewMaterial): String

    @Throws(Exception::class)
    suspend fun deleteMaterial(materialId: String)
}