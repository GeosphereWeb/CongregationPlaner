package de.geosphere.congregationplaner.auth.data

import com.google.gson.JsonParser

/** The provider ids (`password`, `google.com`) of the first user in an `accounts:lookup` response. */
internal fun providerIdsFromLookup(json: String): List<String> = runCatching {
    JsonParser.parseString(json).asJsonObject.getAsJsonArray("users")?.firstOrNull()?.asJsonObject
        ?.getAsJsonArray("providerUserInfo")
        ?.mapNotNull { it.asJsonObject.get("providerId")?.asString }
}.getOrNull().orEmpty()
