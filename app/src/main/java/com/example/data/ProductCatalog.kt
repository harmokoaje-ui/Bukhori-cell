package com.example.data

import com.example.model.PpobBillInquiry
import com.example.model.ProductCategory
import com.example.model.ProductItem
import com.example.model.ServerNodeInfo
import kotlin.math.abs

object ProductCatalog {

    val operators = listOf("Telkomsel", "Indosat", "XL", "Axis", "Tri", "Smartfren")

    fun detectOperator(phoneNumber: String): String {
        val clean = phoneNumber.filter { it.isDigit() }
        val normalized = when {
            clean.startsWith("62") -> "0" + clean.drop(2)
            else -> clean
        }
        if (normalized.length < 4) return "Telkomsel"
        return when (normalized.take(4)) {
            "0811", "0812", "0813", "0821", "0822", "0823", "0851", "0852", "0853" -> "Telkomsel"
            "0814", "0815", "0816", "0855", "0856", "0857", "0858" -> "Indosat"
            "0817", "0818", "0819", "0859", "0877", "0878" -> "XL"
            "0831", "0832", "0833", "0838" -> "Axis"
            "0895", "0896", "0897", "0898", "0899" -> "Tri"
            "0881", "0882", "0883", "0884", "0885", "0886", "0887", "0888", "0889" -> "Smartfren"
            else -> "Telkomsel"
        }
    }

    val pulsaProducts: List<ProductItem> = listOf(
        // Telkomsel
        ProductItem("TSEL5", "Telkomsel 5.000", "Telkomsel", ProductCategory.PULSA, 6500, 5250, 7000, "Masa aktif +7 hari • Proses 1-3 detik", true),
        ProductItem("TSEL10", "Telkomsel 10.000", "Telkomsel", ProductCategory.PULSA, 11500, 10120, 12000, "Masa aktif +15 hari • Diskon Agen", true),
        ProductItem("TSEL25", "Telkomsel 25.000", "Telkomsel", ProductCategory.PULSA, 26500, 24850, 27000, "Harga modal di bawah nominal!", true),
        ProductItem("TSEL50", "Telkomsel 50.000", "Telkomsel", ProductCategory.PULSA, 51500, 49550, 52000, "Best seller konter • Cashback langsung", true),
        ProductItem("TSEL100", "Telkomsel 100.000", "Telkomsel", ProductCategory.PULSA, 101500, 98600, 102000, "Hemat Rp 2.900 untuk agen", false),

        // Indosat
        ProductItem("ISAT5", "Indosat 5.000", "Indosat", ProductCategory.PULSA, 6300, 5180, 7000, "IM3 & Mentari nasional", false),
        ProductItem("ISAT10", "Indosat 10.000", "Indosat", ProductCategory.PULSA, 11200, 10050, 12000, "Stok melimpah 24 jam", true),
        ProductItem("ISAT25", "Indosat 25.000", "Indosat", ProductCategory.PULSA, 26000, 24750, 27000, "Promo Gokil Agen Bukhori", true),
        ProductItem("ISAT50", "Indosat 50.000", "Indosat", ProductCategory.PULSA, 51000, 49300, 52000, "Diskon spesial agen aktif", false),

        // XL
        ProductItem("XL5", "XL 5.000", "XL", ProductCategory.PULSA, 6300, 5200, 7000, "Nasional all region", false),
        ProductItem("XL10", "XL 10.000", "XL", ProductCategory.PULSA, 11200, 10080, 12000, "Cepat masuk 2 detik", true),
        ProductItem("XL25", "XL 25.000", "XL", ProductCategory.PULSA, 26000, 24800, 27000, "Harga agen termurah", true),
        ProductItem("XL50", "XL 50.000", "XL", ProductCategory.PULSA, 51000, 49400, 52000, "Bonus poin transaksi", false),

        // Axis
        ProductItem("AXIS5", "Axis 5.000", "Axis", ProductCategory.PULSA, 6200, 5150, 7000, "Proses kilat 24 jam", false),
        ProductItem("AXIS10", "Axis 10.000", "Axis", ProductCategory.PULSA, 11000, 9980, 12000, "Modal di bawah Rp 10rb!", true),
        ProductItem("AXIS25", "Axis 25.000", "Axis", ProductCategory.PULSA, 26000, 24650, 27000, "Diskon besar akhir tahun", true),

        // Tri
        ProductItem("TRI5", "Tri 5.000", "Tri", ProductCategory.PULSA, 6100, 5120, 7000, "Menambah masa aktif", false),
        ProductItem("TRI10", "Tri 10.000", "Tri", ProductCategory.PULSA, 11000, 9950, 12000, "Termurah se-Indonesia!", true),
        ProductItem("TRI25", "Tri 25.000", "Tri", ProductCategory.PULSA, 25800, 24600, 27000, "Profit agen hingga Rp 2.400", true),

        // Smartfren
        ProductItem("SMF10", "Smartfren 10.000", "Smartfren", ProductCategory.PULSA, 11200, 9990, 12000, "All Smartfren 4G LTE", true),
        ProductItem("SMF25", "Smartfren 25.000", "Smartfren", ProductCategory.PULSA, 26000, 24700, 27000, "Proses otomatis server utama", false),
        ProductItem("SMF50", "Smartfren 50.000", "Smartfren", ProductCategory.PULSA, 51000, 49200, 52000, "Diskon khusus agen", true)
    )

