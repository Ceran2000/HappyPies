import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

abstract class GenerateIosAppConfig : DefaultTask() {

    @get:Input
    abstract val environment: Property<AppEnvironment>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val file = outputDir.file("pl/ceranka/happypies/config/IosAppConfig.kt").get().asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package pl.ceranka.happypies.config
            |
            |object IosAppConfig {
            |    const val ANDROID_PACKAGE_NAME = "${AppConfig.APPLICATION_ID}"
            |    const val PASSWORD_RESET_CONTINUE_URL = "${environment.get().passwordResetContinueUrl}"
            |}
            """.trimMargin()
        )
    }
}