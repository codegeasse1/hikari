package com.hikari.app.data

/** A14 C9-C11: page server lists 10 at a time; UI publishes in 500ms batches
 *  off the main thread so 100+ servers never jank. DetailScreen already streams
 *  via onServers/live publish; feed it [page] slices. */
object ServerListPager {
    const val PAGE = 10
    const val BATCH_MS = 500L
    fun page(list: List<StreamSource>, loaded: Int): List<StreamSource> = list.take(loaded.coerceAtLeast(PAGE))
    fun hasMore(list: List<StreamSource>, loaded: Int): Boolean = list.size > loaded.coerceAtLeast(PAGE)
}
