package live.lingting.subconvertter

import live.lingting.framework.http.HttpDelegateClient
import live.lingting.subconvertter.sub.Clash
import org.slf4j.LoggerFactory
import java.io.File
import java.io.FileInputStream
import java.net.URI
import java.net.http.HttpResponse.BodyHandlers
import java.time.Duration

/**
 * @author lingting 2024-05-25 12:02
 */
class Gist(val dir: File) {

    private val log = LoggerFactory.getLogger(javaClass)
    private val client = HttpDelegateClient.okhttp().callTimeout(Duration.ofMinutes(10))
        .readTimeout(Duration.ofMinutes(10)).build()

    fun remotes(): List<String> {
        try {
            FileInputStream(File(dir, "subconverter.list")).use { input ->
                return input.bufferedReader().readLines()
            }
        } catch (e: Exception) {
            log.error("read subconverter.list error!", e)
            throw e
        }
    }

    fun handler(i: Int, url: String) {
        log.info("[$i] start handler: $url")
        val response = client[URI(url), BodyHandlers.ofString()]
        log.info("[$i] response status: ${response.statusCode()}")
        assert(response.statusCode() == 200)
        val list = Proxy.parse(response.body())
        val proxies = list.filter {
            !it.name.contains("IEPL")
        }

        Clash(proxies).write(dir, i)
    }


}