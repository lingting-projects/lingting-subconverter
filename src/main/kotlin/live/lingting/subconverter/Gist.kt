package live.lingting.subconverter

import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.time.Duration

/**
 * @author lingting 2024-05-25 12:02
 */
class Gist(private val token: String?) {

    private val log = LoggerFactory.getLogger(javaClass)

    private val mapper = ObjectMapper()

    private val client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build()

    fun upsert(id: String, key: String, value: String) {
        upsert(id, buildMap { put(key, value) })
    }

    fun upsert(id: String, source: Map<String, String>) {
        if (source.isEmpty()) {
            return
        }
        val map = buildMap {
            put("description", "update gist")
            put("files", buildMap {
                for ((k, v) in source) {
                    put(k, buildMap {
                        put("content", v)
                    })
                }
            })
        }
        val json = toJson(map)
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
            .let { client.send(it, BodyHandlers.ofString()) }
            .let {
                val message = "[${source.keys.joinToString(", ")}] response status: ${it.statusCode()}"
                if (it.statusCode() == 200) {
                    log.info(message)
                } else {
                    log.warn(message)
                }
            }
    }

    fun toJson(any: Any): String = mapper.writeValueAsString(any)

}