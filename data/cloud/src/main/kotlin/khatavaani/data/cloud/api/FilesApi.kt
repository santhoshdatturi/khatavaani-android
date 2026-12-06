package khatavaani.data.cloud.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

@Serializable
data class FileUploadRequestDto(
  val filename: String,
  @SerialName("mime_type") val mimeType: String,
  val scope: String = "uploads",
)

@Serializable
data class FileUploadResponseDto(
  @SerialName("file_id") val fileId: String,
  @SerialName("object_key") val objectKey: String,
  @SerialName("upload_url") val uploadUrl: String,
)

@Serializable
data class FileDownloadResponseDto(
  @SerialName("file_id") val fileId: String,
  @SerialName("download_url") val downloadUrl: String,
)

interface FilesApi {
  @POST("files/upload-url")
  suspend fun createUploadUrl(@Body payload: FileUploadRequestDto): FileUploadResponseDto

  @GET("files/{fileId}/download-url")
  suspend fun getDownloadUrl(@Path("fileId") fileId: String): FileDownloadResponseDto
}
