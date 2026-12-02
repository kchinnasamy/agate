package com.lazydevs.gravel.store

import com.lazydevs.gravel.apps.LockerAppKind
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StoreApiTest {
    private val home = """
    {"applications":[
      {"id":"a1","uuid":"415f7861-7f83-4dfd-a00e-b26d554f65f2","title":"Fourier","author":"Turner","type":"watchface","hearts":3895,
       "icon_image":{"28x28":"","48x48":""},"list_image":{"144x144":"https://x/144","80x80":"https://x/80"},
       "screenshot_images":[{"180x180":"https://x/s1"}],"category":"Faces","description":"d",
       "compatibility":{"android":{"supported":true},"gabbro":{"supported":true,"has_binary":true},"aplite":{"supported":false}},
       "latest_release":{"id":"r1","pbw_file":"https://x/a1.pbw"}},
      {"id":"a2","uuid":"u2","title":"Other","author":"","type":"watchapp","hearts":"7","list_image":"https://x/l2","screenshot_images":["https://x/s2"]}
    ],
     "collections":[{"name":"Rebble Picks","slug":"featured","application_ids":["a1","missing"],"links":{"apps":"/api/v1/apps/collection/featured/faces"}},
                    {"name":"Empty","slug":"e","application_ids":[],"links":{}}],
     "categories":[]}
    """

    @Test
    fun `home resolves collections against the app list and drops empty ones`() {
        val h = StoreApi.parseHome(home, StoreSource.REBBLE)
        assertEquals(1, h.collections.size)
        val c = h.collections.single()
        assertEquals("Rebble Picks", c.name)
        assertEquals(listOf("a1"), c.apps.map { it.id })
        assertEquals("https://appstore-api.rebble.io/api/v1/apps/collection/featured/faces", c.moreUrl)
    }

    @Test
    fun `app fields tolerate both image shapes and string hearts`() {
        val h = StoreApi.parseHome(home, StoreSource.REBBLE)
        val a = h.collections.single().apps.single()
        assertEquals(LockerAppKind.Watchface, a.kind)
        assertNull(a.iconUrl)
        assertEquals("https://x/144", a.listImageUrl)
        assertEquals(listOf("https://x/s1"), a.screenshots)
        assertEquals(setOf("gabbro"), a.platforms)
        assertEquals("https://x/a1.pbw", a.pbwUrl)
        val page = StoreApi.parsePage("""{"data":[${home.substringAfter("\n      {\"id\":\"a2\"").let { "{\"id\":\"a2\"" + it.substringBefore("\n    ],") }}],"links":{"nextPage":null}}""")
        val b = page.apps.single()
        assertEquals(7, b.hearts)
        assertEquals("https://x/l2", b.listImageUrl)
        assertEquals(listOf("https://x/s2"), b.screenshots)
        assertEquals(LockerAppKind.Watchapp, b.kind)
        assertNull(page.nextUrl)
    }

    @Test
    fun `search request targets the source index with hardware and type tags`() {
        val r = StoreApi.searchRequest(StoreSource.CORE, "weather radar", LockerAppKind.Watchapp, "gabbro")
        assertEquals("https://GM3S9TRYO4-dsn.algolia.net/1/indexes/apps/query", r.url)
        assertEquals("GM3S9TRYO4", r.headers["X-Algolia-Application-Id"])
        assertTrue(r.body.contains("query=weather+radar"))
        assertTrue(r.body.contains("tagFilters=%5B%5B%22gabbro%22%5D%2C%5B%22watchapp%22%5D%5D"), r.body)
        val hits = StoreApi.parseSearch("""{"hits":[{"objectID":"h1","title":"Doppler","type":"watchapp","hearts":"43","icon_image":"https://x/i","list_image":"https://x/l"}]}""")
        assertEquals("h1", hits.single().id)
        assertEquals(43, hits.single().hearts)
    }

    @Test
    fun `urls`() {
        assertEquals("https://appstore-api.repebble.com/api/v1/home/faces?platform=android&filter_hardware=true&hardware=gabbro", StoreApi.homeUrl(StoreSource.CORE, LockerAppKind.Watchface, "gabbro"))
        assertEquals("https://appstore-api.rebble.io/api/v1/apps/id/abc?platform=android&filter_hardware=true", StoreApi.appUrl(StoreSource.REBBLE, "abc", null))
    }
}
