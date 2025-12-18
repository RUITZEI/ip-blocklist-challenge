package com.ruitzei.blocklist.presentation

import com.ruitzei.blocklist.service.IpCheckerService
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.testing.*
import io.mockk.*
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import kotlin.test.Test
import kotlin.test.assertEquals

class BlocklistCheckerEndpointTest {

    private fun Application.configureTestApp(mockService: IpCheckerService) {
        install(Koin) {
            modules(module {
                single<IpCheckerService> { mockService }
            })
        }
        install(ContentNegotiation) { json() }
        blockListCheckerRouting()
    }

    private fun ApplicationTestBuilder.setupTestApp(mockService: IpCheckerService) {
        application { configureTestApp(mockService) }
    }

    @Test
    fun `GET checker with blocked IP returns true`() = testApplication {
        val mockService = mockk<IpCheckerService>()
        every { mockService("1.2.3.4") } returns true
        setupTestApp(mockService)

        val response = client.get("/checker/1.2.3.4")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("true", response.bodyAsText())
        verify { mockService("1.2.3.4") }
    }

    @Test
    fun `GET checker with non-blocked IP returns false`() = testApplication {
        val mockService = mockk<IpCheckerService>()
        every { mockService("8.8.8.8") } returns false
        setupTestApp(mockService)

        val response = client.get("/checker/8.8.8.8")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("false", response.bodyAsText())
    }

    @Test
    fun `GET checker with invalid IP returns BadRequest`() = testApplication {
        val mockService = mockk<IpCheckerService>()
        setupTestApp(mockService)

        val response = client.get("/checker/not-an-ip")

        assertEquals(HttpStatusCode.BadRequest, response.status)
        verify(exactly = 0) { mockService(any()) }
    }

    @Test
    fun `GET checker with CIDR notation returns NotFound`() = testApplication {
        val mockService = mockk<IpCheckerService>()
        setupTestApp(mockService)

        val response = client.get("/checker/192.168.1.1/24")

        assertEquals(HttpStatusCode.NotFound, response.status)
    }

    @Test
    fun `GET checker returns ServiceUnavailable when service returns null`() = testApplication {
        val mockService = mockk<IpCheckerService>()
        every { mockService("1.2.3.4") } returns null
        setupTestApp(mockService)

        val response = client.get("/checker/1.2.3.4")

        assertEquals(HttpStatusCode.ServiceUnavailable, response.status)
    }

    @Test
    fun `GET checker with boundary IP 0-0-0-0 is valid`() = testApplication {
        val mockService = mockk<IpCheckerService>()
        every { mockService("0.0.0.0") } returns false
        setupTestApp(mockService)

        val response = client.get("/checker/0.0.0.0")

        assertEquals(HttpStatusCode.OK, response.status)
    }

    @Test
    fun `GET checker with boundary IP 255-255-255-255 is valid`() = testApplication {
        val mockService = mockk<IpCheckerService>()
        every { mockService("255.255.255.255") } returns false
        setupTestApp(mockService)

        val response = client.get("/checker/255.255.255.255")

        assertEquals(HttpStatusCode.OK, response.status)
    }
}
