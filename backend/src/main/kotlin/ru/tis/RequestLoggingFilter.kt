package ru.tis

import jakarta.servlet.FilterChain
import jakarta.servlet.ReadListener
import jakarta.servlet.ServletInputStream
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletRequestWrapper
import jakarta.servlet.http.HttpServletResponse
import java.io.BufferedReader
import java.io.InputStreamReader
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import org.springframework.web.util.ContentCachingResponseWrapper

/**
 * Логирует входящий HTTP-запрос (сразу, до бизнес-логики) и исходящий ответ
 * (в конце, в том числе при ошибке) в человекочитаемом виде: метод, путь (с query),
 * тело запроса, статус, длительность и тело ответа.
 */
@Component
class RequestLoggingFilter : OncePerRequestFilter() {

    private val log = LoggerFactory.getLogger(RequestLoggingFilter::class.java)

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val start = System.currentTimeMillis()
        // Тело запроса на /api/login содержит пароль — не логируем его.
        val isLogin = request.requestURI == "/api/login"
        val requestBody = if (isLogin) "(credentials redacted)" else body(request.inputStream.readBytes())
        val query = request.queryString?.takeIf { it.isNotBlank() }?.let { "?$it" } ?: ""
        log.info(
            ">>> {} {}{}\n    request body: {}",
            request.method,
            request.requestURI,
            query,
            requestBody,
        )

        val repeatableRequest = RepeatableReadRequestWrapper(request, requestBody.toByteArray(Charsets.UTF_8))
        val wrappedResponse = ContentCachingResponseWrapper(response)

        try {
            filterChain.doFilter(repeatableRequest, wrappedResponse)
        } finally {
            val duration = System.currentTimeMillis() - start
            val reason = HttpStatus.resolve(wrappedResponse.status)?.reasonPhrase ?: ""
            log.info(
                "<<< {} {} ({} ms)\n    response body: {}",
                wrappedResponse.status,
                reason,
                duration,
                body(wrappedResponse.contentAsByteArray),
            )
            wrappedResponse.copyBodyToResponse()
        }
    }

    private fun body(bytes: ByteArray): String =
        if (bytes.isEmpty()) "(empty)" else String(bytes, Charsets.UTF_8)

    /**
     * Обёртка, которая отдаёт тело запроса заново (из буфера) любому последующему читателю,
     * чтобы обработчик мог прочитать тело после того, как фильтр уже считал его для лога.
     */
    private class RepeatableReadRequestWrapper(
        request: HttpServletRequest,
        private val content: ByteArray,
    ) : HttpServletRequestWrapper(request) {

        override fun getInputStream(): ServletInputStream = RepeatableServletInputStream(content)

        override fun getReader(): BufferedReader =
            BufferedReader(InputStreamReader(getInputStream(), Charsets.UTF_8))

        private class RepeatableServletInputStream(content: ByteArray) : ServletInputStream() {
            private val stream = content.inputStream()
            override fun read(): Int = stream.read()
            override fun isFinished(): Boolean = stream.available() == 0
            override fun isReady(): Boolean = true
            override fun setReadListener(readListener: ReadListener?) = Unit
        }
    }
}