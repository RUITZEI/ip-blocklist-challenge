package com.ruitzei.real.presentation

import com.ruitzei.real.service.IpCheckerService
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

    @Test
    fun `GET checker with blocked IP returns true`() = testApplication {
        val mockIpCheckerService = mockk<IpCheckerService>()
        every { mockIpCheckerService.isBlocked("1.2.3.4") } returns true

        application {
            install(Koin) {
                modules(module {
                    single<IpCheckerService> { mockIpCheckerService }
                })
            }
            install(ContentNegotiation) { json() }
            blockListCheckerRouting()
        }

        val response = client.get("/checker/1.2.3.4")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("true", response.bodyAsText())
        verify { mockIpCheckerService.isBlocked("1.2.3.4") }
    }

    @Test
    fun `GET checker with non-blocked IP returns false`() = testApplication {
        val mockIpCheckerService = mockk<IpCheckerService>()
        every { mockIpCheckerService.isBlocked("8.8.8.8") } returns false

        application {
            install(Koin) {
                modules(module {
                    single<IpCheckerService> { mockIpCheckerService }
                })
            }
            install(ContentNegotiation) { json() }
            blockListCheckerRouting()
        }

        val response = client.get("/checker/8.8.8.8")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("false", response.bodyAsText())
    }

    @Test
    fun `GET checker with invalid IP returns BadRequest`() = testApplication {
        val mockIpCheckerService = mockk<IpCheckerService>()

        application {
            install(Koin) {
                modules(module {
                    single<IpCheckerService> { mockIpCheckerService }
                })
            }
            install(ContentNegotiation) { json() }
            blockListCheckerRouting()
        }

        val response = client.get("/checker/not-an-ip")

        assertEquals(HttpStatusCode.BadRequest, response.status)
        // Verify service was never called for invalid IP
        verify(exactly = 0) { mockIpCheckerService.isBlocked(any()) }
    }

    @Test
    fun `GET checker with CIDR notation returns NotFound`() = testApplication {
        val mockIpCheckerService = mockk<IpCheckerService>()

        application {
            install(Koin) {
                modules(module {
                    single<IpCheckerService> { mockIpCheckerService }
                })
            }
            install(ContentNegotiation) { json() }
            blockListCheckerRouting()
        }

        // CIDR notation has a slash which doesn't match the route pattern
        val response = client.get("/checker/192.168.1.1/24")

        assertEquals(HttpStatusCode.NotFound, response.status)
    }

    @Test
    fun `GET checker returns ServiceUnavailable when service returns null`() = testApplication {
        val mockIpCheckerService = mockk<IpCheckerService>()
        every { mockIpCheckerService.isBlocked("1.2.3.4") } returns null

        application {
            install(Koin) {
                modules(module {
                    single<IpCheckerService> { mockIpCheckerService }
                })
            }
            install(ContentNegotiation) { json() }
            blockListCheckerRouting()
        }

        val response = client.get("/checker/1.2.3.4")

        assertEquals(HttpStatusCode.ServiceUnavailable, response.status)
    }

    @Test
    fun `GET checker with boundary IP 0-0-0-0 is valid`() = testApplication {
        val mockIpCheckerService = mockk<IpCheckerService>()
        every { mockIpCheckerService.isBlocked("0.0.0.0") } returns false

        application {
            install(Koin) {
                modules(module {
                    single<IpCheckerService> { mockIpCheckerService }
                })
            }
            install(ContentNegotiation) { json() }
            blockListCheckerRouting()
        }

        val response = client.get("/checker/0.0.0.0")

        assertEquals(HttpStatusCode.OK, response.status)
    }

    @Test
    fun `GET checker with boundary IP 255-255-255-255 is valid`() = testApplication {
        val mockIpCheckerService = mockk<IpCheckerService>()
        every { mockIpCheckerService.isBlocked("255.255.255.255") } returns false

        application {
            install(Koin) {
                modules(module {
                    single<IpCheckerService> { mockIpCheckerService }
                })
            }
            install(ContentNegotiation) { json() }
            blockListCheckerRouting()
        }

        val response = client.get("/checker/255.255.255.255")

        assertEquals(HttpStatusCode.OK, response.status)
    }
}
