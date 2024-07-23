package live.lingting.subconvertter

import live.lingting.framework.http.HttpDelegateClient
import live.lingting.framework.jackson.JacksonUtils
import okhttp3.OkHttpClient
import org.slf4j.LoggerFactory
import java.net.URI
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.time.Duration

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

    fun rules() {
        val map = HashMap<String, String>()

        listOf("rules.reject", "rules.direct", "rules.proxy").forEach {
            val rules = Rules.ofResource("$it.classical")
            map["$it.classical"] = Yml.dump(rules.classicalNonIp())
            map["$it.ip.classical"] = Yml.dump(rules.classicalIp())
            map["$it.json"] = Json.json(rules.jsonNonIp())
            map["$it.ip.json"] = Json.json(rules.jsonIp())
        }

        upsertGist(map, ruleId)
    }

}