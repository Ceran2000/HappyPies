package pl.ceranka.happypies.infrastructure.app_links

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

class AppLinks {

    private val channel = Channel<AppLink>(Channel.CONFLATED)
    val links: Flow<AppLink> = channel.receiveAsFlow()

    fun open(path: String, parameters: Map<String, String>) {
        channel.trySend(AppLink(path, parameters))
    }
}

data class AppLink(val path: String, val parameters: Map<String, String>)