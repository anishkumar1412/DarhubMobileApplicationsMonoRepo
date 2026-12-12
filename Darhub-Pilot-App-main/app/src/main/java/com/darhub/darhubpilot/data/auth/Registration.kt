package com.darhub.darhubpilot.data.auth

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.google.gson.Gson
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import okio.source

/** Files the backend accepts at registration, with the multipart field name it expects for each. */
enum class DocumentType(val field: String) {
    AADHAAR("aaddhar_image"),
    PAN("pan_card_image"),
    DGCA("dcga_pilot_cert"),
    LICENSE("dcga_pilot_license"),
    INSURANCE("insurance_doc"),
    MEDICAL("medical_certificate"),
    PASSBOOK("passbook_image")
    // The app's "Other document" upload has no backend field, so it is not sent.
}

data class BankDetailsInput(
    val bankName: String,
    val accountHolder: String,
    val accountNumber: String,
    val ifsc: String
) {
    override fun toString() = "BankDetailsInput(bankName=$bankName, accountNumber=***)"
}

/** Everything the backend's pilot registration needs. [documents] hold content-URI strings. */
data class PilotRegistrationForm(
    val firstName: String,
    val lastName: String,
    val email: String,
    val mobile: String,
    val password: String,
    val dob: String?,                       // dd/MM/yyyy, as the backend accepts it
    val upiId: String?,                     // the backend stores one UPI id
    val bank: BankDetailsInput?,
    val documents: Map<DocumentType, String>
) {
    override fun toString() = "PilotRegistrationForm(email=$email, password=***)"
}

class RegistrationPayload(
    val fields: Map<String, RequestBody>,
    val files: List<MultipartBody.Part>
)

fun interface RegistrationFactory {
    fun build(form: PilotRegistrationForm): RegistrationPayload
}

/** What the backend will take: JPEG/PNG up to 5 MB per file. Checked when the pilot picks a file, not after a failed upload. */
object UploadValidator {
    const val MAX_BYTES = 5L * 1024 * 1024
    private val ALLOWED_TYPES = setOf("image/jpeg", "image/jpg", "image/png")

    enum class Check { Ok, UnsupportedType, TooLarge, Unreadable }

    fun check(mimeType: String?, sizeBytes: Long?): Check = when {
        mimeType == null || sizeBytes == null -> Check.Unreadable
        mimeType.lowercase() !in ALLOWED_TYPES -> Check.UnsupportedType
        sizeBytes > MAX_BYTES -> Check.TooLarge
        else -> Check.Ok
    }

    fun inspect(resolver: ContentResolver, uri: Uri): Check =
        check(resolver.getType(uri), fileSize(resolver, uri))

    fun fileSize(resolver: ContentResolver, uri: Uri): Long? = try {
        resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null
        }
    } catch (_: Exception) {
        null
    }
}

/** Streams a picked file from its content URI straight into the request, instead of loading it into memory. */
private class ContentUriRequestBody(
    private val resolver: ContentResolver,
    private val uri: Uri,
    private val mediaType: MediaType?,
    private val length: Long
) : RequestBody() {
    override fun contentType() = mediaType
    override fun contentLength() = length
    override fun writeTo(sink: BufferedSink) {
        val input = resolver.openInputStream(uri) ?: throw java.io.IOException("Cannot open the selected file")
        input.use { sink.writeAll(it.source()) }
    }
}

class ContentResolverRegistrationFactory(private val resolver: ContentResolver) : RegistrationFactory {

    override fun build(form: PilotRegistrationForm): RegistrationPayload {
        val fields = linkedMapOf<String, RequestBody>()
        fun text(name: String, value: String?) {
            if (!value.isNullOrBlank()) fields[name] = value.toRequestBody(TEXT)
        }

        text("first_name", form.firstName)
        text("last_name", form.lastName)
        text("email", form.email)
        text("mobile_number", form.mobile)
        text("password", form.password)
        text("dob", form.dob)
        text("upi_id", form.upiId)
        // The e-mail OTP was verified before registration; the mobile number was not verified.
        text("isverifyEmail", "true")
        text("isMobileVerify", "false")
        form.bank?.let {
            val bank = listOf(
                mapOf(
                    "bank_name" to it.bankName,
                    "acc_holder_name" to it.accountHolder,
                    "acc_number" to it.accountNumber,
                    "ifsc_code" to it.ifsc,
                    "is_primary" to true
                )
            )
            text("bank_details", Gson().toJson(bank))
        }

        val files = form.documents.mapNotNull { (type, uriString) ->
            val uri = Uri.parse(uriString)
            val mime = resolver.getType(uri) ?: return@mapNotNull null
            val size = UploadValidator.fileSize(resolver, uri) ?: -1L
            val name = displayName(uri) ?: "${type.field}.${if (mime.endsWith("png")) "png" else "jpg"}"
            MultipartBody.Part.createFormData(type.field, name, ContentUriRequestBody(resolver, uri, mime.toMediaTypeOrNull(), size))
        }
        return RegistrationPayload(fields, files)
    }

    private fun displayName(uri: Uri): String? = try {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst() && !it.isNull(0)) it.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }

    private companion object {
        val TEXT = "text/plain; charset=utf-8".toMediaTypeOrNull()
    }
}
