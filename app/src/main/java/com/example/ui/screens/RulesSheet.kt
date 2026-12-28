package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.CardValue
import com.example.game.JungoCard
import com.example.ui.cards.JungoCardFace
import com.example.ui.theme.ForestInk
import com.example.ui.theme.JungoCoral
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentWarm
import com.example.ui.theme.SageOlive
import com.example.ui.theme.SageOliveDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesSheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ParchmentCream,
        contentColor = ForestInk
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.rules_sheet_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ForestInk
                    )
                    Text(
                        text = "72 cards · 2–5 players · First to empty hand wins",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SageOliveDark
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_rules_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.close_label),
                        tint = ForestInk
                    )
                }
            }

            // Golden Rule callout box (matching the red-framed box on PDF page 1)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = JungoCoral.copy(alpha = 0.12f),
                border = BorderStroke(1.5.dp, JungoCoral.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = JungoCoral,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "IMPORTANT: You can NEVER rearrange the cards in your hand! Only new cards you draw or take can be placed anywhere you choose.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = ForestInk
                    )
                }
            }

            // Turn Summary Step 1 & 2
            RuleSectionCard(
                badge = "1",
                title = "Start of Turn",
                body = "If the cards on the table were played by you on your last turn (no one beat them), they are discarded automatically and you lead fresh!"
            )

            RuleSectionCard(
                badge = "A",
                title = "Play One or More Cards",
                body = "Play adjacent cards of the SAME number from your hand that beat the table combo:\n• Same number of cards with a HIGHER value (two 7s beat two 4s), OR\n• MORE cards of any value (three 1s beat two 4s).\n\nThen take ALL beaten cards and either drag them into ANY slots in your hand (even separated!) or discard them all."
            )

            // Visual beating example using real mini Jungo cards!
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ParchmentWarm,
                border = BorderStroke(1.dp, SageOlive.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) {
                            JungoCardFace(JungoCard(1, CardValue.Single(4)), compactCornerText = true, modifier = Modifier.width(42.dp))
                            JungoCardFace(JungoCard(2, CardValue.Single(4)), compactCornerText = true, modifier = Modifier.width(42.dp))
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Table: 2× 4s", style = MaterialTheme.typography.labelSmall, color = ForestInk)
                    }
                    Text("◄", style = MaterialTheme.typography.titleMedium, color = SageOliveDark)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) {
                            JungoCardFace(JungoCard(3, CardValue.Single(7)), compactCornerText = true, modifier = Modifier.width(42.dp))
                            JungoCardFace(JungoCard(4, CardValue.Single(7)), compactCornerText = true, modifier = Modifier.width(42.dp))
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Higher: 2× 7s", style = MaterialTheme.typography.labelSmall, color = ForestInk)
                    }
                    Text("or", style = MaterialTheme.typography.labelSmall, color = SageOliveDark)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(horizontalArrangement = Arrangement.spacedBy((-18).dp)) {
                            JungoCardFace(JungoCard(5, CardValue.Single(1)), compactCornerText = true, modifier = Modifier.width(42.dp))
                            JungoCardFace(JungoCard(6, CardValue.Single(1)), compactCornerText = true, modifier = Modifier.width(42.dp))
                            JungoCardFace(JungoCard(7, CardValue.Single(1)), compactCornerText = true, modifier = Modifier.width(42.dp))
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("More: 3× 1s", style = MaterialTheme.typography.labelSmall, color = ForestInk)
                    }
                }
            }

            RuleSectionCard(
                badge = "B",
                title = "Go to the Jungo (Draw 1 Card)",
                body = "Tap or drag from the Jungo draw pile, flip the top card, and either:\n• Drag it into ANY slot in your hand,\n• Discard it into the discard pile, OR\n• Call \"JUNGO!\" and play it immediately — alone if stronger, or combined with adjacent matching cards from your hand!"
            )

            // Double Cards Visual Guide
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ParchmentWarm,
                border = BorderStroke(1.dp, SageOlive.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    JungoCardFace(
                        card = JungoCard(8, CardValue.Double(3, 4)),
                        compactCornerText = true,
                        modifier = Modifier.width(52.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Double Cards (1/2, 3/4, 5/6, 7/8)",
                            style = MaterialTheme.typography.titleMedium,
                            color = ForestInk
                        )
                        Text(
                            text = "Can count as EITHER number whenever played. If played alone, you announce its value. Taking a Double card into your hand lets it be either number again later!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ForestInk.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            HorizontalDivider(color = SageOlive.copy(alpha = 0.4f))

            Text(
                text = "Gestures Tip: Drag a valid combo upward onto the table to slap it down, and drag drawn or beaten cards right over your hand to watch neighboring cards part open into an exact slot!",
                style = MaterialTheme.typography.bodyMedium,
                color = SageOliveDark
            )
        }
    }
}

@Composable
private fun RuleSectionCard(
    badge: String,
    title: String,
    body: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ParchmentWarm.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, SageOlive.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(SageOliveDark, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelLarge,
                    color = ParchmentCream
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = ForestInk
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ForestInk.copy(alpha = 0.86f)
                )
            }
        }
    }
}