    val dataProducts: List<ProductItem> = listOf(
        ProductItem("TSEL_D3", "Telkomsel Combo Sakti 5GB", "Telkomsel", ProductCategory.DATA, 25000, 21900, 25000, "30 Hari • Kuota utama + Nelpon", true),
        ProductItem("TSEL_D15", "Telkomsel InternetMAX 15GB", "Telkomsel", ProductCategory.DATA, 55000, 49500, 55000, "30 Hari • Full 24 Jam Nasional", true),
        ProductItem("ISAT_F12", "Indosat Freedom Internet 12GB", "Indosat", ProductCategory.DATA, 42000, 36800, 42000, "30 Hari • Tanpa pembagian waktu", true),
        ProductItem("ISAT_F30", "Indosat Freedom 30GB", "Indosat", ProductCategory.DATA, 75000, 67500, 75000, "30 Hari • Unlimited Apps", false),
        ProductItem("XL_XC18", "XL Xtra Combo Flex 18GB", "XL", ProductCategory.DATA, 50000, 44200, 50000, "30 Hari • Bonus kuota area", true),
        ProductItem("AXIS_B10", "Axis Bronet 24 Jam 10GB", "Axis", ProductCategory.DATA, 36000, 31400, 36000, "30 Hari • Best seller pelajar", true),
        ProductItem("TRI_H14", "Tri Happy 14GB 30 Hari", "Tri", ProductCategory.DATA, 40000, 35200, 40000, "30 Hari • Kuota utama 24 Jam", true),
        ProductItem("SMF_UNL", "Smartfren Unlimited Nonstop 12GB", "Smartfren", ProductCategory.DATA, 45000, 39800, 45000, "30 Hari • FUP Harian lega", false)
    )

    val plnTokenProducts: List<ProductItem> = listOf(
        ProductItem("PLN20", "Token Listrik PLN 20.000", "PLN Prabayar", ProductCategory.TOKEN_PLN, 22500, 19850, 22500, "Admin super murah • SN 20 Digit instan", true),
        ProductItem("PLN50", "Token Listrik PLN 50.000", "PLN Prabayar", ProductCategory.TOKEN_PLN, 52500, 49750, 52500, "Favorit pelanggan • Profit Rp 2.750", true),
        ProductItem("PLN100", "Token Listrik PLN 100.000", "PLN Prabayar", ProductCategory.TOKEN_PLN, 102500, 99650, 102500, "Diskon agen resmi PLN 24 jam", true),
        ProductItem("PLN200", "Token Listrik PLN 200.000", "PLN Prabayar", ProductCategory.TOKEN_PLN, 202500, 199500, 202500, "Cepat & stabil via server khusus PLN", false),
        ProductItem("PLN500", "Token Listrik PLN 500.000", "PLN Prabayar", ProductCategory.TOKEN_PLN, 502500, 499300, 503000, "Untuk rumah & usaha • Profit tinggi", false),
        ProductItem("PLN1000", "Token Listrik PLN 1.000.000", "PLN Prabayar", ProductCategory.TOKEN_PLN, 1002500, 999100, 1003500, "Nominal besar prioritas", false)
    )

