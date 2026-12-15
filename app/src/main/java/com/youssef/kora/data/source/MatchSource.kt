package com.youssef.kora.data.source

import com.youssef.kora.data.Channel
import com.youssef.kora.data.Match

/**
 * One place matches come from. The UI only ever sees [Match], so replacing a dead provider means
 * writing one class and adding it to the registry: nothing above this line changes.
 */
interface MatchSource {
    val id: String

    /** False for a source that needs a key or an account it does not have; the registry skips it. */
    val isConfigured: Boolean get() = true

    suspend fun matches(): List<Match>
}

/** One place the free official channel list comes from. Channels are not fixtures. */
interface ChannelSource {
    val id: String

    val isConfigured: Boolean get() = true

    suspend fun channels(): List<Channel>
}
