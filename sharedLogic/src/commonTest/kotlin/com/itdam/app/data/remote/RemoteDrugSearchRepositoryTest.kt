package com.itdam.app.data.remote

import com.itdam.app.core.config.AppConfig
import com.itdam.app.core.network.createHttpClient
import com.itdam.app.core.result.ApiResult
import com.itdam.app.domain.model.DrugCandidate
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.fullPath
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** 응답 본문은 서버 명세 0.3.1의 예시를 따르고 약 이름은 가상 이름으로 바꿈 */
class RemoteDrugSearchRepositoryTest {
    private var response = HttpStatusCode.OK to "[]"
    private val engine = MockEngine { respond(response.second, response.first, headersOf(HttpHeaders.ContentType, "application/json")) }
    private val repository =
        RemoteDrugSearchRepository(
            client = createHttpClient(engine = engine, config = AppConfig(baseUrl = "https://example.invalid/", useMock = false)),
        )

    @Test
    fun candidates_haveNameCodeAndImage() =
        runTest {
            response =
                HttpStatusCode.OK to
                """[{"mfds_item_seq":"200000000","name":"가상약A정","image_url":"https://example.invalid/img/200000000"},
                {"mfds_item_seq":"200000001","name":"가상약A정100밀리그램","image_url":null}]"""

            assertEquals(
                ApiResult.Success(
                    listOf(
                        DrugCandidate("200000000", "가상약A정", "https://example.invalid/img/200000000"),
                        DrugCandidate("200000001", "가상약A정100밀리그램", null),
                    ),
                ),
                repository.searchDrugs("가상약"),
            )
        }

    @Test
    fun query_isSentInBodyNotInAddress() =
        runTest {
            repository.searchDrugs("가상약")

            val request = engine.requestHistory.single()
            assertEquals("POST /drug-search", "${request.method.value} ${request.url.fullPath}")
            assertEquals(
                Json.parseToJsonElement("""{"q":"가상약","limit":20}"""),
                Json.parseToJsonElement(request.body.toByteArray().decodeToString()),
            )
        }

    @Test
    fun serviceFailure_isReported() =
        runTest {
            response = HttpStatusCode.ServiceUnavailable to """{"code":"SERVICE_UNAVAILABLE","message":"식약처 공개 API 오류"}"""
            assertIs<ApiResult.ServerError>(repository.searchDrugs("가상약"))
        }
}
