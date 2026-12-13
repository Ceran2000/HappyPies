package pl.ceranka.happypies.data.material

interface MaterialRepository {

    @Throws(Exception::class)
    suspend fun createMaterial(material: NewMaterial): String
}