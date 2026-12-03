package com.serveasy.ops.ui.catalogue

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.serveasy.ops.catalogue.CatalogueBridge
import io.flutter.embedding.android.FlutterActivity

/**
 * Compose destination that launches the cached Flutter engine as a full-screen
 * [FlutterActivity] and immediately pops itself so the back stack stays clean.
 *
 * The engine is pre-warmed in [com.serveasy.ops.ServeEasyApp.onCreate] so the
 * Flutter UI appears with no cold-start delay.
 */
@Composable
fun FlutterCatalogueScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        context.startActivity(
            FlutterActivity
                .withCachedEngine(CatalogueBridge.ENGINE_ID)
                .build(context),
        )
        onBack()
    }
}
