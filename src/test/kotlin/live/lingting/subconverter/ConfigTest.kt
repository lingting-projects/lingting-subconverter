package live.lingting.subconverter

import live.lingting.framework.http.HttpDelegateClient
import okhttp3.OkHttpClient
import org.junit.jupiter.api.Test
import java.net.URI
import java.net.http.HttpResponse.BodyHandlers
import java.time.Duration
import java.util.*
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

/**
 * @author lingting 2024-08-05 17:25
 */
class ConfigTest {
    private val client = HttpDelegateClient.okhttp().callTimeout(Duration.ofSeconds(10))
        .readTimeout(Duration.ofSeconds(10)).let {
            val builder = OkHttpClient.Builder()
            it.build { builder }
        }

    @Test
    fun singBox() {
        val url = System.getenv("SING_BOX")
        val raw = client.get(URI.create(url), BodyHandlers.ofString()).body()
        assertNotNull(raw)
        assertFalse(raw.isEmpty())
        val decode = Base64.getDecoder().decode(raw)
        val r2 = String(decode, Charsets.UTF_8)
        assertFalse(r2.isEmpty())
    }
}