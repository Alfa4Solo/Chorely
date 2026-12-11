package com.chorly.app.data.remote

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

internal object NullableAuthorIdSerializer : KSerializer<Long?> {
    private val delegate = Long.serializer().nullable
    override val descriptor = delegate.descriptor

    // The wire format uses 0 for an author who no longer has a user ID.
    override fun deserialize(decoder: Decoder): Long? =
        delegate.deserialize(decoder)?.takeUnless { it == 0L }

    override fun serialize(encoder: Encoder, value: Long?) =
        delegate.serialize(encoder, value ?: 0L)
}
