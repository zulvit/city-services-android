package ru.course.cityservices.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RequestValidatorTest {
    @Test
    fun blankCommentRejected() {
        assertEquals("Комментарий не заполнен", RequestValidator.validateComment("   "))
    }

    @Test
    fun shortCommentRejectedEvenWithWhitespace() {
        assertEquals(
            "Комментарий слишком короткий (минимум 10 символов)",
            RequestValidator.validateComment("  яма        "),
        )
    }

    @Test
    fun validCommentAccepted() {
        assertNull(RequestValidator.validateComment("Яма перед подъездом, примерно 30 см."))
        assertNull(RequestValidator.validateComment("я".repeat(10)))
    }

    @Test
    fun blankAddressRejected() {
        assertEquals("Адрес не заполнен", RequestValidator.validateAddress(" \t "))
    }

    @Test
    fun validationReportsBothErrors() {
        assertEquals(
            listOf("Комментарий не заполнен", "Адрес не заполнен"),
            RequestValidator.validate("", ""),
        )
    }

    @Test
    fun upperBoundsAreInclusive() {
        assertNull(RequestValidator.validateAddress("а".repeat(250)))
        assertNull(RequestValidator.validateComment("а".repeat(1000)))
        assertNotNull(RequestValidator.validateAddress("а".repeat(251)))
        assertNotNull(RequestValidator.validateComment("а".repeat(1001)))
    }

    @Test
    fun lifecycleEndsWithDone() {
        assertEquals(RequestStatus.ACCEPTED, RequestStatus.CREATED.next())
        assertEquals(RequestStatus.IN_PROGRESS, RequestStatus.ACCEPTED.next())
        assertEquals(RequestStatus.DONE, RequestStatus.IN_PROGRESS.next())
        assertNull(RequestStatus.DONE.next())
    }

    @Test
    fun unknownStatusIsNotAccepted() {
        assertNull(RequestStatus.fromTitle("Закрыта"))
        RequestStatus.entries.forEach { assertEquals(it, RequestStatus.fromTitle(it.title)) }
    }
}
