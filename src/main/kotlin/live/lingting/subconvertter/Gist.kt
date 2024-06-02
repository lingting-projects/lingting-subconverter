package live.lingting.subconvertter

import live.lingting.framework.http.HttpDelegateClient
import live.lingting.framework.jackson.JacksonUtils
import live.lingting.framework.util.StringUtils
import live.lingting.subconvertter.sub.Clash
import live.lingting.subconvertter.sub.ClashRules
import okhttp3.Credentials
import okhttp3.OkHttpClient
import org.slf4j.LoggerFactory
import java.net.InetSocketAddress
import java.net.ProxySelector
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
        .readTimeout(Duration.ofMinutes(10)).let {
            val host = System.getenv("GIST_PROXY_HOST")
            val port = System.getenv("GIST_PROXY_PORT")

            val builder = OkHttpClient.Builder()
            if (!host.isNullOrBlank() && !port.isNullOrBlank()) {
                it.proxySelector(ProxySelector.of(InetSocketAddress(host, port.toInt())))
                var pu = System.getenv("GIST_PROXY_USERNAME")
                val pp = System.getenv("GIST_PROXY_PASSWORD")
                log.debug("using proxy! username: $pu")
                if (pu != null && pp != null) {
                    // 动态拼接
                    if (pu.contains("%d")) {
                        pu = pu.format(System.currentTimeMillis())
                    }

                    builder.proxyAuthenticator { _, response ->
                        response.request
                            .newBuilder()
                            .header("Proxy-Authorization", Credentials.basic(pu, pp))
                            .build()
                    }
                }
            }

            it.build { builder }
        }

    private fun gistFile(filename: String): String {
        return "https://gist.githubusercontent.com/${username}/${id}/raw/$filename"
    }

    private fun upsertGist(filename: String, content: String) {
        if (!StringUtils.hasText(content)) {
            log.warn("[$filename] content is empty!")
            return
        }
        val map = buildMap {
            put("description", "update by subconverter")
            put("files", buildMap<String, Any> {
                put(filename, mapOf("content" to content))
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
                val message = "[$filename] response status: ${it.statusCode()}"
                if (it.statusCode() == 200) {
                    log.info(message)
                } else {
                    log.warn(message)
                }
            }
    }

    fun remotes(): List<String> {
        try {
            val uri = URI("https://gist.githubusercontent.com/${username}/${id}/raw/subconverter.list")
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

    fun handler(i: Int, url: String) {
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
        val clash = Clash(proxies) { s -> gistFile(s) }
        val yml = clash.toYml()
        upsertGist("${i}_clash", yml)
    }

    fun rules() {
        rules("rules.reject")
        rules("rules.direct")
        rules("rules.proxy")
    }

    private fun rules(name: String) {
        val rules = ClashRules.ofResource("$name.classical")
        upsertGist("$name.classical", ArrayList<String>().apply {
            addAll(rules.process)
            addAll(rules.domain)
            addAll(rules.other)
        }.joinToString("\n"))

        upsertGist("$name.ip.classical", rules.ip.joinToString("\n"))
    }

}