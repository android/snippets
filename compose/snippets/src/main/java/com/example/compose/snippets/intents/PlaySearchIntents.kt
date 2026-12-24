/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.compose.snippets.intents

import android.app.SearchManager
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity

internal class PlaySearchActivity : ComponentActivity() {
    internal var lastHandledSearch: String? = null
        private set

    // [START android_intents_common_play_search_handler]
    override fun onCreate(savedInstanceState: Bundle?) {
        // [START_EXCLUDE]
        super.onCreate(savedInstanceState)
        // [END_EXCLUDE]
        if (intent.action?.compareTo(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH) == 0) {

            val mediaFocus: String? = intent.getStringExtra(MediaStore.EXTRA_MEDIA_FOCUS)
            val query: String? = intent.getStringExtra(SearchManager.QUERY)

            // Some of these extras might not be available depending on the search mode.
            val album: String? = intent.getStringExtra(MediaStore.EXTRA_MEDIA_ALBUM)
            val artist: String? = intent.getStringExtra(MediaStore.EXTRA_MEDIA_ARTIST)
            val genre: String? = intent.getStringExtra("android.intent.extra.genre")
            val title: String? = intent.getStringExtra(MediaStore.EXTRA_MEDIA_TITLE)

            // Determine the search mode and use the corresponding extras.
            when {
                mediaFocus == null -> {
                    // 'Unstructured' search mode (backward compatible).
                    playUnstructuredSearch(query)
                }
                mediaFocus.compareTo("vnd.android.cursor.item/*") == 0 -> {
                    if (query?.isNotEmpty() == true) {
                        // 'Unstructured' search mode.
                        playUnstructuredSearch(query)
                    } else {
                        // 'Any' search mode.
                        playResumeLastPlaylist()
                    }
                }
                mediaFocus.compareTo(MediaStore.Audio.Genres.ENTRY_CONTENT_TYPE) == 0 -> {
                    // 'Genre' search mode.
                    playGenre(genre)
                }
                mediaFocus.compareTo(MediaStore.Audio.Artists.ENTRY_CONTENT_TYPE) == 0 -> {
                    // 'Artist' search mode.
                    playArtist(artist, genre)
                }
                mediaFocus.compareTo(MediaStore.Audio.Albums.ENTRY_CONTENT_TYPE) == 0 -> {
                    // 'Album' search mode.
                    playAlbum(album, artist)
                }
                mediaFocus.compareTo("vnd.android.cursor.item/audio") == 0 -> {
                    // 'Song' search mode.
                    playSong(album, artist, genre, title)
                }
            }
        }
    }
    // [END android_intents_common_play_search_handler]

    private fun playUnstructuredSearch(query: String?) {
        lastHandledSearch = "unstructured:$query"
    }

    private fun playResumeLastPlaylist() {
        lastHandledSearch = "any"
    }

    private fun playGenre(genre: String?) {
        lastHandledSearch = "genre:$genre"
    }

    private fun playArtist(artist: String?, genre: String?) {
        lastHandledSearch = "artist:$artist:$genre"
    }

    private fun playAlbum(album: String?, artist: String?) {
        lastHandledSearch = "album:$album:$artist"
    }

    private fun playSong(album: String?, artist: String?, genre: String?, title: String?) {
        lastHandledSearch = "song:$album:$artist:$genre:$title"
    }
}
