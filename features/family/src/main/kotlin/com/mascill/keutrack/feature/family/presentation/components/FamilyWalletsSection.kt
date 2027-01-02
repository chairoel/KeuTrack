package com.mascill.keutrack.feature.family.presentation.components

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mascill.keutrack.core.designsystem.component.KeuTrackButton
import com.mascill.keutrack.core.designsystem.component.KeuTrackCard
import com.mascill.keutrack.core.designsystem.model.KeuTrackButtonStyle
import com.mascill.keutrack.core.designsystem.theme.KeuTrackTheme
import com.mascill.keutrack.feature.family.presentation.model.FamilyWalletRowUi

private const val FAMILY_WALLETS_TITLE = "Dompet keluarga"
private const val FAMILY_WALLETS_ADD = "Tambah wallet"
private const val FAMILY_WALLETS_EMPTY =
    "Belum ada wallet keluarga. Tambah wallet untuk mulai mencatat bersama."

@Composable
fun FamilyWalletsSection(
    wallets: List<FamilyWalletRowUi>,
    onWalletClick: (String) -> Unit,
    onAddWalletClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val typography = KeuTrackTheme.typography
    val textColors = KeuTrackTheme.textColors

    KeuTrackCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = FAMILY_WALLETS_TITLE,
                style = typography.headingBold20,
                color = textColors.title,
            )
            if (wallets.isEmpty()) {
                Text(
                    text = FAMILY_WALLETS_EMPTY,
                    style = typography.bodyRegular14,
                    color = textColors.body,
                )
            } else {
                wallets.forEach { wallet ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { onWalletClick(wallet.id) }
                                .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                        ) {
                            Text(
                                text = wallet.name,
                                style = typography.bodyBold16,
                                color = textColors.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (wallet.storageLocation.isNotBlank()) {
                                Text(
                                    text = wallet.storageLocation,
                                    style = typography.bodyRegular12,
                                    color = textColors.body,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Text(
                            text = wallet.balanceLabel,
                            style = typography.bodyRegular14,
                            color = textColors.body,
                        )
                    }
                }
            }
            KeuTrackButton(
                text = FAMILY_WALLETS_ADD,
                onClick = onAddWalletClick,
                style = KeuTrackButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(showBackground = true, name = "Family wallets")
@Composable
private fun FamilyWalletsSectionPreview() {
    KeuTrackTheme(darkTheme = false) {
        FamilyWalletsSection(
            wallets =
                listOf(
                    FamilyWalletRowUi("w-1", "Rumah", "Rp 2.100.000", "BCA"),
                    FamilyWalletRowUi("w-2", "Anak", "Rp 1.080.000", "Tunai"),
                ),
            onWalletClick = {},
            onAddWalletClick = {},
        )
    }
}

@Preview(
    name = "Family wallets — Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun FamilyWalletsSectionDarkPreview() {
    KeuTrackTheme(darkTheme = true) {
        FamilyWalletsSection(
            wallets = emptyList(),
            onWalletClick = {},
            onAddWalletClick = {},
        )
    }
}
