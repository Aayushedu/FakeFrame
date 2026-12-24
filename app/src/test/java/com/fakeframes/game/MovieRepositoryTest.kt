package com.fakeframes.game

import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class MovieRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private class FileCacheStore(private val file: File) : CacheStore {
        override fun readText(): String? = if (file.exists()) file.readText(Charsets.UTF_8) else null
        override fun writeText(text: String) {
            file.parentFile?.mkdirs()
            file.writeText(text, Charsets.UTF_8)
        }
        override fun clear() {
            file.delete()
        }
    }

    @Test
    fun syncWikidata_parsesClaimsFiltersTitleLeaksExcludesGenresFromCluesAndSurvivesRestart() = runTest {
        val transport = WikidataTransport { url ->
            when {
                url.contains("list=search") -> JSONObject("""{"query":{"search":[{"title":"Q192724"}]}}""")
                url.contains("ids=Q192724") -> JSONObject(
                    """
                    {
                      "entities": {
                        "Q192724": {
                          "labels": {"en": {"value": "Iron Man"}},
                          "claims": {
                            "P577": [{"mainsnak":{"datavalue":{"value":{"time":"+2008-05-02T00:00:00Z"}}}}],
                            "P364": [{"mainsnak":{"datavalue":{"value":{"id":"Q1860"}}}}],
                            "P136": [{"mainsnak":{"datavalue":{"value":{"id":"Q200"}}}}],
                            "P921": [{"mainsnak":{"datavalue":{"value":{"id":"Q201"}}}},{"mainsnak":{"datavalue":{"value":{"id":"Q202"}}}}],
                            "P674": [{"mainsnak":{"datavalue":{"value":{"id":"Q203"}}}}],
                            "P161": [{"mainsnak":{"datavalue":{"value":{"id":"Q204"}}}}],
                            "P57": [{"mainsnak":{"datavalue":{"value":{"id":"Q205"}}}}]
                          }
                        }
                      }
                    }
                    """.trimIndent()
                )
                else -> JSONObject(
                    """
                    {
                      "entities": {
                        "Q200": {"labels": {"en": {"value": "Superhero film"}}},
                        "Q201": {"labels": {"en": {"value": "Iron armor"}}},
                        "Q202": {"labels": {"en": {"value": "Inventor"}}},
                        "Q203": {"labels": {"en": {"value": "Tony Stark"}}},
                        "Q204": {"labels": {"en": {"value": "Robert Downey Jr."}}},
                        "Q205": {"labels": {"en": {"value": "Jon Favreau"}}}
                      }
                    }
                    """.trimIndent()
                )
            }
        }

        val cacheFile = tempFolder.newFile("wikidata-genres.json")
        cacheFile.delete()
        val repo = MovieRepository(FileCacheStore(cacheFile), transport)

        val synced = repo.syncWikidata("en", 1, emptyList())
        assertEquals(1, synced.size)
        val movie = synced.single()
        assertEquals(192724, movie.id)
        assertEquals("Iron Man", movie.title)
        assertEquals("2008", movie.year)
        assertEquals("en", movie.language)
        assertEquals(listOf("Superhero film"), movie.genres)
        assertEquals(listOf("Jon Favreau"), movie.directors)
        // "Iron armor" leaks "Iron" from "Iron Man", and "Superhero film" is a genre
        assertFalse(movie.clues.any { it.contains("Iron", ignoreCase = true) })
        assertFalse(movie.clues.any { it.contains("Superhero", ignoreCase = true) })
        assertTrue(movie.clues.contains("Theme: Inventor"))
        assertTrue(movie.clues.contains("Character: Tony Stark"))
        assertTrue(movie.clues.contains("Actor: Robert Downey Jr."))
        assertEquals(listOf("Genre: Superhero", "Actor: Robert Downey Jr."), impostorCluesFor(movie))

        // Fresh offline repository instance reads cached JSON cleanly (simulated app restart)
        val offlineRepo = MovieRepository(FileCacheStore(cacheFile), WikidataTransport { throw IOException("Offline") })
        val reloaded = offlineRepo.load()
        assertEquals(synced, reloaded)
    }

    @Test
    fun refreshCached_enrichesMissingFieldsAndPreservesOnNetworkFailure() = runTest {
        val existing = listOf(Movie(44578, "Titanic", "", "en", listOf("Theme: Disaster")))
        val cacheFile = tempFolder.newFile("wikidata-genres.json")
        val seedRepo = MovieRepository(FileCacheStore(cacheFile), WikidataTransport { throw IOException("Unused") })
        seedRepo.save(existing)

        // Failed network refresh leaves existing cache intact
        val failingRepo = MovieRepository(FileCacheStore(cacheFile), WikidataTransport { throw IOException("Offline") })
        val err = runCatching { failingRepo.refreshCached(existing) }
        assertTrue(err.isFailure)
        assertEquals(existing, failingRepo.load())

        // Successful refresh adds newly available year and actor without erasing prior clues
        val refreshTransport = WikidataTransport { url ->
            if (url.contains("ids=Q44578")) {
                JSONObject(
                    """
                    {
                      "entities": {
                        "Q44578": {
                          "labels": {"en": {"value": "Titanic"}},
                          "claims": {
                            "P577": [{"mainsnak":{"datavalue":{"value":{"time":"+1997-12-19T00:00:00Z"}}}}],
                            "P161": [{"mainsnak":{"datavalue":{"value":{"id":"Q301"}}}}]
                          }
                        }
                      }
                    }
                    """.trimIndent()
                )
            } else {
                JSONObject("""{"entities":{"Q301":{"labels":{"en":{"value":"Kate Winslet"}}}}}""")
            }
        }
        val okRepo = MovieRepository(FileCacheStore(cacheFile), refreshTransport)
        val (refreshed, changedCount) = okRepo.refreshCached(existing)
        assertEquals(1, changedCount)
        assertEquals("1997", refreshed.single().year)
        assertTrue(refreshed.single().clues.contains("Theme: Disaster"))
        assertTrue(refreshed.single().clues.contains("Actor: Kate Winslet"))
    }

    @Test
    fun load_reportsCorruptionAndParsesLegacySchemaWithoutGenresField() = runTest {
        val cacheFile = tempFolder.newFile("wikidata-genres.json")
        cacheFile.writeText("{corrupt json")
        val repo = MovieRepository(FileCacheStore(cacheFile))

        assertTrue(runCatching { repo.load() }.isFailure)
        assertEquals("{corrupt json", cacheFile.readText())

        // Legacy JSON written by older baseline app without "genres" still loads cleanly
        cacheFile.writeText("""[{"id":999,"title":"Legacy Classic","year":"1994","language":"en","clues":["Theme: Redemption"]}]""")
        val loaded = repo.load()
        assertEquals(1, loaded.size)
        assertEquals("Legacy Classic", loaded.single().title)
        assertTrue(loaded.single().genres.isEmpty())
    }

    @Test
    fun clearCache_preservesBundledOfflineLibraryAndDeduplicatesByTitleYear() = runTest {
        val sampleBundled = Movie(
            id = -105525650,
            title = "The Goat Life",
            year = "2024",
            language = "ml",
            clues = listOf("Actor: Prithviraj Sukumaran", "Character: Najib"),
            genres = listOf("Drama"),
            imdbId = "tt5525650",
            directors = listOf("Blessy"),
            rating = 7.1,
            votes = 51101,
            runtimeMinutes = 173
        )
        val fakeBundled = object : BundledMovieStore {
            override fun hasDatabase(): Boolean = true
            override fun totalDistinctCount(inMemoryMovies: List<Movie>): Int =
                if (inMemoryMovies.any { it.title.equals(sampleBundled.title, true) && it.year == sampleBundled.year }) 0 else 1

            override fun countMatchingByLanguage(
                languages: Collection<String>,
                releaseDecade: Int,
                allowCharacters: Boolean,
                minClues: Int,
                inMemoryMovies: List<Movie>
            ): Map<String, Int> {
                val distinct = totalDistinctCount(inMemoryMovies)
                return mapOf("all" to distinct, "ml" to distinct)
            }

            override fun countEligibleForPick(
                language: String,
                releaseDecade: Int,
                allowCharacters: Boolean,
                minClues: Int,
                inMemoryMovies: List<Movie>,
                recentIds: Set<Int>
            ): Int = if (sampleBundled.id in recentIds) 0 else totalDistinctCount(inMemoryMovies)

            override fun pickAtOffset(
                language: String,
                releaseDecade: Int,
                allowCharacters: Boolean,
                minClues: Int,
                inMemoryMovies: List<Movie>,
                recentIds: Set<Int>,
                offset: Int
            ): Movie? = if (countEligibleForPick(language, releaseDecade, allowCharacters, minClues, inMemoryMovies, recentIds) > 0) sampleBundled else null

            override fun previewMatching(
                language: String,
                releaseDecade: Int,
                allowCharacters: Boolean,
                minClues: Int,
                inMemoryMovies: List<Movie>,
                limit: Int
            ): List<Movie> = if (totalDistinctCount(inMemoryMovies) > 0) listOf(sampleBundled) else emptyList()
        }

        val cacheFile = tempFolder.newFile("wikidata-genres.json")
        val repo = MovieRepository(FileCacheStore(cacheFile), WikidataTransport { throw IOException("Offline") }, bundledStore = fakeBundled)
        repo.save(listOf(Movie(999999, "The Goat Life", "2024", "ml", listOf("Actor: Prithviraj Sukumaran"))))

        assertTrue(repo.isBundledDatabaseAvailable())
        // While cached copy exists, bundled store excludes duplicate
        assertEquals(0, repo.bundledTotalCount(repo.load()))
        // Clearing Wikidata cache must NOT destroy bundled library
        repo.clearCache()
        assertTrue(repo.load().isEmpty())
        assertEquals(1, repo.bundledTotalCount(emptyList()))
        assertEquals("The Goat Life", repo.previewBundled("ml", 0, true, 1, emptyList()).single().title)
    }

    @Test
    fun syncWikidata_requestsSitelinksDescSortAndParsesPopularityVotes() = runTest {
        var searchUrlSeen = ""
        val transport = WikidataTransport { url ->
            when {
                url.contains("list=search") -> {
                    searchUrlSeen = url
                    JSONObject("""{"query":{"search":[{"title":"Q25188"}]}}""")
                }
                url.contains("ids=Q25188") -> JSONObject(
                    """
                    {
                      "entities": {
                        "Q25188": {
                          "labels": {"en": {"value": "Inception"}},
                          "sitelinks": {"enwiki":{},"frwiki":{},"dewiki":{},"mlwiki":{}},
                          "claims": {
                            "P577": [{"mainsnak":{"datavalue":{"value":{"time":"+2010-07-16T00:00:00Z"}}}}],
                            "P364": [{"mainsnak":{"datavalue":{"value":{"id":"Q1860"}}}}],
                            "P136": [{"mainsnak":{"datavalue":{"value":{"id":"Q200"}}}}],
                            "P161": [{"mainsnak":{"datavalue":{"value":{"id":"Q201"}}}}]
                          }
                        }
                      }
                    }
                    """.trimIndent()
                )
                else -> JSONObject(
                    """
                    {
                      "entities": {
                        "Q200": {"labels": {"en": {"value": "Science fiction"}}},
                        "Q201": {"labels": {"en": {"value": "Leonardo DiCaprio"}}}
                      }
                    }
                    """.trimIndent()
                )
            }
        }
        val cacheFile = tempFolder.newFile("wikidata-pop.json")
        cacheFile.delete()
        val repo = MovieRepository(FileCacheStore(cacheFile), transport)
        val synced = repo.syncWikidata("en", 1, emptyList())
        assertTrue(searchUrlSeen.contains("srsort=sitelinks_desc"))
        assertEquals(2000, synced.single().votes)
    }
}
