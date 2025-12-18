package com.ruitzei.blocklist.presentation

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IPv4ValidationTest {

    @Test
    fun `valid standard IPv4 addresses return true`() {
        assertTrue("192.168.1.1".isValidIPv4())
        assertTrue("10.0.0.1".isValidIPv4())
        assertTrue("172.16.0.1".isValidIPv4())
    }

    @Test
    fun `valid boundary IPv4 addresses return true`() {
        assertTrue("0.0.0.0".isValidIPv4())
        assertTrue("255.255.255.255".isValidIPv4())
        assertTrue("1.1.1.1".isValidIPv4())
    }

    @Test
    fun `octet values above 255 return false`() {
        assertFalse("256.1.1.1".isValidIPv4())
        assertFalse("1.256.1.1".isValidIPv4())
        assertFalse("999.999.999.999".isValidIPv4())
    }

    @Test
    fun `wrong number of octets return false`() {
        assertFalse("1.2.3".isValidIPv4())
        assertFalse("1.2.3.4.5".isValidIPv4())
        assertFalse("1".isValidIPv4())
    }

    @Test
    fun `non-numeric values return false`() {
        assertFalse("abc.def.ghi.jkl".isValidIPv4())
        assertFalse("1.2.3.a".isValidIPv4())
    }

    @Test
    fun `empty string returns false`() {
        assertFalse("".isValidIPv4())
    }

    @Test
    fun `CIDR notation returns false`() {
        assertFalse("192.168.1.1/24".isValidIPv4())
        assertFalse("10.0.0.0/8".isValidIPv4())
    }

    @Test
    fun `port numbers appended return false`() {
        assertFalse("192.168.1.1:8080".isValidIPv4())
    }

    @Test
    fun `common public IPs are valid`() {
        assertTrue("8.8.8.8".isValidIPv4())
        assertTrue("1.1.1.1".isValidIPv4())
    }
}
