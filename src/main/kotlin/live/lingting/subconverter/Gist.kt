package live.lingting.subconverter

import live.lingting.framework.http.HttpClient
import live.lingting.framework.jackson.JacksonUtils
import live.lingting.framework.lock.JavaReentrantLock
import live.lingting.framework.thread.Async
import okhttp3.OkHttpClient
import org.slf4j.LoggerFactory
import java.net.URI
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.time.Duration

/**
 * @author lingting 2024-05-25 12:02
 */
class Gist(private val token: String?, private val id: String) {

    private val log = LoggerFactory.getLogger(javaClass)

    private val client = HttpClient.okhttp().callTimeout(Duration.ofSeconds(10))
        .readTimeout(Duration.ofSeconds(10)).let {
            val builder = OkHttpClient.Builder()
            it.build { builder }
        }
    private val lock = JavaReentrantLock()

    private fun upsertGist(files: Map<String, String>) {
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
            .let { lock.getByInterruptibly { client.request(it, BodyHandlers.ofString()) } }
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
        val async = Async()

        listOf("rules.reject", "rules.direct", "rules.proxy").forEach {
            async.execute {
                val map = HashMap<String, String>()
                val rules = Rules.ofResource("$it.classical")
                map["$it.clash"] = Yml.dump(rules.clashClassical())
                map["$it.ip.clash"] = Yml.dump(rules.clashClassicalIp())
                map["$it.sing"] = JacksonUtils.toJson(rules.sing())
                map["$it.np.sing"] = JacksonUtils.toJson(rules.singNp())
                map["$it.ip.sing"] = JacksonUtils.toJson(rules.singIp())
                upsertGist(map)
            }
        }

        async.await()
    }

}