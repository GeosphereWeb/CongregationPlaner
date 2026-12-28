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
import de.geosphere.congregationplaner.notice.domain.model.MAX_IMAGES
import de.geosphere.congregationplaner.notice.domain.model.MAX_IMAGE_BYTES
import de.geosphere.congregationplaner.notice.domain.model.MAX_IMAGE_NAME_LENGTH
import de.geosphere.congregationplaner.notice.domain.model.MAX_IMAGE_PIXELS
import de.geosphere.congregationplaner.notice.domain.model.MAX_TITLE_LENGTH
import de.geosphere.congregationplaner.notice.domain.model.TalkNoticeException
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr

private const val BYTES_PER_KB = 1000

/** The translated text of a notice error; other failures keep their message. */
internal fun Throwable.noticeMessage(): UiText =
    (this as? TalkNoticeException)?.uiText() ?: messageOr(Res.string.notice_failed)

private fun TalkNoticeException.uiText(): UiText = when (this) {
    is TalkNoticeException.NotAllowed -> UiText(Res.string.notice_error_not_allowed)
    is TalkNoticeException.InvalidTitle -> UiText(Res.string.notice_error_title, listOf(MAX_TITLE_LENGTH))
    is TalkNoticeException.InvalidImageName ->
        UiText(Res.string.notice_error_image_name, listOf(MAX_IMAGE_NAME_LENGTH))
    is TalkNoticeException.ImageTooLarge ->
        UiText(Res.string.notice_error_image_size, listOf(MAX_IMAGE_BYTES / BYTES_PER_KB))
    is TalkNoticeException.ImageTooLargePixels ->
        UiText(Res.string.notice_error_image_pixels, listOf(MAX_IMAGE_PIXELS))
    is TalkNoticeException.NotAPng -> UiText(Res.string.notice_error_not_png)
    is TalkNoticeException.TooManyImages -> UiText(Res.string.notice_error_too_many, listOf(MAX_IMAGES))
}
