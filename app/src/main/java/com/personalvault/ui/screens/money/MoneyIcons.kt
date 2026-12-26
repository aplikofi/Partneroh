package com.personalvault.ui.screens.money

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.personalvault.data.local.model.AccountType
import com.personalvault.ui.components.form.CategoryIconCatalog

/**
 * Vector icons for the Money module bottom navigation bar matching `overview with changes.jpg`.
 */
object MoneyIcons {

    val OverviewGrid: ImageVector by lazy {
        ImageVector.Builder(
            name = "OverviewGrid",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                // Top-left rounded square
                moveTo(4f, 4f)
                horizontalLineTo(10f)
                curveTo(10.55f, 4f, 11f, 4.45f, 11f, 5f)
                verticalLineTo(10f)
                curveTo(11f, 10.55f, 10.55f, 11f, 10f, 11f)
                horizontalLineTo(4f)
                curveTo(3.45f, 11f, 3f, 10.55f, 3f, 10f)
                verticalLineTo(5f)
                curveTo(3f, 4.45f, 3.45f, 4f, 4f, 4f)
                close()
                // Top-right rounded square
                moveTo(14f, 4f)
                horizontalLineTo(20f)
                curveTo(20.55f, 4f, 21f, 4.45f, 21f, 5f)
                verticalLineTo(10f)
                curveTo(21f, 10.55f, 20.55f, 11f, 20f, 11f)
                horizontalLineTo(14f)
                curveTo(13.45f, 11f, 13f, 10.55f, 13f, 10f)
                verticalLineTo(5f)
                curveTo(13f, 4.45f, 13.45f, 4f, 14f, 4f)
                close()
                // Bottom-left rounded square
                moveTo(4f, 13f)
                horizontalLineTo(10f)
                curveTo(10.55f, 13f, 11f, 13.45f, 11f, 14f)
                verticalLineTo(19f)
                curveTo(11f, 19.55f, 10.55f, 20f, 10f, 20f)
                horizontalLineTo(4f)
                curveTo(3.45f, 20f, 3f, 19.55f, 3f, 19f)
                verticalLineTo(14f)
                curveTo(3f, 13.45f, 3.45f, 13f, 4f, 13f)
                close()
                // Bottom-right rounded square
                moveTo(14f, 13f)
                horizontalLineTo(20f)
                curveTo(20.55f, 13f, 21f, 13.45f, 21f, 14f)
                verticalLineTo(19f)
                curveTo(21f, 19.55f, 20.55f, 20f, 20f, 20f)
                horizontalLineTo(14f)
                curveTo(13.45f, 20f, 13f, 19.55f, 13f, 19f)
                verticalLineTo(14f)
                curveTo(13f, 13.45f, 13.45f, 13f, 14f, 13f)
                close()
            }
        }.build()
    }

    val TransactionsList: ImageVector by lazy {
        ImageVector.Builder(
            name = "TransactionsList",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(19f, 3f)
                horizontalLineTo(5f)
                curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
                horizontalLineTo(19f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                verticalLineTo(5f)
                curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
                close()
                moveTo(9f, 17f)
                horizontalLineTo(7f)
                verticalLineTo(15f)
                horizontalLineTo(9f)
                verticalLineTo(17f)
                close()
                moveTo(9f, 13f)
                horizontalLineTo(7f)
                verticalLineTo(11f)
                horizontalLineTo(9f)
                verticalLineTo(13f)
                close()
                moveTo(9f, 9f)
                horizontalLineTo(7f)
                verticalLineTo(7f)
                horizontalLineTo(9f)
                verticalLineTo(9f)
                close()
                moveTo(17f, 17f)
                horizontalLineTo(11f)
                verticalLineTo(15f)
                horizontalLineTo(17f)
                verticalLineTo(17f)
                close()
                moveTo(17f, 13f)
                horizontalLineTo(11f)
                verticalLineTo(11f)
                horizontalLineTo(17f)
                verticalLineTo(13f)
                close()
                moveTo(17f, 9f)
                horizontalLineTo(11f)
                verticalLineTo(7f)
                horizontalLineTo(17f)
                verticalLineTo(9f)
                close()
            }
        }.build()
    }

    val AccountsWallet: ImageVector by lazy {
        ImageVector.Builder(
            name = "AccountsWallet",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(21f, 7.28f)
                verticalLineTo(5f)
                curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
                horizontalLineTo(5f)
                curveTo(3.89f, 3f, 3f, 3.9f, 3f, 5f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.89f, 21f, 5f, 21f)
                horizontalLineTo(19f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                verticalLineTo(16.72f)
                curveTo(21.59f, 16.37f, 22f, 15.74f, 22f, 15f)
                verticalLineTo(9f)
                curveTo(22f, 8.26f, 21.59f, 7.63f, 21f, 7.28f)
                close()
                moveTo(20f, 9f)
                verticalLineTo(15f)
                horizontalLineTo(13f)
                verticalLineTo(9f)
                horizontalLineTo(20f)
                close()
                moveTo(5f, 19f)
                verticalLineTo(5f)
                horizontalLineTo(19f)
                verticalLineTo(7f)
                horizontalLineTo(13f)
                curveTo(11.9f, 7f, 11f, 7.9f, 11f, 9f)
                verticalLineTo(15f)
                curveTo(11f, 16.1f, 11.9f, 17f, 13f, 17f)
                horizontalLineTo(19f)
                verticalLineTo(19f)
                horizontalLineTo(5f)
                close()
                moveTo(16f, 13.5f)
                curveTo(15.17f, 13.5f, 14.5f, 12.83f, 14.5f, 12f)
                curveTo(14.5f, 11.17f, 15.17f, 10.5f, 16f, 10.5f)
                curveTo(16.83f, 10.5f, 17.5f, 11.17f, 17.5f, 12f)
                curveTo(17.5f, 12.83f, 16.83f, 13.5f, 16f, 13.5f)
                close()
            }
        }.build()
    }

    val BudgetsBars: ImageVector by lazy {
        ImageVector.Builder(
            name = "BudgetsBars",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                // Left medium bar
                moveTo(5f, 9f)
                horizontalLineTo(8f)
                curveTo(8.55f, 9f, 9f, 9.45f, 9f, 10f)
                verticalLineTo(19f)
                curveTo(9f, 19.55f, 8.55f, 20f, 8f, 20f)
                horizontalLineTo(5f)
                curveTo(4.45f, 20f, 4f, 19.55f, 4f, 19f)
                verticalLineTo(10f)
                curveTo(4f, 9.45f, 4.45f, 9f, 5f, 9f)
                close()
                // Center tall bar
                moveTo(10.5f, 4f)
                horizontalLineTo(13.5f)
                curveTo(14.05f, 4f, 14.5f, 4.45f, 14.5f, 5f)
                verticalLineTo(19f)
                curveTo(14.5f, 19.55f, 14.05f, 20f, 13.5f, 20f)
                horizontalLineTo(10.5f)
                curveTo(9.95f, 20f, 9.5f, 19.55f, 9.5f, 19f)
                verticalLineTo(5f)
                curveTo(9.5f, 4.45f, 9.95f, 4f, 10.5f, 4f)
                close()
                // Right short bar
                moveTo(16f, 13f)
                horizontalLineTo(19f)
                curveTo(19.55f, 13f, 20f, 13.45f, 20f, 14f)
                verticalLineTo(19f)
                curveTo(20f, 19.55f, 19.55f, 20f, 19f, 20f)
                horizontalLineTo(16f)
                curveTo(15.45f, 20f, 15f, 19.55f, 15f, 19f)
                verticalLineTo(14f)
                curveTo(15f, 13.45f, 15.45f, 13f, 16f, 13f)
                close()
            }
        }.build()
    }

    val MoreHoriz: ImageVector by lazy {
        ImageVector.Builder(
            name = "MoreHoriz",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(6f, 10f)
                curveTo(4.9f, 10f, 4f, 10.9f, 4f, 12f)
                curveTo(4f, 13.1f, 4.9f, 14f, 6f, 14f)
                curveTo(7.1f, 14f, 8f, 13.1f, 8f, 12f)
                curveTo(8f, 10.9f, 7.1f, 10f, 6f, 10f)
                close()
                moveTo(18f, 10f)
                curveTo(16.9f, 10f, 16f, 10.9f, 16f, 12f)
                curveTo(16f, 13.1f, 16.9f, 14f, 18f, 14f)
                curveTo(19.1f, 14f, 20f, 13.1f, 20f, 12f)
                curveTo(20f, 10.9f, 19.1f, 10f, 18f, 10f)
                close()
                moveTo(12f, 10f)
                curveTo(10.9f, 10f, 10f, 10.9f, 10f, 12f)
                curveTo(10f, 13.1f, 10.9f, 14f, 12f, 14f)
                curveTo(13.1f, 14f, 14f, 13.1f, 14f, 12f)
                curveTo(14f, 10.9f, 13.1f, 10f, 12f, 10f)
                close()
            }
        }.build()
    }

    val BankBuilding: ImageVector by lazy {
        ImageVector.Builder(
            name = "BankBuilding",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(4f, 10f)
                verticalLineTo(17f)
                horizontalLineTo(7f)
                verticalLineTo(10f)
                horizontalLineTo(4f)
                close()
                moveTo(10.5f, 10f)
                verticalLineTo(17f)
                horizontalLineTo(13.5f)
                verticalLineTo(10f)
                horizontalLineTo(10.5f)
                close()
                moveTo(2f, 22f)
                horizontalLineTo(22f)
                verticalLineTo(19f)
                horizontalLineTo(2f)
                verticalLineTo(22f)
                close()
                moveTo(17f, 10f)
                verticalLineTo(17f)
                horizontalLineTo(20f)
                verticalLineTo(10f)
                horizontalLineTo(17f)
                close()
                moveTo(12f, 1f)
                lineTo(2f, 6f)
                verticalLineTo(8f)
                horizontalLineTo(22f)
                verticalLineTo(6f)
                lineTo(12f, 1f)
                close()
            }
        }.build()
    }

    val CashBill: ImageVector by lazy {
        ImageVector.Builder(
            name = "CashBill",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(2f, 6f)
                horizontalLineTo(22f)
                verticalLineTo(18f)
                horizontalLineTo(2f)
                verticalLineTo(6f)
                close()
                moveTo(4f, 8f)
                verticalLineTo(16f)
                horizontalLineTo(20f)
                verticalLineTo(8f)
                horizontalLineTo(4f)
                close()
                moveTo(12f, 9f)
                curveTo(13.66f, 9f, 15f, 10.34f, 15f, 12f)
                curveTo(15f, 13.66f, 13.66f, 15f, 12f, 15f)
                curveTo(10.34f, 15f, 9f, 13.66f, 9f, 12f)
                curveTo(9f, 10.34f, 10.34f, 9f, 12f, 9f)
                close()
            }
        }.build()
    }

    val CreditCard: ImageVector by lazy {
        ImageVector.Builder(
            name = "CreditCard",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(20f, 4f)
                horizontalLineTo(4f)
                curveTo(2.89f, 4f, 2.01f, 4.89f, 2.01f, 6f)
                lineTo(2f, 18f)
                curveTo(2f, 19.11f, 2.89f, 20f, 4f, 20f)
                horizontalLineTo(20f)
                curveTo(21.11f, 20f, 22f, 19.11f, 22f, 18f)
                verticalLineTo(6f)
                curveTo(22f, 4.89f, 21.11f, 4f, 20f, 4f)
                close()
                moveTo(20f, 18f)
                horizontalLineTo(4f)
                verticalLineTo(12f)
                horizontalLineTo(20f)
                verticalLineTo(18f)
                close()
                moveTo(20f, 8f)
                horizontalLineTo(4f)
                verticalLineTo(6f)
                horizontalLineTo(20f)
                verticalLineTo(8f)
                close()
            }
        }.build()
    }

    val StarFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "StarFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 17.27f)
                lineTo(18.18f, 21f)
                lineTo(16.54f, 13.97f)
                lineTo(22f, 9.24f)
                lineTo(14.81f, 8.63f)
                lineTo(12f, 2f)
                lineTo(9.19f, 8.63f)
                lineTo(2f, 9.24f)
                lineTo(7.46f, 13.97f)
                lineTo(5.82f, 21f)
                close()
            }
        }.build()
    }

    val FilterLines: ImageVector by lazy {
        ImageVector.Builder(
            name = "FilterLines",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(3f, 6f)
                horizontalLineTo(21f)
                verticalLineTo(8f)
                horizontalLineTo(3f)
                verticalLineTo(6f)
                close()
                moveTo(6f, 11f)
                horizontalLineTo(18f)
                verticalLineTo(13f)
                horizontalLineTo(6f)
                verticalLineTo(11f)
                close()
                moveTo(10f, 16f)
                horizontalLineTo(14f)
                verticalLineTo(18f)
                horizontalLineTo(10f)
                verticalLineTo(16f)
                close()
            }
        }.build()
    }

    val SwapHoriz: ImageVector by lazy {
        ImageVector.Builder(
            name = "SwapHoriz",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(6.99f, 11f)
                lineTo(3f, 15f)
                lineTo(6.99f, 19f)
                verticalLineTo(16f)
                horizontalLineTo(14f)
                verticalLineTo(14f)
                horizontalLineTo(6.99f)
                verticalLineTo(11f)
                close()
                moveTo(21f, 9f)
                lineTo(17.01f, 5f)
                verticalLineTo(8f)
                horizontalLineTo(10f)
                verticalLineTo(10f)
                horizontalLineTo(17.01f)
                verticalLineTo(13f)
                lineTo(21f, 9f)
                close()
            }
        }.build()
    }

    val RefreshSync: ImageVector by lazy {
        ImageVector.Builder(
            name = "RefreshSync",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(17.65f, 6.35f)
                curveTo(16.2f, 4.9f, 14.21f, 4f, 12f, 4f)
                curveTo(7.58f, 4f, 4.01f, 7.58f, 4.01f, 12f)
                curveTo(4.01f, 16.42f, 7.58f, 20f, 12f, 20f)
                curveTo(15.73f, 20f, 18.84f, 17.45f, 19.73f, 14f)
                horizontalLineTo(17.65f)
                curveTo(16.83f, 16.33f, 14.61f, 18f, 12f, 18f)
                curveTo(8.69f, 18f, 6f, 15.31f, 6f, 12f)
                curveTo(6f, 8.69f, 8.69f, 6f, 12f, 6f)
                curveTo(13.66f, 6f, 15.14f, 6.69f, 16.22f, 7.78f)
                lineTo(13f, 11f)
                horizontalLineTo(20f)
                verticalLineTo(4f)
                lineTo(17.65f, 6.35f)
                close()
            }
        }.build()
    }

    val EditSquare: ImageVector by lazy {
        ImageVector.Builder(
            name = "EditSquare",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(19f, 19f)
                horizontalLineTo(5f)
                verticalLineTo(5f)
                horizontalLineTo(12f)
                verticalLineTo(3f)
                horizontalLineTo(5f)
                curveTo(3.89f, 3f, 3f, 3.9f, 3f, 5f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.89f, 21f, 5f, 21f)
                horizontalLineTo(19f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                verticalLineTo(12f)
                horizontalLineTo(19f)
                verticalLineTo(19f)
                close()
                moveTo(14f, 3f)
                verticalLineTo(5f)
                horizontalLineTo(17.59f)
                lineTo(7.76f, 14.83f)
                lineTo(9.17f, 16.24f)
                lineTo(19f, 6.41f)
                verticalLineTo(10f)
                horizontalLineTo(21f)
                verticalLineTo(3f)
                horizontalLineTo(14f)
                close()
            }
        }.build()
    }

    val Calculate: ImageVector by lazy {
        ImageVector.Builder(
            name = "Calculate",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(19f, 3f)
                horizontalLineTo(5f)
                curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
                verticalLineTo(19f)
                curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
                horizontalLineTo(19f)
                curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
                verticalLineTo(5f)
                curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
                close()
                moveTo(13.03f, 7.06f)
                lineTo(14.09f, 6f)
                lineTo(15.5f, 7.41f)
                lineTo(16.91f, 6f)
                lineTo(17.97f, 7.06f)
                lineTo(16.56f, 8.47f)
                lineTo(17.97f, 9.88f)
                lineTo(16.91f, 10.94f)
                lineTo(15.5f, 9.53f)
                lineTo(14.09f, 10.94f)
                lineTo(13.03f, 9.88f)
                lineTo(14.44f, 8.47f)
                lineTo(13.03f, 7.06f)
                close()
                moveTo(6.25f, 7.72f)
                horizontalLineTo(11.25f)
                verticalLineTo(9.22f)
                horizontalLineTo(6.25f)
                verticalLineTo(7.72f)
                close()
                moveTo(11.5f, 16f)
                horizontalLineTo(9.5f)
                verticalLineTo(18f)
                horizontalLineTo(8f)
                verticalLineTo(16f)
                horizontalLineTo(6f)
                verticalLineTo(14.5f)
                horizontalLineTo(8f)
                verticalLineTo(12.5f)
                horizontalLineTo(9.5f)
                verticalLineTo(14.5f)
                horizontalLineTo(11.5f)
                verticalLineTo(16f)
                close()
                moveTo(18f, 17.25f)
                horizontalLineTo(13f)
                verticalLineTo(15.75f)
                horizontalLineTo(18f)
                verticalLineTo(17.25f)
                close()
                moveTo(18f, 14.75f)
                horizontalLineTo(13f)
                verticalLineTo(13.25f)
                horizontalLineTo(18f)
                verticalLineTo(14.75f)
                close()
            }
        }.build()
    }

    fun resolveAccountIcon(iconKey: String?, type: AccountType): ImageVector {
        return when (iconKey?.lowercase()) {
            "bank", "bankbuilding" -> BankBuilding
            "cash", "cashbill" -> CashBill
            "credit", "creditcard" -> CreditCard
            "wallet", "walletmoney" -> AccountsWallet
            "savings", "coinpiggy" -> CategoryIconCatalog.CoinPiggy
            null, "" -> when (type) {
                AccountType.BANK -> BankBuilding
                AccountType.CASH -> CashBill
                AccountType.SAVINGS -> CreditCard
                AccountType.WALLET -> AccountsWallet
                AccountType.CREDIT -> CreditCard
            }
            else -> CategoryIconCatalog.resolveIcon(iconKey)
        }
    }

    val SplitTransaction: ImageVector by lazy {
        ImageVector.Builder(
            name = "SplitTransaction",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(17.63f, 5.84f)
                curveTo(17.27f, 5.33f, 16.67f, 5f, 16f, 5f)
                lineTo(5f, 5.01f)
                curveTo(3.9f, 5.01f, 3f, 5.9f, 3f, 7f)
                verticalLineTo(17f)
                curveTo(3f, 18.1f, 3.9f, 18.99f, 5f, 18.99f)
                lineTo(16f, 19f)
                curveTo(16.67f, 19f, 17.27f, 18.67f, 17.63f, 18.16f)
                lineTo(22f, 12f)
                lineTo(17.63f, 5.84f)
                close()
                moveTo(16f, 17f)
                horizontalLineTo(5f)
                verticalLineTo(7f)
                horizontalLineTo(16f)
                lineTo(19.55f, 12f)
                lineTo(16f, 17f)
                close()
            }
        }.build()
    }

    val BackspaceKey: ImageVector by lazy {
        ImageVector.Builder(
            name = "BackspaceKey",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(22f, 3f)
                horizontalLineTo(7f)
                curveTo(6.31f, 3f, 5.77f, 3.35f, 5.41f, 3.88f)
                lineTo(0f, 12f)
                lineTo(5.41f, 20.11f)
                curveTo(5.77f, 20.64f, 6.31f, 21f, 7f, 21f)
                horizontalLineTo(22f)
                curveTo(23.1f, 21f, 24f, 20.1f, 24f, 19f)
                verticalLineTo(5f)
                curveTo(24f, 3.9f, 23.1f, 3f, 22f, 3f)
                close()
                moveTo(22f, 19f)
                horizontalLineTo(7.07f)
                lineTo(2.4f, 12f)
                lineTo(7.06f, 5f)
                horizontalLineTo(22f)
                verticalLineTo(19f)
                close()
                moveTo(10.41f, 17f)
                lineTo(14f, 13.41f)
                lineTo(17.59f, 17f)
                lineTo(19f, 15.59f)
                lineTo(15.41f, 12f)
                lineTo(19f, 8.41f)
                lineTo(17.59f, 7f)
                lineTo(14f, 10.59f)
                lineTo(10.41f, 7f)
                lineTo(9f, 8.41f)
                lineTo(12.59f, 12f)
                lineTo(9f, 15.59f)
                lineTo(10.41f, 17f)
                close()
            }
        }.build()
    }

    val CameraOutline: ImageVector by lazy {
        ImageVector.Builder(
            name = "CameraOutline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(20f, 5f)
                horizontalLineTo(16.83f)
                lineTo(15f, 3f)
                horizontalLineTo(9f)
                lineTo(7.17f, 5f)
                horizontalLineTo(4f)
                curveTo(2.9f, 5f, 2f, 5.9f, 2f, 7f)
                verticalLineTo(19f)
                curveTo(2f, 20.1f, 2.9f, 21f, 4f, 21f)
                horizontalLineTo(20f)
                curveTo(21.1f, 21f, 22f, 20.1f, 22f, 19f)
                verticalLineTo(7f)
                curveTo(22f, 5.9f, 21.1f, 5f, 20f, 5f)
                close()
                moveTo(20f, 19f)
                horizontalLineTo(4f)
                verticalLineTo(7f)
                horizontalLineTo(8.05f)
                lineTo(9.88f, 5f)
                horizontalLineTo(14.12f)
                lineTo(15.95f, 7f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                close()
                moveTo(12f, 8f)
                curveTo(9.24f, 8f, 7f, 10.24f, 7f, 13f)
                curveTo(7f, 15.76f, 9.24f, 18f, 12f, 18f)
                curveTo(14.76f, 18f, 17f, 15.76f, 17f, 13f)
                curveTo(17f, 10.24f, 14.76f, 8f, 12f, 8f)
                close()
                moveTo(12f, 16f)
                curveTo(10.35f, 16f, 9f, 14.65f, 9f, 13f)
                curveTo(9f, 11.35f, 10.35f, 10f, 12f, 10f)
                curveTo(13.65f, 10f, 15f, 11.35f, 15f, 13f)
                curveTo(15f, 14.65f, 13.65f, 16f, 12f, 16f)
                close()
            }
        }.build()
    }

    val SearchMagnifier: ImageVector by lazy {
        ImageVector.Builder(
            name = "SearchMagnifier",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round
            ) {
                // Circle center (11, 11), radius 6.5
                moveTo(17.5f, 11f)
                arcTo(6.5f, 6.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 4.5f, 11f)
                arcTo(6.5f, 6.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 17.5f, 11f)
                // Handle
                moveTo(15.7f, 15.7f)
                lineTo(20.5f, 20.5f)
            }
        }.build()
    }
}

