package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.WithdrawalStatus
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.IndigoPrimaryDark
import com.example.ui.theme.LocalQuizFeedbackColors
import com.example.ui.viewmodel.QuestionTubeUiState
import java.util.Locale

@Composable
fun EarningsScreen(
    state: QuestionTubeUiState,
    onUpiInputChange: (String) -> Unit,
    onSubmitWithdrawal: () -> Unit,
    onNavigateCreate: () -> Unit,
    onNavigateHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = state.earningsSummary
    val feedbackColors = LocalQuizFeedbackColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text(
                text = stringResource(R.string.earnings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.earnings_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Gradient Earnings Hero
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(
                    Brush.linearGradient(
                        colors = listOf(IndigoPrimary, IndigoPrimaryDark),
                    ),
                )
                .padding(22.dp),
        ) {
            Column {
                Text(
                    text = "AVAILABLE BALANCE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFE5E2FF),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = String.format(Locale.US, "₹%.2f", summary.totalInr),
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    modifier = Modifier.testTag("earnings_total_amount"),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${summary.totalAnswersOnMyQuestions} creator answers · ${summary.myCorrectAnswers} correct solves",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE5E2FF),
                )
                if (summary.pendingWithdrawalInr > 0.0 || summary.totalPaidOutInr > 0.0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format(
                            Locale.US,
                            "Lifetime: ₹%.2f · Pending: ₹%.2f · Paid: ₹%.2f",
                            summary.grossEarnedInr,
                            summary.pendingWithdrawalInr,
                            summary.totalPaidOutInr,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD5D0FF),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { summary.progressToMinimum },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = String.format(
                        Locale.US,
                        "Balance: ₹%.2f / ₹%.0f minimum",
                        summary.totalInr,
                        summary.minimumWithdrawInr,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFE5E2FF),
                )
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { summary.followersProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Followers: ${summary.followersCount} / ${summary.minimumFollowers} required to withdraw",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFE5E2FF),
                )
            }
        }

        // Manual Withdrawal Request Card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Withdraw via UPI",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Eligibility: minimum ₹200.00 balance and at least 50 followers. Payouts are sent manually via UPI and reset your available balance to ₹0.00.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EligibilityChip(
                        label = if (summary.hasMinimumBalance) "✓ ₹200+ Balance" else "Balance ₹${summary.totalInr.toInt()}/200",
                        met = summary.hasMinimumBalance,
                        modifier = Modifier.weight(1f),
                    )
                    EligibilityChip(
                        label = if (summary.hasMinimumFollowers) "✓ 50+ Followers" else "Followers ${summary.followersCount}/50",
                        met = summary.hasMinimumFollowers,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = state.upiInput,
                    onValueChange = onUpiInputChange,
                    label = { Text("Your UPI ID") },
                    placeholder = { Text("e.g. name@oksbi or 9876543210@ybl") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdrawal_upi_input"),
                )

                if (!state.withdrawalError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = state.withdrawalError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onSubmitWithdrawal,
                    enabled = summary.canRequestWithdrawal && !state.isSubmittingWithdrawal && state.upiInput.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("withdrawal_submit_button"),
                ) {
                    if (state.isSubmittingWithdrawal) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Submitting Request...")
                    } else if (summary.canRequestWithdrawal) {
                        Text(String.format(Locale.US, "Request Payout (₹%.2f)", summary.totalInr))
                    } else if (!summary.hasMinimumBalance && !summary.hasMinimumFollowers) {
                        Text("Need ₹200 Balance & 50 Followers")
                    } else if (!summary.hasMinimumFollowers) {
                        Text("Need ${summary.minimumFollowers} Followers (${summary.followersCount}/${summary.minimumFollowers})")
                    } else {
                        Text(String.format(Locale.US, "Minimum ₹%.0f Needed to Withdraw", summary.minimumWithdrawInr))
                    }
                }
            }
        }

        // Payout Requests History
        if (state.withdrawalRequests.isNotEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Payout history",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    state.withdrawalRequests.forEachIndexed { index, req ->
                        if (index > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                        val (badgeText, badgeBg, badgeFg) = when (req.status) {
                            WithdrawalStatus.PAID -> Triple(
                                "Paid",
                                feedbackColors.correctContainer,
                                feedbackColors.correctAccent,
                            )
                            WithdrawalStatus.REJECTED -> Triple(
                                "Rejected",
                                feedbackColors.wrongContainer,
                                feedbackColors.wrongAccent,
                            )
                            WithdrawalStatus.PENDING -> Triple(
                                "Pending",
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = String.format(Locale.US, "₹%.2f → %s", req.amountInr, req.upiId),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = buildString {
                                        append(req.timeAgo)
                                        if (!req.adminNote.isNullOrBlank()) {
                                            append(" · ${req.adminNote}")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = badgeBg,
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = badgeFg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Personal Earnings Breakdown
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Activity breakdown",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(12.dp))
                BreakdownRow(
                    label = "Creator rewards (₹0.50 / community answer)",
                    value = String.format(Locale.US, "₹%.2f", summary.creatorShareInr),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                BreakdownRow(
                    label = "Solver rewards (₹0.25 / correct answer)",
                    value = String.format(Locale.US, "₹%.2f", summary.solverShareInr),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                BreakdownRow(
                    label = "Total paid out",
                    value = String.format(Locale.US, "₹%.2f", summary.totalPaidOutInr),
                )
            }
        }

        // Revenue Sharing Model
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Revenue sharing model",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(12.dp))
                BreakdownRow(label = "Question creator", value = "50%")
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                BreakdownRow(label = "QuestionTube platform", value = "25%")
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                BreakdownRow(label = "Answering user", value = "25%")
            }
        }

        // Action Card
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Grow your earnings",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Publish engaging quizzes for the community or answer daily questions accurately.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onNavigateCreate,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("earnings_create_button"),
                    ) {
                        Text("Create Quiz")
                    }
                    OutlinedButton(
                        onClick = onNavigateHome,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("earnings_answer_button"),
                    ) {
                        Text("Answer Quizzes")
                    }
                }
            }
        }
    }
}

@Composable
private fun EligibilityChip(
    label: String,
    met: Boolean,
    modifier: Modifier = Modifier,
) {
    val feedbackColors = LocalQuizFeedbackColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (met) feedbackColors.correctContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (met) feedbackColors.correctAccent.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline,
        ),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (met) feedbackColors.correctAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun BreakdownRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
