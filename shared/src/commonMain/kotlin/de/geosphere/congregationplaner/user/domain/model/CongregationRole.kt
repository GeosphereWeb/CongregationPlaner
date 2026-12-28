package de.geosphere.congregationplaner.user.domain.model

/**
 * Equal-ranking duties of a member within their congregation (ADR-0012). A member can combine several roles; without a
 * role they are a plain member.
 */
enum class CongregationRole {
    /** Maintains the congregation data and manages the members. */
    CONGREGATION_ADMIN,

    /** Plans the weekend talks. */
    TALK_PLANNER,

    /**
     * Sees the talk planning (slots, speaker list, talk history) and marks speakers as informed; plans and changes
     * nothing
     * else.
     */
    TALK_HELPER,

    /** Plans the midweek meeting. */
    TASK_PLANNER,

    /** Sends announcements to the whole congregation or to groups and roles (ADR-0035). */
    NOTIFICATION_SENDER,
    ;

    companion object {
        /** Unknown values are ignored (deny by default). */
        fun fromValues(values: Iterable<String?>): Set<CongregationRole> =
            values.mapNotNull { value -> entries.firstOrNull { it.name == value } }.toSet()
    }
}
