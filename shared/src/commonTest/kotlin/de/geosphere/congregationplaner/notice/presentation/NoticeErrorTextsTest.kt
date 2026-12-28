package de.geosphere.congregationplaner.notice.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.notice_error_image_name
import congregationplaner.shared.generated.resources.notice_error_image_pixels
import congregationplaner.shared.generated.resources.notice_error_image_size
import congregationplaner.shared.generated.resources.notice_error_not_allowed
import congregationplaner.shared.generated.resources.notice_error_not_png
import congregationplaner.shared.generated.resources.notice_error_title
import congregationplaner.shared.generated.resources.notice_error_too_many
import congregationplaner.shared.generated.resources.notice_failed
import congregationplaner.shared.generated.resources.raw_text
import de.geosphere.congregationplaner.notice.domain.model.TalkNoticeException
import de.geosphere.congregationplaner.presentation.text.UiText
import kotlin.test.Test
import kotlin.test.assertEquals

class NoticeErrorTextsTest {
    @Test
    fun `a notice error carries its limit`() {
        assertEquals(
            UiText(Res.string.notice_error_too_many, listOf(10)),
            TalkNoticeException.TooManyImages().noticeMessage(),
        )
    }

    @Test
    fun `every notice error has its own text`() {
        val expected = mapOf(
            TalkNoticeException.NotAllowed() to UiText(Res.string.notice_error_not_allowed),
            TalkNoticeException.InvalidTitle() to UiText(Res.string.notice_error_title, listOf(120)),
            TalkNoticeException.InvalidImageName() to UiText(Res.string.notice_error_image_name, listOf(60)),
            TalkNoticeException.ImageTooLarge() to UiText(Res.string.notice_error_image_size, listOf(700)),
            TalkNoticeException.ImageTooLargePixels() to UiText(Res.string.notice_error_image_pixels, listOf(2000)),
            TalkNoticeException.NotAPng() to UiText(Res.string.notice_error_not_png),
        )

        expected.forEach { (error, text) -> assertEquals(text, error.noticeMessage()) }
    }

    @Test
    fun `other failures keep their message or get the fallback`() {
        assertEquals(UiText(Res.string.raw_text, listOf("kaputt")), IllegalStateException("kaputt").noticeMessage())
        assertEquals(UiText(Res.string.notice_failed), IllegalStateException().noticeMessage())
    }
}
