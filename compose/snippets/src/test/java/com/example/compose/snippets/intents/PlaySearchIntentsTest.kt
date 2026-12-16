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
import android.content.Intent
import android.provider.MediaStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlaySearchIntentsTest {

    private fun launchWith(intent: Intent): String? =
        Robolectric.buildActivity(PlaySearchActivity::class.java, intent)
            .create()
            .get()
            .lastHandledSearch

    @Test
    fun nullAction_isIgnoredSafely() {
        val intent = Intent()
        assertNull(launchWith(intent))
    }

    @Test
    fun otherAction_isIgnored() {
        val intent = Intent(Intent.ACTION_VIEW)
        assertNull(launchWith(intent))
    }

    @Test
    fun nullFocus_runsUnstructuredSearch() {
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(SearchManager.QUERY, "billie jean")
        }
        assertEquals("unstructured:billie jean", launchWith(intent))
    }

    @Test
    fun wildcardFocusWithQuery_runsUnstructuredSearch() {
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            putExtra(SearchManager.QUERY, "thriller")
        }
        assertEquals("unstructured:thriller", launchWith(intent))
    }

    @Test
    fun wildcardFocusWithoutQuery_runsAnySearch() {
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            putExtra(SearchManager.QUERY, "")
        }
        assertEquals("any", launchWith(intent))
    }

    @Test
    fun genreFocus_runsGenreSearch() {
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, MediaStore.Audio.Genres.ENTRY_CONTENT_TYPE)
            putExtra("android.intent.extra.genre", "pop")
        }
        assertEquals("genre:pop", launchWith(intent))
    }

    @Test
    fun artistFocus_runsArtistSearch() {
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, MediaStore.Audio.Artists.ENTRY_CONTENT_TYPE)
            putExtra(MediaStore.EXTRA_MEDIA_ARTIST, "Michael Jackson")
            putExtra("android.intent.extra.genre", "pop")
        }
        assertEquals("artist:Michael Jackson:pop", launchWith(intent))
    }

    @Test
    fun albumFocus_runsAlbumSearch() {
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, MediaStore.Audio.Albums.ENTRY_CONTENT_TYPE)
            putExtra(MediaStore.EXTRA_MEDIA_ALBUM, "Thriller")
            putExtra(MediaStore.EXTRA_MEDIA_ARTIST, "Michael Jackson")
        }
        assertEquals("album:Thriller:Michael Jackson", launchWith(intent))
    }

    @Test
    fun songFocus_runsSongSearch() {
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/audio")
            putExtra(MediaStore.EXTRA_MEDIA_ALBUM, "Thriller")
            putExtra(MediaStore.EXTRA_MEDIA_ARTIST, "Michael Jackson")
            putExtra("android.intent.extra.genre", "pop")
            putExtra(MediaStore.EXTRA_MEDIA_TITLE, "Billie Jean")
        }
        assertEquals("song:Thriller:Michael Jackson:pop:Billie Jean", launchWith(intent))
    }

    @Test
    fun deprecatedPlaylistFocus_hasNoBranch() {
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/playlist")
            putExtra(SearchManager.QUERY, "workout")
        }
        assertNull(launchWith(intent))
    }
}
