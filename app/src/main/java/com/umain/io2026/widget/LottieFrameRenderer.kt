package com.umain.io2026.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.annotation.RawRes
import androidx.core.graphics.createBitmap
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable

/**
 * Renders a Lottie animation to a static [Bitmap] frame.
 *
 * Glance widgets are translated into `RemoteViews` and can only host
 * the system view types declared in
 * `RemoteViews.RemoteView` — custom views like
 * `com.airbnb.lottie.LottieAnimationView` or LottieFiles'
 * `DotLottieAnimation` are not allowed there. To still surface the
 * `.lottie` artwork on the widget we draw it offline through
 * [LottieDrawable] at a specific progress fraction, hand the resulting
 * `Bitmap` to `androidx.glance.ImageProvider` and let the host paint it
 * inside an `Image` cell.
 *
 * Each time the order stage advances, [HomeScreen] both writes
 * `OrderTrackingRepository.currentStage` and asks the widget to
 * refresh — `provideGlance` then runs this helper at the matching
 * progress and the new frame paints over the previous one.
 */
internal object LottieFrameRenderer {

    /**
     * Loads the Lottie animation from the supplied [rawRes] and renders
     * a single frame at [progress] (0..1) into an `ARGB_8888` Bitmap of
     * `sizePx × sizePx`. Returns `null` if the asset cannot be parsed —
     * the caller is expected to fall back to a vector drawable.
     */
    fun render(
        context: Context,
        @RawRes rawRes: Int,
        progress: Float,
        sizePx: Int,
    ): Bitmap? {
        val composition = LottieCompositionFactory.fromRawResSync(context, rawRes).value
            ?: return null
        return render(composition, progress.coerceIn(0f, 1f), sizePx)
    }

    /**
     * Renders [composition] at [progress] (0..1) into a `sizePx × sizePx`
     * Bitmap. Exposed so callers that already hold a [LottieComposition]
     * (e.g. caching it across frames) don't re-parse the file every time.
     */
    fun render(
        composition: LottieComposition,
        progress: Float,
        sizePx: Int,
    ): Bitmap {
        val drawable = LottieDrawable().apply {
            this.composition = composition
            this.progress = progress.coerceIn(0f, 1f)
            setBounds(0, 0, sizePx, sizePx)
        }
        val bitmap = createBitmap(sizePx, sizePx)
        drawable.draw(Canvas(bitmap))
        return bitmap
    }
}
