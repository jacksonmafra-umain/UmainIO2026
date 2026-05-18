package com.umain.io2026.server

import com.umain.io2026.server.layouts.ProfileLayouts
import com.umain.io2026.server.layouts.buildRcDocument
import androidx.compose.remote.core.CoreDocument
import androidx.compose.remote.core.RemoteComposeBuffer
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.util.ArrayList

/**
 * Round-trip sanity test: every layout encodes to a non-empty byte buffer
 * that `RemoteComposeBuffer.fromInputStream` accepts and `CoreDocument.initFromBuffer`
 * inflates without throwing. Catches profile / writer misconfigurations
 * that wouldn't surface until the Android player rejects the bytes.
 */
class RoundTripTest {
    @Test
    fun `every layout decodes back into a CoreDocument`() {
        for ((name, builder) in ProfileLayouts) {
            val bytes = buildRcDocument(builder)
            assert(bytes.isNotEmpty()) { "Encoded buffer for '$name' is empty" }

            val buffer = RemoteComposeBuffer.fromInputStream(ByteArrayInputStream(bytes))
            val document = CoreDocument()
            document.initFromBuffer(buffer)
            assertNotNull(document, "Decoded CoreDocument is null for '$name'")
            println("$name → ${bytes.size} bytes, ${document.namedColors?.size ?: 0} named colors")
        }
    }
}
