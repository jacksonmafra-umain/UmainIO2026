package com.umain.io2026.ui.mobilecode

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skydoves.compose.stability.runtime.TraceRecomposition
import com.umain.io2026.data.UserRepository
import com.umain.io2026.platform.ShareCenter
import com.umain.io2026.ui.common.SecondaryButton
import com.umain.io2026.ui.theme.UmainColors
import com.umain.io2026.ui.theme.UmainDimens
import com.umain.io2026.ui.theme.UmainIO2026Theme
import kotlin.math.absoluteValue

/**
 * Mobile Code tab — stateful entry point.
 *
 * Renders a faux QR code derived from the signed-in user's id. The matrix is
 * deterministic per user so the same user always sees the same pattern.
 * A thin gold highlight animates over the surface as a "still alive" hint.
 *
 * Swap [generateMatrix] for a real QR library (e.g. ZXing) without touching
 * the rest of the screen.
 */
@Composable
@TraceRecomposition(tag = "MobileCodeScreen")
fun MobileCodeScreen(
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
) {
    val user by UserRepository.currentUser.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val identifier = user?.id ?: "guest"
    MobileCodeScreenContent(
        identifier = identifier,
        modifier = modifier,
        onShare = { ShareCenter.shareMobileCode(context, identifier) },
        header = header,
    )
}

/**
 * Stateless body of the mobile-code tab.
 *
 * Title bar (via [header]) + QR canvas + share button all live inside a
 * single `Column.verticalScroll` so the yellow header scrolls off in
 * landscape and the share button stays reachable below the QR.
 */
@Composable
fun MobileCodeScreenContent(
    identifier: String,
    modifier: Modifier = Modifier,
    onShare: () -> Unit = {},
    header: @Composable () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(UmainColors.SurfaceBottomLayer)
            .verticalScroll(rememberScrollState()),
    ) {
        header()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = UmainDimens.RadiusXl, topEnd = UmainDimens.RadiusXl))
                .background(UmainColors.SurfaceMainLayer)
                .padding(UmainDimens.M),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UmainDimens.M),
        ) {
            Spacer(modifier = Modifier.height(UmainDimens.L))
            Text(
                text = "Scan in restaurant",
                style = MaterialTheme.typography.headlineLarge,
                color = UmainColors.TextHighEmphasis,
            )
            Text(
                text = "Show this code at the counter or kiosk to earn points on your order.",
                style = MaterialTheme.typography.bodyLarge,
                color = UmainColors.TextMediumEmphasis,
            )
            QrLikeCanvas(identifier = identifier)
            Text(
                text = "ID #${identifier.hashCode().absoluteValue}",
                style = MaterialTheme.typography.titleMedium,
                color = UmainColors.TextMediumEmphasis,
            )
            SecondaryButton(label = "Share my code", onClick = onShare)
            Spacer(modifier = Modifier.height(UmainDimens.L))
        }
    }
}

@Composable
private fun QrLikeCanvas(identifier: String) {
    val matrix = remember(identifier) { generateMatrix(identifier) }
    val transition = rememberInfiniteTransition(label = "qr-highlight")
    val scanY by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "qr-scan-y",
    )

    Box(
        modifier = Modifier
            .size(280.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .padding(16.dp),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .aspectRatio(1f),
        ) {
            val cellSize = size.width / matrix.size
            for (row in matrix.indices) {
                for (col in matrix[row].indices) {
                    if (matrix[row][col]) {
                        drawRect(
                            color = UmainColors.TextConstantDark,
                            topLeft = Offset(col * cellSize, row * cellSize),
                            size = Size(cellSize, cellSize),
                        )
                    }
                }
            }
            drawRect(
                color = UmainColors.Gold400.copy(alpha = 0.35f),
                topLeft = Offset(0f, size.height * scanY - cellSize),
                size = Size(size.width, cellSize * 2),
            )
        }
    }
}

/**
 * Builds a 25×25 deterministic boolean grid from [seed]. Not a real QR code —
 * just enough visual noise to be recognisable as one.
 */
private fun generateMatrix(seed: String): Array<BooleanArray> {
    val size = 25
    val random = java.util.Random(seed.hashCode().toLong())
    val matrix = Array(size) { BooleanArray(size) { random.nextBoolean() } }
    listOf(0 to 0, 0 to size - 7, size - 7 to 0).forEach { (row, col) ->
        for (r in row until row + 7) {
            for (c in col until col + 7) {
                matrix[r][c] = r == row || r == row + 6 ||
                    c == col || c == col + 6 ||
                    (r in row + 2..row + 4 && c in col + 2..col + 4)
            }
        }
    }
    return matrix
}

@Preview(name = "Mobile code — signed in", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun MobileCodeScreenContentPreview() {
    UmainIO2026Theme {
        MobileCodeScreenContent(identifier = "jackson@umain.com")
    }
}
