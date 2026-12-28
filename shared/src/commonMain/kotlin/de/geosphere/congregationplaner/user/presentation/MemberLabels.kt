package de.geosphere.congregationplaner.user.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.appointment_elder
import congregationplaner.shared.generated.resources.appointment_ministerial_servant
import congregationplaner.shared.generated.resources.appointment_none
import congregationplaner.shared.generated.resources.duty_assistant
import congregationplaner.shared.generated.resources.duty_leader
import congregationplaner.shared.generated.resources.gender_female
import congregationplaner.shared.generated.resources.gender_male
import congregationplaner.shared.generated.resources.relation_child
import congregationplaner.shared.generated.resources.relation_other
import congregationplaner.shared.generated.resources.relation_spouse
import congregationplaner.shared.generated.resources.role_congregation_admin
import congregationplaner.shared.generated.resources.role_notification_sender
import congregationplaner.shared.generated.resources.role_talk_helper
import congregationplaner.shared.generated.resources.role_talk_planner
import congregationplaner.shared.generated.resources.role_task_planner
import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.FamilyRelation
import de.geosphere.congregationplaner.user.domain.model.Gender
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupRole
import org.jetbrains.compose.resources.StringResource

internal val CongregationRole.labelRes: StringResource
    get() = when (this) {
        CongregationRole.CONGREGATION_ADMIN -> Res.string.role_congregation_admin
        CongregationRole.TALK_PLANNER -> Res.string.role_talk_planner
        CongregationRole.TALK_HELPER -> Res.string.role_talk_helper
        CongregationRole.TASK_PLANNER -> Res.string.role_task_planner
        CongregationRole.NOTIFICATION_SENDER -> Res.string.role_notification_sender
    }

internal val FamilyRelation.labelRes: StringResource
    get() = when (this) {
        FamilyRelation.SPOUSE -> Res.string.relation_spouse
        FamilyRelation.CHILD -> Res.string.relation_child
        FamilyRelation.OTHER -> Res.string.relation_other
    }

internal val Gender.labelRes: StringResource
    get() = when (this) {
        Gender.MALE -> Res.string.gender_male
        Gender.FEMALE -> Res.string.gender_female
    }

internal val Appointment.labelRes: StringResource
    get() = when (this) {
        Appointment.NONE -> Res.string.appointment_none
        Appointment.MINISTERIAL_SERVANT -> Res.string.appointment_ministerial_servant
        Appointment.ELDER -> Res.string.appointment_elder
    }

internal val ServiceGroupRole.labelRes: StringResource
    get() = when (this) {
        ServiceGroupRole.LEADER -> Res.string.duty_leader
        ServiceGroupRole.ASSISTANT -> Res.string.duty_assistant
    }
