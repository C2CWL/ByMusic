package c2cw.bymusic.feature.netease

import c2cw.bymusic.core.domain.online.OnlineMediaId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NeteaseCatalogTest {
    @Test
    fun validatesIdBeforeOpeningOfficialSite() {
        val id = OnlineMediaId(NETEASE_SOURCE, "347597")
        assertEquals("https://music.163.com/song?id=347597", neteaseSongLink(id))
        assertNull(neteaseSongLink(OnlineMediaId(NETEASE_SOURCE, "1&url=other")))
        assertNull(neteaseSongLink(OnlineMediaId("plugin", "347597")))
    }
}
