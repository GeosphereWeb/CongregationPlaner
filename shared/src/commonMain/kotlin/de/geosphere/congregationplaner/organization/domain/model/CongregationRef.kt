package de.geosphere.congregationplaner.organization.domain.model

/**
 * Full path of a congregation in the organization structure. Since the users of a congregation lie below its document,
 * the congregation must be fixed before sign-in.
 */
data class CongregationRef(
    val regionId: String,
    val subregionId: String,
    val branchId: String,
    val countryId: String,
    val circuitId: String,
    val congregationId: String,
) {
    /** The IDs of all levels, from [OrgLevel.REGION] to [OrgLevel.CONGREGATION]. */
    val ids: List<String> get() = listOf(regionId, subregionId, branchId, countryId, circuitId, congregationId)

    /** The IDs from [OrgLevel.REGION] to the circuit, i.e. the parent units of the congregation. */
    val circuitIds: List<String> get() = ids.dropLast(1)

    /** The country of the congregation; its talk list and week events apply to it. */
    val country: CountryRef get() = CountryRef(regionId, subregionId, branchId, countryId)

    val documentPath: String get() = "${OrgLevel.CONGREGATION.collectionPath(ids.dropLast(1))}/$congregationId"

    val membersPath: String get() = "$documentPath/$MEMBERS_SUBCOLLECTION"

    val adminContactsPath: String get() = "$documentPath/$ADMIN_CONTACTS_SUBCOLLECTION"

    /**
     * Link a congregation admin can pass on so that new users need not search for the congregation.
     * The path is encrypted (see [InviteLinkCodec]); every call returns a different, valid link; whoever wants to show
     * a
     * stable link must remember it.
     */
    fun toInviteLink(): String = "$INVITE_LINK_PREFIX${InviteLinkCodec.encrypt(documentPath)}"

    companion object {
        const val INVITE_LINK_PREFIX = "congregationplaner://join/"
        const val MEMBERS_SUBCOLLECTION = "members"
        const val ADMIN_CONTACTS_SUBCOLLECTION = "adminContacts"

        fun fromIds(ids: List<String>): CongregationRef? {
            if (ids.size != OrgLevel.entries.size || !ids.all(::isValidSegment)) return null
            val id = ids.iterator()
            return CongregationRef(id.next(), id.next(), id.next(), id.next(), id.next(), id.next())
        }

        /**
         * Reads an encrypted invitation link (with or without prefix); returns `null` if the input describes no
         * congregation.
         * Plain-text paths are no longer accepted.
         */
        fun parse(input: String): CongregationRef? {
            val token = input.trim().removePrefix(INVITE_LINK_PREFIX).trim('/')
            return InviteLinkCodec.decrypt(token)?.let(::fromDocumentPath)
        }

        /** Reads a congregation path (`region/…/congregation/{id}`), e.g. from the local store. */
        fun fromDocumentPath(input: String): CongregationRef? {
            val path = input.trim().trim('/')
            val segments = path.split('/')
            if (segments.size != OrgLevel.entries.size * 2) return null
            val pairs = segments.chunked(2)
            if (pairs.map { it[0] } != OrgLevel.entries.map { it.collection }) return null
            return fromIds(pairs.map { it[1] })
        }

        // Firestore IDs must not contain a slash and must not be `.` or `..`.
        private fun isValidSegment(id: String): Boolean =
            id.isNotBlank() && id != "." && id != ".." && '/' !in id && id.none(Char::isWhitespace)
    }
}

/** The congregation selected in the sign-in including its display name. */
data class SelectedCongregation(val ref: CongregationRef, val name: String, val circuitName: String = "") {
    val displayName: String get() = name.ifBlank { ref.congregationId }
    val circuitDisplayName: String get() = circuitName.ifBlank { ref.circuitId }
}
