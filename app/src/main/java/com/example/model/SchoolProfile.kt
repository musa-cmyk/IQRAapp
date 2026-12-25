package com.example.model

/**
 * Identitas sekolah untuk kop surat dan tanda tangan laporan, diisi admin.
 * Disimpan di Firestore `appConfig/school`. Bagian yang kosong tidak dicetak.
 */
data class SchoolProfile(
  val name: String = "",
  val unit: String = "",
  val address: String = "",
  val phone: String = "",
  val city: String = "",
  val principalName: String = "",
  val principalId: String = "",
  val coordinatorName: String = "",
  val coordinatorId: String = ""
) {
  val isFilled: Boolean get() = name.isNotBlank()

  /** Alamat dan telepon dalam satu baris, atau kosong bila keduanya belum diisi. */
  val contactLine: String
    get() = listOf(address, if (phone.isBlank()) "" else "Telp: $phone").filter { it.isNotBlank() }.joinToString(" • ")

  /** Tempat dan tanggal tanda tangan. */
  fun dateLine(date: String): String = if (city.isBlank()) date else "$city, $date"

  /** Spasi berlebih dan baris baru dirapikan, panjang dibatasi sama seperti di firestore.rules. */
  fun cleaned() = SchoolProfile(
    name = name.tidy(MAX_LONG),
    unit = unit.tidy(MAX_LONG),
    address = address.tidy(MAX_ADDRESS),
    phone = phone.tidy(MAX_SHORT),
    city = city.tidy(MAX_SHORT),
    principalName = principalName.tidy(MAX_LONG),
    principalId = principalId.tidy(MAX_SHORT),
    coordinatorName = coordinatorName.tidy(MAX_LONG),
    coordinatorId = coordinatorId.tidy(MAX_SHORT)
  )

  fun toMap(): Map<String, Any?> = mapOf(
    "name" to name,
    "unit" to unit,
    "address" to address,
    "phone" to phone,
    "city" to city,
    "principalName" to principalName,
    "principalId" to principalId,
    "coordinatorName" to coordinatorName,
    "coordinatorId" to coordinatorId
  )

  companion object {
    const val MAX_LONG = 120
    const val MAX_ADDRESS = 200
    const val MAX_SHORT = 60

    /** Tempat menulis nama dengan tangan bila nama penanda tangan belum diisi. */
    const val BLANK_SIGNATURE = "(........................................)"

    /** "1234" dicetak "NIP. 1234"; tulisan lain seperti "NIY. 1234" dicetak apa adanya. */
    fun idLine(id: String): String = if (id.firstOrNull()?.isDigit() == true) "NIP. $id" else id

    fun fromMap(data: Map<String, Any?>?): SchoolProfile {
      fun text(key: String) = data?.get(key) as? String ?: ""
      return SchoolProfile(
        name = text("name"),
        unit = text("unit"),
        address = text("address"),
        phone = text("phone"),
        city = text("city"),
        principalName = text("principalName"),
        principalId = text("principalId"),
        coordinatorName = text("coordinatorName"),
        coordinatorId = text("coordinatorId")
      )
    }

    private fun String.tidy(max: Int) = trim().replace(Regex("\\s+"), " ").take(max).trim()
  }
}
