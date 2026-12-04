package io.hrns_now.core.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** 스키마 버전 파싱 계약을 검증한다. */
class SchemaVersionTest {
    @Test
    fun `정상 버전을 파싱한다`() {
        assertEquals(SchemaVersion(1, 0, "1.0"), SchemaVersion.parse("1.0"))
        assertEquals(SchemaVersion(1, 9, "1.9"), SchemaVersion.parse("1.9"))
        assertEquals(SchemaVersion(2, 0, "2.0"), SchemaVersion.parse("2.0"))
        assertEquals(
            SchemaVersion(Int.MAX_VALUE, 0, "2147483647.0"),
            SchemaVersion.parse("2147483647.0"),
        )
    }

    @Test
    fun `앞뒤 공백을 제거해 파싱하고 원문을 보존한다`() {
        assertEquals(SchemaVersion(1, 2, " 1.2 "), SchemaVersion.parse(" 1.2 "))
        assertEquals(SchemaVersion(1, 3, "\t1.3\n"), SchemaVersion.parse("\t1.3\n"))
    }

    @Test
    fun `구성요소가 두 개가 아니면 null을 반환한다`() {
        for (raw in listOf("1", "1.2.3")) {
            assertNull(SchemaVersion.parse(raw), "입력 = [$raw]")
        }
    }

    @Test
    fun `형식이 잘못되면 null을 반환한다`() {
        val invalidVersions = listOf(
            "", "   ", "a.b", "1.x", "1..2", ".1", "1.", "v1.0", "-1.0", "1.0-beta", "1 .0",
        )
        for (raw in invalidVersions) {
            assertNull(SchemaVersion.parse(raw), "입력 = [$raw]")
        }
    }

    @Test
    fun `구성요소가 Int 범위를 초과하면 null을 반환한다`() {
        for (raw in listOf("2147483648.0", "1.2147483648")) {
            assertNull(SchemaVersion.parse(raw), "입력 = [$raw]")
        }
    }
}
