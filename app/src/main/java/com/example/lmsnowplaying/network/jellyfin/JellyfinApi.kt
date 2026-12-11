package com.example.lmsnowplaying.network.jellyfin

import android.content.Context
import com.example.lmsnowplaying.settings.AppConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.exception.ApiClientException
import org.jellyfin.sdk.api.client.extensions.artistsApi
import org.jellyfin.sdk.api.client.extensions.authenticateUserByName
import org.jellyfin.sdk.api.client.extensions.imageApi
import org.jellyfin.sdk.api.client.extensions.searchApi
import org.jellyfin.sdk.api.client.extensions.userApi
import org.jellyfin.sdk.createJellyfin
import org.jellyfin.sdk.model.ClientInfo
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType

object JellyfinApi {

    // Read fresh from AppConfig.current on every call rather than caching,
    // so re-saving settings later (see NavState.showSettings) actually takes
    // effect without an app restart.

    private lateinit var ApiClient: ApiClient
    var APITOKEN : String? = null
        private set

    fun SetAPIToken(_context: Context){

        val settings = AppConfig.current
        // Not set up (no key, or no address): leave Jellyfin out.
        if(settings.jellyfinApiKey.isBlank() || settings.jellyfinUrl.isBlank()) return

        val jellyfin = createJellyfin{
            clientInfo = ClientInfo("LMS Jellyfin", "0.0.0")
            context = _context
        }

        val api = jellyfin.createApi(
            baseUrl = settings.jellyfinUrl,
            accessToken = settings.jellyfinApiKey
        )

        ApiClient = api

        val userApi = api.userApi

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val authenticationResult by userApi.authenticateUserByName(
                    username = settings.jellyfinUsername,
                    password = settings.jellyfinPassword,
                )
                api.update(accessToken = authenticationResult.accessToken)
                APITOKEN = api.accessToken
            }catch (err: kotlinx.coroutines.CancellationException){
                throw err
            }catch (err: Exception){
                println("Something went wrong: ${err.message}")
            }
        }
    }

    // Backdrops of an artist: every one comes by once, in random order, before a new round starts
    // (the first of a new round is never the last of the round before).
    private val lastBackdrop = HashMap<String, Int>()
    private val backdropCount = HashMap<String, Int>()
    private val backdropBag = HashMap<String, ArrayDeque<Int>>()

    private fun pickBackdrop(artistName: String, count: Int): Int {
        val key = artistName.lowercase()
        if (backdropCount[key] != count) { backdropBag.remove(key); lastBackdrop.remove(key) }
        backdropCount[key] = count
        if (count <= 1) return 0
        var bag = backdropBag[key]
        if (bag == null || bag.isEmpty()) {
            val round = (0 until count).shuffled().toMutableList()
            val last = lastBackdrop[key]
            if (last != null && round.first() == last) round.add(round.removeAt(0))
            bag = ArrayDeque(round)
            backdropBag[key] = bag
        }
        val next = bag.removeFirst()
        lastBackdrop[key] = next
        return next
    }

    // Backdrop number to use for this artist now (0 when Jellyfin has one or none, or cannot be asked).
    suspend fun GetBackdropIndex(artistName: String): Int {
        if (!::ApiClient.isInitialized) return 0
        val known = backdropCount[artistName.lowercase()]
        if (known != null) return pickBackdrop(artistName, known)
        return try {
            withContext(Dispatchers.IO) {
                val found = ApiClient.artistsApi.getArtists(searchTerm = artistName, limit = 10).content.items.orEmpty()
                    .filter { it.name.equals(artistName, ignoreCase = true) }
                val artist = found.firstOrNull { !it.backdropImageTags.isNullOrEmpty() } ?: found.firstOrNull()
                pickBackdrop(artistName, artist?.backdropImageTags?.size ?: 0)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            0
        }
    }

    suspend fun GetArtistUrl(artistName: String): String?{

        // Jellyfin not set up (see SetAPIToken): nothing to look up.
        if (!::ApiClient.isInitialized) return ""

        val searchApi = ApiClient.searchApi
        val artistApi = ApiClient.artistsApi
        val imageApi = ApiClient.imageApi

        var imageUrl: String? = ""

        val result = CoroutineScope(Dispatchers.IO).async{
            // Not nameStartsWith: Jellyfin finds nothing with it for a name with an apostrophe ("Guns N' Roses").
            // Of the artists found, only one with exactly this name is used, the one with a backdrop first.
            val found = artistApi.getArtists(searchTerm = artistName, limit = 10).content.items.orEmpty()
                .filter { it.name.equals(artistName, ignoreCase = true) }
            val artist = found.firstOrNull { !it.backdropImageTags.isNullOrEmpty() } ?: found.firstOrNull()
            if(artist != null){
                imageUrl = imageApi.getItemImageUrl(
                    itemId = artist.id, imageType = ImageType.BACKDROP,
                    imageIndex = pickBackdrop(artistName, artist.backdropImageTags?.size ?: 0),
                )
            }else{
                val search = searchApi.getSearchHints(searchTerm = artistName, includeItemTypes = setOf(BaseItemKind.MUSIC_ARTIST))
                if(search.content.searchHints.isNotEmpty()){
                    var _index = 0
                    search.content.searchHints.forEachIndexed { index, e ->
                        if (e.name.equals(artistName)){
                            _index = index
                        }
                    }
                    imageUrl = imageApi.getItemImageUrl(itemId = search.content.searchHints[_index].id, imageType = ImageType.BACKDROP)
                }
            }
        }
        try {
            result.await()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            println("Jellyfin artist lookup failed: ${e.message}")
            return ""
        }
        return imageUrl
    }

    // Photo candidates of one artist for the info view: the portrait first, then the backdrop. Only an
    // artist whose name matches exactly is used, so a similar name never shows someone else's photo.
    suspend fun GetArtistImageUrls(artistName: String): List<String> {
        if (!::ApiClient.isInitialized) return emptyList()
        return try {
            withContext(Dispatchers.IO) {
                val items = ApiClient.artistsApi.getArtists(searchTerm = artistName, limit = 5).content.items.orEmpty()
                val hit = items.firstOrNull { it.name.equals(artistName, ignoreCase = true) } ?: return@withContext emptyList()
                listOf(ImageType.PRIMARY, ImageType.BACKDROP).map { ApiClient.imageApi.getItemImageUrl(itemId = hit.id, imageType = it) }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            println("Jellyfin artist photo lookup failed: ${e.message}")
            emptyList()
        }
    }

}
