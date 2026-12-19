package com.lincyapps.studioledger.ui.bills

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.lincyapps.studioledger.data.Bill
import com.lincyapps.studioledger.data.BillStatus
import com.lincyapps.studioledger.data.BillType
import com.lincyapps.studioledger.data.PayMethod
import com.lincyapps.studioledger.domain.BillTotals
import com.lincyapps.studioledger.domain.Money
import com.lincyapps.studioledger.domain.PayStatus
import com.lincyapps.studioledger.ui.theme.Accent
import com.lincyapps.studioledger.ui.theme.Accents
import com.lincyapps.studioledger.ui.theme.Gradients
import com.lincyapps.studioledger.ui.theme.Studio
import com.lincyapps.studioledger.ui.theme.fg

/*
 * Shared bits for the bills screens (v2 "Wedding night"). Tokens only: no raw hex, no hard-coded sp.
 */

/** White 18 dp card on Paper, no border. */
@Composable
internal fun Modifier.studioCard(): Modifier =
    this.fillMaxWidth().clip(RoundedCornerShape(Studio.radius.card)).background(Studio.colors.card)

/** Big hero figure in Gloock that shrinks instead of clipping (200% font scale, 320 dp). */
@Composable
internal fun HeroFigure(text: String, modifier: Modifier = Modifier, color: Color = Gradients.onHero, style: TextStyle = Studio.type.figureHero) {
    BasicText(
        text,
        modifier = modifier,
        style = style.copy(color = color),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = Studio.type.moneyS.fontSize, maxFontSize = style.fontSize),
    )
}

/** Small figure + label pair used inside hero cards. */
@Composable
internal fun HeroMini(label: String, paise: Long, modifier: Modifier = Modifier) {
    Column(modifier) {
        HeroFigure(Money.format(paise), style = Studio.type.figureM)
        Text(label, style = MaterialTheme.typography.bodySmall, color = Gradients.onHeroSoft)
    }
}

/** Gloock section title with optional meta and trailing slot. */
@Composable
internal fun BillSectionTitle(title: String, modifier: Modifier = Modifier, meta: String? = null, trailing: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(top = Studio.space.xs), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        if (meta != null) {
            Spacer(Modifier.width(Studio.space.xs))
            Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f, fill = false))
        }
        Spacer(Modifier.weight(1f))
        trailing()
    }
}

/** Status label + colour for a bill, from theme tokens (works in dark mode). */
@Composable
internal fun billStatus(b: Bill, t: BillTotals?, today: Long): Pair<String, Color> {
    val c = Studio.colors
    return when (b.status) {
        BillStatus.DRAFT -> "Draft" to c.muted
        BillStatus.VOID -> "Void" to c.muted
        BillStatus.CONVERTED -> "Converted" to Accents.plum.fg()
        BillStatus.ISSUED -> if (b.type == BillType.QUOTATION) {
            if (b.dueDate != null && b.dueDate < today) "Expired" to c.partial else "Sent" to c.info
        } else when (t?.payStatus ?: PayStatus.UNPAID) {
            PayStatus.PAID -> "Paid" to c.paid
            PayStatus.PARTIAL -> "Part paid" to c.partial
            PayStatus.UNPAID -> "Unpaid" to c.owed
            PayStatus.OVERPAID -> "Overpaid" to c.info
        }
    }
}

/** Colour + icon for each payment method (UPI peacock, Cash mehendi, Card plum, Bank haldi). */
internal fun payMethodAccent(m: PayMethod): Accent = when (m) {
    PayMethod.UPI -> Accents.peacock
    PayMethod.CASH -> Accents.mehendi
    PayMethod.CARD -> Accents.plum
    PayMethod.BANK_TRANSFER -> Accents.haldi
    PayMethod.OTHER -> Accents.slate
}

internal fun payMethodIcon(m: PayMethod): ImageVector = when (m) {
    PayMethod.UPI -> Icons.Outlined.QrCode2
    PayMethod.CASH -> Icons.Outlined.Payments
    PayMethod.CARD -> Icons.Outlined.CreditCard
    PayMethod.BANK_TRANSFER -> Icons.Outlined.AccountBalance
    PayMethod.OTHER -> Icons.Outlined.MoreHoriz
}

internal fun plural(n: Int, one: String, many: String = one + "s") = "$n " + if (n == 1) one else many
