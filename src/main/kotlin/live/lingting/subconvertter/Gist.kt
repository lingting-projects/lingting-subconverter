package live.lingting.subconvertter

import live.lingting.framework.http.HttpDelegateClient
import live.lingting.framework.jackson.JacksonUtils
import live.lingting.framework.util.StringUtils
import live.lingting.subconvertter.sub.Clash
import okhttp3.OkHttpClient
import org.slf4j.LoggerFactory
import java.net.URI
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.time.Duration
import java.time.LocalDateTime

/**
 * @author lingting 2024-05-25 12:02
 */
class Gist(private val username: String, private val token: String?, private val id: String, private val ruleId: String) {

    private val log = LoggerFactory.getLogger(javaClass)
    private val client = HttpDelegateClient.okhttp().callTimeout(Duration.ofSeconds(10))
        .readTimeout(Duration.ofSeconds(10)).let {
            val builder = OkHttpClient.Builder()
            it.build { builder }
        }

    private fun gistFile(filename: String): String {
        return "https://gist.githubusercontent.com/${username}/${id}/raw/$filename"
    }

    private fun upsertGist(files: Map<String, String>, id: String = this.id) {
        val map = buildMap {
            put("description", "update by subconverter")
            put("files", buildMap<String, Any> {
                files.forEach { (key, value) ->
                    put(key, mapOf("content" to value))
                }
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
                it.build()
            }
            .let { client.request(it, BodyHandlers.ofString()) }
            .let {
                val message = "[${files.keys.joinToString(",")}] response status: ${it.statusCode()}"
                if (it.statusCode() == 200) {
                    log.info(message)
                } else {
                    log.warn(message)
                }
            }
    }

    private fun upsertGist(filename: String, content: String, id: String = this.id) {
        if (!StringUtils.hasText(content)) {
            log.warn("[$filename] content is empty!")
            return
        }
        upsertGist(buildMap { filename to content }, id)
    }

    fun remotes(url: String): List<String> {
        try {
            val uri = URI(url)
            val response = client[uri, BodyHandlers.ofString()]
            log.info("[remotes] response status: ${response.statusCode()}")
            if (response.statusCode() == 200) {
                return response.body().lines().map { it.trim() }
            }
        } catch (e: Exception) {
            log.error("[remotes] read subconverter.list error!", e)
        }
        return emptyList();
    }

    fun handler(i: Int, url: String, now: LocalDateTime) {
        log.info("[$i] start handler: $url")
        val remoteUrl = URI(url)
        val response = HttpRequest.newBuilder()
            .GET()
            .uri(remoteUrl)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36")
            .build()
            .let {
                client.request(it, BodyHandlers.ofString())
            }

        if (response.statusCode() != 200) {
            log.error("[$i] remote response status: ${response.statusCode()}")
            return
        }
        log.info("[$i] remote response status: ${response.statusCode()}")
        val list = Proxy.parse(response.body())
        val proxies = list.filter {
            !it.name.contains("IEPL")
                    && !it.name.contains("IPLC")
                    && !it.area.isCn()
        }
        val clash = Clash(proxies, now) { s -> gistFile(s) }
        val yml = clash.toYml()
        upsertGist("${i}_clash", yml)
    }

    fun rules() {
        val map = HashMap<String, String>()

        listOf("rules.reject", "rules.direct", "rules.proxy").forEach {
            val rules = Rules.ofResource("$it.classical")
            map["$it.classical"] = Yml.dump(buildMap { put("payload", rules.nonIp()) })
            map["$it.ip.classical"] = Yml.dump(buildMap { put("payload", rules.ip()) })
        }

        upsertGist(map, ruleId)
    }

}