    data class PpobBillerMeta(
        val code: String,
        val name: String,
        val subtitle: String,
        val hint: String,
        val adminFee: Long,
        val agentCashback: Long
    )

    val ppobBillers: List<PpobBillerMeta> = listOf(
        PpobBillerMeta("PLNPASCA", "PLN Pascabayar", "Tagihan listrik bulanan", "Contoh: 538210449102", 2750, 1600),
        PpobBillerMeta("BPJS", "BPJS Kesehatan", "Iuran JKN-KIS keluarga", "Contoh: 0001482910324", 2500, 1400),
        PpobBillerMeta("PDAM", "PDAM Air Minum", "Tagihan air kota/kabupaten", "Contoh: 102948120", 2500, 1300),
        PpobBillerMeta("INDIHOME", "Telkom / IndiHome", "Internet & telepon rumah", "Contoh: 122849102841", 3000, 1750),
        PpobBillerMeta("FIF", "Multifinance / Cicilan", "FIF, Adira, WOM, BAF", "Contoh: 8821049123", 3500, 1800),
        PpobBillerMeta("PGN", "Gas PGN", "Tagihan gas rumah tangga", "Contoh: 0192837465", 2500, 1250),
        PpobBillerMeta("TVKABEL", "TV Kabel & Streaming", "MNC Vision, Nex, K-Vision", "Contoh: 4001928371", 2500, 1400),
        PpobBillerMeta("PBB", "Pajak Bumi & Bangunan", "NOP PBB daerah nasional", "Contoh: 327501000201", 4000, 1900)
    )

    fun inquirePpobBill(biller: PpobBillerMeta, customerId: String): PpobBillInquiry {
        val seed = abs((biller.code + customerId).hashCode())
        val sampleNames = listOf(
            "BUDI SANTOSO", "SITI AMINAH", "HENDRA WIJAYA", "NURUL HIDAYAH",
            "AHMAD FAUZI", "DEWI LESTARI", "RAHMAT HIDAYAT", "RATNA SARI"
        )
        val baseBill = when (biller.code) {
            "BPJS" -> 35000L * ((seed % 4) + 1)
            "PDAM" -> 48000L + (seed % 12) * 7500L
            "INDIHOME" -> 285000L + (seed % 5) * 45000L
            "FIF" -> 425000L + (seed % 8) * 65000L
            "PLNPASCA" -> 115000L + (seed % 15) * 18500L
            else -> 75000L + (seed % 10) * 15000L
        }
        return PpobBillInquiry(
            billerCode = biller.code,
            billerName = biller.name,
            customerId = customerId.trim(),
            customerName = sampleNames[seed % sampleNames.size],
            period = "DES 2026",
            billAmount = baseBill,
            adminFee = biller.adminFee,
            agentCashback = biller.agentCashback
        )
    }

    val defaultServers: List<ServerNodeInfo> = listOf(
        ServerNodeInfo(
            id = "srv_jkt_01",
            name = "Server 1 - Jakarta Core",
            code = "SRV-JKT-01",
            region = "IDC Jakarta Selatan",
            latencyMs = 28,
            uptimePercent = "99.98%",
            loadPercent = 34,
            specialty = "Utama • Pulsa & Data All Operator"
        ),
        ServerNodeInfo(
            id = "srv_sby_02",
            name = "Server 2 - Surabaya Backup",
            code = "SRV-SBY-02",
            region = "Surabaya Tier-3 DC",
            latencyMs = 43,
            uptimePercent = "99.95%",
            loadPercent = 22,
            specialty = "Failover • Jalur Cadangan Anti-Pending"
        ),
        ServerNodeInfo(
            id = "srv_cloud_03",
            name = "Server 3 - Cloud PPOB 24H",
            code = "SRV-CLOUD-03",
            region = "Multi-Zone Cloud Nusantara",
            latencyMs = 31,
            uptimePercent = "99.99%",
            loadPercent = 41,
            specialty = "Khusus Token PLN & Tagihan PPOB 24 Jam"
        )
    )

    val bankChannels = listOf("BCA", "BRI", "BNI", "MANDIRI")
}
