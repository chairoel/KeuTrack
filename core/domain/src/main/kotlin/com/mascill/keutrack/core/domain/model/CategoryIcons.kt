package com.mascill.keutrack.core.domain.model

/**
 * Icon keys a custom category may use. Keys match the Material icon names already
 * stored on default categories so every surface can resolve the same string.
 */
object CategoryIcons {

    const val DEFAULT = "MoreHoriz"

    data class Option(
        val key: String,
        val label: String,
    )

    val options: List<Option> =
        listOf(
            Option("Restaurant", "Makanan"),
            Option("LocalCafe", "Minuman"),
            Option("DirectionsCar", "Mobil"),
            Option("TwoWheeler", "Motor"),
            Option("LocalGasStation", "Bensin"),
            Option("ShoppingCart", "Belanja"),
            Option("Checkroom", "Pakaian"),
            Option("Home", "Rumah"),
            Option("Receipt", "Tagihan"),
            Option("PhoneAndroid", "Pulsa"),
            Option("School", "Pendidikan"),
            Option("MenuBook", "Buku"),
            Option("Movie", "Hiburan"),
            Option("SportsEsports", "Game"),
            Option("LocalHospital", "Kesehatan"),
            Option("FitnessCenter", "Olahraga"),
            Option("Spa", "Perawatan"),
            Option("ChildCare", "Anak"),
            Option("Pets", "Hewan"),
            Option("CardGiftcard", "Hadiah"),
            Option("Flight", "Liburan"),
            Option("Work", "Kerja"),
            Option("Payments", "Gaji"),
            Option("Savings", "Tabungan"),
            Option("AccountBalance", "Bank"),
            Option("TrendingUp", "Investasi"),
            Option("VolunteerActivism", "Donasi"),
            Option("Handyman", "Perbaikan"),
            Option("Cake", "Acara"),
            Option(DEFAULT, "Lainnya"),
        )

    val keys: Set<String> = options.map { it.key }.toSet()

    fun normalize(icon: String?): String =
        icon?.takeIf { it in keys } ?: DEFAULT
}
