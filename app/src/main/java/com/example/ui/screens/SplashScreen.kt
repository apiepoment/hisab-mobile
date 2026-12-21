package com.example.ui.screens

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.theme.BrandBurgundy
import com.example.ui.theme.BrandBurgundyDeep
import com.example.ui.theme.BrandSand
import kotlinx.coroutines.delay

/**
 * Full-screen opening loading screen playing the user's attached 9:16 video
 * (`R.raw.hisab_opening_loading`) with CENTER_CROP scaling, Burgundy logo fallback,
 * safety timeout, and an accessible Skip action.
 */
@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentOnFinished by rememberUpdatedState(onFinished)
    var hasFinished by remember { mutableStateOf(false) }
    var videoReady by remember { mutableStateOf(false) }
    var videoFailed by remember { mutableStateOf(false) }

    val finishOnce: () -> Unit = remember {
        {
            if (!hasFinished) {
                hasFinished = true
                currentOnFinished()
            }
        }
    }

    // Safety fallback timeout (video is 10s; shorter fallback if codec fails)
    LaunchedEffect(videoFailed) {
        if (videoFailed) {
            delay(2200L)
            finishOnce()
        } else {
            delay(11500L)
            finishOnce()
        }
    }

    val mediaPlayerRef = remember { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            try {
                mediaPlayerRef.value?.release()
            } catch (_: Exception) {
            }
            mediaPlayerRef.value = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF220508), BrandBurgundyDeep, BrandBurgundy),
                ),
            ),
    ) {
        // Fallback brand splash visible while video prepares or if device lacks decoder
        if (!videoReady || videoFailed) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 36.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hisab_logo_full),
                    contentDescription = stringResource(R.string.cd_hisab_logo),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                )
                Spacer(modifier = Modifier.height(24.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(3.dp),
                    color = BrandSand,
                    trackColor = BrandSand.copy(alpha = 0.25f),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Menyiapkan mesin hisab...",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandSand.copy(alpha = 0.9f),
                )
            }
        }

        // Full-bleed H.264 9:16 video player via TextureView + MediaPlayer
        if (!videoFailed) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    TextureView(ctx).apply {
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                                try {
                                    val mp = MediaPlayer()
                                    mediaPlayerRef.value = mp
                                    val uri = Uri.parse("android.resource://${ctx.packageName}/${R.raw.hisab_opening_loading}")
                                    mp.setDataSource(ctx, uri)
                                    mp.setSurface(Surface(st))
                                    mp.isLooping = false
                                    mp.setVolume(1f, 1f)
                                    mp.setOnVideoSizeChangedListener { _, vw, vh ->
                                        if (vw > 0 && vh > 0 && width > 0 && height > 0) {
                                            applyCenterCropMatrix(this@apply, vw, vh, width, height)
                                        }
                                    }
                                    mp.setOnPreparedListener { player ->
                                        videoReady = true
                                        player.start()
                                    }
                                    mp.setOnCompletionListener {
                                        finishOnce()
                                    }
                                    mp.setOnErrorListener { _, _, _ ->
                                        videoFailed = true
                                        true
                                    }
                                    mp.prepareAsync()
                                } catch (_: Exception) {
                                    videoFailed = true
                                }
                            }

                            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                                val mp = mediaPlayerRef.value ?: return
                                val vw = mp.videoWidth
                                val vh = mp.videoHeight
                                if (vw > 0 && vh > 0 && width > 0 && height > 0) {
                                    applyCenterCropMatrix(this@apply, vw, vh, width, height)
                                }
                            }

                            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                try {
                                    mediaPlayerRef.value?.release()
                                } catch (_: Exception) {
                                }
                                mediaPlayerRef.value = null
                                return true
                            }

                            override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                        }
                    }
                },
            )
        }

        // Subtle Skip button inside safe drawing area (min 48dp touch target)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.TopEnd,
        ) {
            Surface(
                onClick = finishOnce,
                modifier = Modifier.testTag("splash_skip_button"),
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
            ) {
                Text(
                    text = "Lewati",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                )
            }
        }
    }
}

private fun applyCenterCropMatrix(
    textureView: TextureView,
    videoWidth: Int,
    videoHeight: Int,
    viewWidth: Int,
    viewHeight: Int,
) {
    val viewRatio = viewWidth.toFloat() / viewHeight.toFloat()
    val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
    val scaleX: Float
    val scaleY: Float
    if (videoRatio > viewRatio) {
        scaleX = videoRatio / viewRatio
        scaleY = 1f
    } else {
        scaleX = 1f
        scaleY = viewRatio / videoRatio
    }
    val matrix = Matrix()
    matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
    textureView.setTransform(matrix)
}
