package com.example.data.model

import com.example.data.db.AmountGivenEntity
import com.example.data.db.ChitGroupEntity
import com.example.data.db.MemberEntity
import com.example.data.db.PaymentEntity

enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    TAMIL("ta", "தமிழ்");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            if (code == TAMIL.code) TAMIL else ENGLISH
    }
}

enum class AppThemeMode(val code: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromCode(code: String?): AppThemeMode = when (code) {
            DARK.code -> DARK
            SYSTEM.code -> SYSTEM
            else -> LIGHT
        }
    }
}

enum class AppColorTheme(val code: String, val labelEn: String, val labelTa: String) {
    EMERALD("emerald", "Emerald", "மரகதம்"),
    ROYAL_BLUE("blue", "Royal Blue", "நீலம்"),
    MAROON("maroon", "Maroon", "அரக்கு"),
    TEAL("teal", "Ocean Teal", "நீலப்பச்சை"),
    INDIGO("indigo", "Indigo", "கருநீலம்"),
    BRONZE("bronze", "Bronze", "வெண்கலம்");

    companion object {
        fun fromCode(code: String?): AppColorTheme =
            entries.find { it.code == code } ?: EMERALD
    }
}

enum class GroupStatus(val code: String) {
    ACTIVE("ACTIVE"),
    COMPLETED("COMPLETED")
}

enum class TransactionType(val code: String) {
    PAYMENT("PAYMENT"),
    AMOUNT_GIVEN("AMOUNT_GIVEN")
}

data class AppPreferences(
    val companyName: String = "DEGO CHIT",
    val companyPhone: String = "",
    val companyAddress: String = "",
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val colorTheme: AppColorTheme = AppColorTheme.EMERALD,
    val smsTemplateEn: String = "Dear [Member Name], your pending chit payment is ₹[Balance Amount]. Kindly make the payment. Thank you – DEGO CHIT.",
    val smsTemplateTa: String = "அன்புள்ள [Member Name], உங்கள் நிலுவை சீட்டு தொகை ₹[Balance Amount]. தயவுசெய்து பணத்தைச் செலுத்தவும். நன்றி – DEGO CHIT.",
    val lastAutoBackupDate: String = ""
)

data class DashboardStats(
    val totalMembers: Int = 0,
    val activeGroups: Int = 0,
    val completedGroups: Int = 0,
    val totalChitAmount: Double = 0.0,
    val totalCollection: Double = 0.0,
    val pendingBalance: Double = 0.0,
    val todaysCollection: Double = 0.0,
    val totalAmountGiven: Double = 0.0
)

data class GroupSummary(
    val group: ChitGroupEntity,
    val activeMembers: Int,
    val totalCollection: Double,
    val pendingBalance: Double,
    val totalAmountGiven: Double,
    val remainingPool: Double
)

data class MemberSummary(
    val member: MemberEntity,
    val groupName: String,
    val totalChitAmount: Double,
    val totalPaid: Double,
    val remainingBalance: Double,
    val totalPaymentsCount: Int
)

data class MonthOption(
    val monthNumber: Int,
    val monthKey: String,   // YYYY-MM
    val displayLabel: String // e.g., Month 1 • Jan 2026
)

data class DailyReport(
    val date: String,
    val collection: Double,
    val payments: List<PaymentEntity>,
    val pendingBalance: Double,
    val amountGivenTotal: Double,
    val distributions: List<AmountGivenEntity>
)

data class MonthlyMemberBreakdown(
    val memberId: String,
    val memberName: String,
    val groupId: String,
    val groupName: String,
    val paidInMonth: Double,
    val pendingBalance: Double
)

data class MonthlyReport(
    val monthKey: String,
    val collection: Double,
    val pendingAmount: Double,
    val amountGivenTotal: Double,
    val memberPayments: List<MonthlyMemberBreakdown>,
    val distributions: List<AmountGivenEntity>
)

data class YearlyMonthRow(
    val monthKey: String,
    val label: String,
    val collection: Double,
    val amountGiven: Double,
    val paymentCount: Int
)

data class YearlyReport(
    val year: String,
    val collection: Double,
    val pendingBalance: Double,
    val amountGivenTotal: Double,
    val monthSummaries: List<YearlyMonthRow>
)

sealed interface ActionResult {
    data class Success(val message: String) : ActionResult
    data class Error(val message: String) : ActionResult
}

object SettingKeys {
    const val COMPANY_NAME = "company_name"
    const val COMPANY_PHONE = "company_phone"
    const val COMPANY_ADDRESS = "company_address"
    const val LANGUAGE = "language"
    const val THEME_MODE = "theme_mode"
    const val THEME_COLOR = "theme_color"
    const val SMS_TEMPLATE_EN = "sms_template_en"
    const val SMS_TEMPLATE_TA = "sms_template_ta"
    const val LAST_AUTO_BACKUP_DATE = "last_auto_backup_date"
    const val NEXT_GROUP_SEQ = "next_group_seq"
    const val NEXT_MEMBER_SEQ = "next_member_seq"
    const val NEXT_PAYMENT_SEQ = "next_payment_seq"
    const val NEXT_GIVEN_SEQ = "next_given_seq"
    const val NEXT_TXN_SEQ = "next_txn_seq"
}
