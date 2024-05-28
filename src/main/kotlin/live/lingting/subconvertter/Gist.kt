package live.lingting.subconvertter

import live.lingting.framework.http.HttpDelegateClient
import live.lingting.framework.jackson.JacksonUtils
import live.lingting.framework.util.StringUtils
import live.lingting.subconvertter.sub.Clash
import org.slf4j.LoggerFactory
import java.net.URI
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.time.Duration

/**
 * @author lingting 2024-05-25 12:02
 */
class Gist(private val username: String, private val token: String?, private val id: String) {

    private val log = LoggerFactory.getLogger(javaClass)
    private val client = HttpDelegateClient.okhttp().callTimeout(Duration.ofMinutes(10))
        .readTimeout(Duration.ofMinutes(10)).build()

    fun remotes(): List<String> {
        try {
            val uri = URI("https://gist.githubusercontent.com/${username}/${id}/raw/subconverter.list")
            val response = client[uri, BodyHandlers.ofString()]
            log.info("[remotes] response status: ${response.statusCode()}")
            assert(response.statusCode() == 200)
            return response.body().lines().map { it.trim() }
        } catch (e: Exception) {
            log.error("[remotes] read subconverter.list error!", e)
            throw e
        }
    }

    fun handler(i: Int, url: String) {
        log.info("[$i] start handler: $url")
        val response = client[URI(url), BodyHandlers.ofString()]
        if (response.statusCode() != 200) {
            log.error("[$i] response status: ${response.statusCode()}")
            return
        }
        log.info("[$i] response status: ${response.statusCode()}")
        val list = Proxy.parse(response.body())
        val proxies = list.filter {
            !it.name.contains("IEPL")
                    && !it.name.contains("IPLC")
                    && !it.area.isCn()
        }
        val yml = Clash(proxies).toYml()
        if (!StringUtils.hasText(yml)) {
            log.warn("[$i] yml is empty!")
            return
        }
        val map = buildMap {
            put("description", "update by subconverter")
            put("files", buildMap<String, Any> {
                put("${i}_clash", mapOf("content" to yml))
            })
        }
        val json = JacksonUtils.toJson(map)
        val uri = URI("https://api.github.com/gists/${id}")
        HttpRequest.newBuilder()
            .method("PATCH", HttpRequest.BodyPublishers.ofString(json))
            .uri(uri)
            .header("Accept", "application/vnd.github+json")
            .header("Content-Type", "application/json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .let {
                if (token != null) {
                    it.header("Authorization", "Bearer $token")
                }
                it
            }
            .build()
            .let { client.request(it, BodyHandlers.ofString()) }
            .let {
                val message = "[$i] response status: ${it.statusCode()}"
                if (it.statusCode() == 200) {
                    log.info(message)
                } else {
                    log.warn(message)
                }
            }
    }


}