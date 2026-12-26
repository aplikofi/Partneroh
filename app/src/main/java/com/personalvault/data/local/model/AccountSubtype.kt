package com.personalvault.data.local.model

enum class AccountSubtype(
    val label: String,
    val accountType: AccountType,
    val defaultIconKey: String
) {
    PAYMENT_ACCOUNT("Payment Account", AccountType.BANK, "BankBuilding"),
    SAVINGS_ACCOUNT("Savings Account", AccountType.SAVINGS, "CoinPiggy"),
    CREDIT_CARD("Credit Card", AccountType.CREDIT, "CreditCard"),
    INVESTMENT("Investment", AccountType.SAVINGS, "BarChartUp"),
    PRECAUTION("Precaution", AccountType.SAVINGS, "ShieldCheck"),
    LIABILITY("Liability", AccountType.CREDIT, "ReceiptCheck"),
    BUSINESS_ACCOUNT("Business Account", AccountType.BANK, "BriefcaseWork"),
    CASH("Cash", AccountType.CASH, "WalletMoney"),
    OTHER("Other", AccountType.WALLET, "WalletMoney");

    companion object {
        fun fromLabelOrType(label: String?, type: AccountType): AccountSubtype {
            if (!label.isNullOrBlank()) {
                entries.firstOrNull { it.label.equals(label, ignoreCase = true) }?.let { return it }
            }
            return when (type) {
                AccountType.BANK -> PAYMENT_ACCOUNT
                AccountType.SAVINGS -> SAVINGS_ACCOUNT
                AccountType.CREDIT -> CREDIT_CARD
                AccountType.CASH -> CASH
                AccountType.WALLET -> OTHER
            }
        }
    }
}

