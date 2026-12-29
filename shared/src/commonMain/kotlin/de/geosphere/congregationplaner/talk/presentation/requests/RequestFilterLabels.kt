package de.geosphere.congregationplaner.talk.presentation.requests

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.request_filter_all
import congregationplaner.shared.generated.resources.request_filter_confirm
import congregationplaner.shared.generated.resources.request_filter_contact
import congregationplaner.shared.generated.resources.request_filter_date
import congregationplaner.shared.generated.resources.request_filter_deferred
import de.geosphere.congregationplaner.talk.domain.model.RequestFilter
import org.jetbrains.compose.resources.StringResource

/** The translated name of a filter chip. */
internal val RequestFilter.textRes: StringResource
    get() = when (this) {
        RequestFilter.ALL -> Res.string.request_filter_all
        RequestFilter.CONTACT -> Res.string.request_filter_contact
        RequestFilter.DATE -> Res.string.request_filter_date
        RequestFilter.CONFIRM -> Res.string.request_filter_confirm
        RequestFilter.DEFERRED -> Res.string.request_filter_deferred
    }
