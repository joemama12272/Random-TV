package com.lilb21.randomtv

import android.content.Context
import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin
import com.lagradost.cloudstream3.plugins.Plugin
import com.lagradost.cloudstream3.utils.ExtractorLink
import kotlinx.coroutines.CancellationException

@CloudstreamPlugin
class RandomTVPlugin : Plugin() {
    override fun load(context: Context) {
        registerMainAPI(RandomTV())
    }
}

class RandomTV : MainAPI() {
    override var name = "Random TV"
    override var mainUrl = "https://github.com/joemama12272/Random-TV"
    override var lang = "en"
    override val hasMainPage = true
    override val supportedTypes = setOf(TvType.Movie)
    override val mainPage = mainPageOf("random" to "Shuffle")
    private val configUrl = "https://raw.githubusercontent.com/joemama12272/Random-TV/HEAD/shows.txt"
    private val defaults = """
        Family Guy | 1-12
        Malcolm in the Middle | 1-3
        The Simpsons | 1-20
        Everybody Hates Chris | 1-3
    """.trimIndent()
    private data class Choice(val title: String, val seasons: Set<Int>)

    private suspend fun choices(): List<Choice> {
        val content = try {
            val response = app.get(configUrl, cacheTime = 0)
            if (response.code == 200) response.text else defaults
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            defaults
        }
        return content.removePrefix("\uFEFF").lineSequence().map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }.map { line ->
                val parts = line.split('|', limit = 2)
                require(parts.size == 2 && parts[0].isNotBlank()) { "Invalid shows.txt line: $line" }
                val seasons = parts[1].split(',').flatMap { token ->
                    val ends = token.trim().split('-').map { it.trim().toInt() }
                    require(ends.size in 1..2 && ends.first() in 1..999 && ends.last() in ends.first()..999) { "Invalid season range: $token" }
                    (ends.first()..ends.last()).toList()
                }.toSet()
                Choice(parts[0].trim(), seasons)
            }.toList().also { require(it.isNotEmpty()) { "No shows configured in shows.txt" } }
    }

    private fun provider(): MainAPI = APIHolder.getApiFromNameNull("StreamPlay")
        ?: error("StreamPlay is not loaded. Install and enable it first.")

    private fun tile() = newMovieSearchResponse("Random Episode", "$mainUrl/random", TvType.Movie) {
    posterUrl = "https://raw.githubusercontent.com/joemama12272/Random-TV/main/randomtv-poster.png"
}

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse =
        newHomePageResponse(request, if (page == 1) listOf(tile()) else emptyList(), false)

    override suspend fun search(query: String): List<SearchResponse> =
        if ("Random Episode".contains(query, ignoreCase = true)) listOf(tile()) else emptyList()

    override suspend fun load(url: String): LoadResponse {
        val api = provider()
        val failures = mutableListOf<String>()
        // Each configured series has equal probability when all are available.
        for (choice in choices().shuffled()) {
            try {
                val result = api.search(choice.title).orEmpty().firstOrNull {
                    it.name.equals(choice.title, ignoreCase = true)
                } ?: error("Exact title not found")
                val show = api.load(result.url) as? TvSeriesLoadResponse ?: error("Not a TV series response")
                val eligible = show.episodes.filter { ep ->
                    (ep.season ?: 0) in choice.seasons && (ep.episode ?: 0) > 0
                }.distinctBy { it.season to it.episode }
                val ep = eligible.randomOrNull() ?: error("No episodes in selected seasons")
                val code = "S%02dE%02d".format(ep.season, ep.episode)
                return newMovieLoadResponse("${choice.title} - $code", "$mainUrl/episode/${java.util.UUID.randomUUID()}", TvType.Movie, ep.data) {
                    posterUrl = show.posterUrl
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failures += "${choice.title}: ${e.message}"
            }
        }
        error("No eligible episodes found. ${failures.joinToString("; ")}")
    }

    // Reuse the installed provider's normal playback interface, without adding any media sources.
    override suspend fun loadLinks(data: String, isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit, callback: (ExtractorLink) -> Unit): Boolean =
        provider().loadLinks(data, isCasting, subtitleCallback, callback)
}
