package de.geosphere.congregationplaner.talk.data

import com.google.gson.JsonObject
import de.geosphere.congregationplaner.auth.data.FirebaseAuthManager
import de.geosphere.congregationplaner.firestore.DesktopLiveSource
import de.geosphere.congregationplaner.firestore.FirestoreRestClient
import de.geosphere.congregationplaner.firestore.firestoreFields
import de.geosphere.congregationplaner.firestore.firestoreNullableString
import de.geosphere.congregationplaner.firestore.observeCollection
import de.geosphere.congregationplaner.firestore.optionalStringField
import de.geosphere.congregationplaner.firestore.runCatchingIo
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.repository.TalkPlanningSettingsRepository
import kotlinx.coroutines.flow.Flow
import java.net.http.HttpClient

internal class FirestoreRestTalkPlanningSettingsRepository(
    httpClient: HttpClient = FirestoreRestClient.defaultHttpClient(),
    idTokenProvider: () -> String? = FirebaseAuthManager::currentUserIdToken,
    private val live: DesktopLiveSource? = null,
) : TalkPlanningSettingsRepository {
    private val client = FirestoreRestClient(httpClient, idTokenProvider, "Sign in before accessing the talk planning.")

    override fun observe(congregation: CongregationRef): Flow<TalkPlanningSettings> =
        live.observeCollection(client, congregation.settingsPath) { documents ->
            documents
                .firstOrNull { it.id == TALK_PLANNING_SETTINGS_ID }
                ?.let { document ->
                    TalkPlanningSettings(
                        speakerFreeSince = parseSettingsDate(
                            document.fields.optionalStringField(SPEAKER_FREE_SINCE_FIELD),
                        ),
                        talkFreeSince = parseSettingsDate(document.fields.optionalStringField(TALK_FREE_SINCE_FIELD)),
                        talkPauses = talkPausesOf(readPauseEntries(document.fields)),
                    )
                } ?: TalkPlanningSettings()
        }

    override suspend fun save(
        congregation: CongregationRef,
        settings: TalkPlanningSettings,
    ): Result<TalkPlanningSettings> = runCatchingIo {
        val body = firestoreFields(
            JsonObject().apply {
                add(SPEAKER_FREE_SINCE_FIELD, firestoreNullableString(settings.speakerFreeSince?.toString()))
                add(TALK_FREE_SINCE_FIELD, firestoreNullableString(settings.talkFreeSince?.toString()))
                add(TALK_PAUSES_FIELD, pausesValue(settings.talkPauses))
            },
        )
        // PATCH ohne updateMask ersetzt das Dokument und legt es bei Bedarf an.
        client.request("PATCH", client.documentUrl(congregation.settingsPath, TALK_PLANNING_SETTINGS_ID), body)
        settings
    }
}

// Die Pausen als Map von Nummer auf eine Map mit den beiden Datumsfeldern.
private fun pausesValue(pauses: Map<Int, TalkPause>): JsonObject = JsonObject().apply {
    val fields = JsonObject()
    pauses.toSortedMap().forEach { (number, pause) -> fields.add(number.toString(), pauseValue(pause)) }
    add("mapValue", JsonObject().apply { add("fields", fields) })
}

private fun pauseValue(pause: TalkPause): JsonObject {
    val entry = JsonObject().apply {
        add(PAUSE_FROM_FIELD, firestoreNullableString(pause.from?.toString()))
        add(PAUSE_TO_FIELD, firestoreNullableString(pause.to?.toString()))
    }
    return JsonObject().apply { add("mapValue", JsonObject().apply { add("fields", entry) }) }
}

// Einträge, die keine Map sind, werden übersprungen; ein fehlendes Feld ist eine leere Liste.
private fun readPauseEntries(fields: JsonObject): List<Triple<String, String?, String?>> =
    fields.get(TALK_PAUSES_FIELD)?.takeIf { it.isJsonObject }?.asJsonObject
        ?.getAsJsonObject("mapValue")?.getAsJsonObject("fields")?.entrySet()
        ?.mapNotNull { (key, value) ->
            val entry = value.takeIf { it.isJsonObject }?.asJsonObject
                ?.getAsJsonObject("mapValue")?.getAsJsonObject("fields") ?: return@mapNotNull null
            Triple(key, entry.optionalStringField(PAUSE_FROM_FIELD), entry.optionalStringField(PAUSE_TO_FIELD))
        }
        .orEmpty()
