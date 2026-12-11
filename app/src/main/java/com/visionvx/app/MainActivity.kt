package com.visionvx.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.visionvx.app.data.VxStore
import com.visionvx.app.ui.AppRoot
import com.visionvx.app.ui.theme.VisionVxTheme

class MainActivity : AppCompatActivity() {

    /** A screen requested by the floating overlay, e.g. "sensitivity". */
    private var incomingRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        incomingRoute = intent?.getStringExtra(EXTRA_ROUTE)
        setContent {
            val store = remember { VxStore(applicationContext) }
            VisionVxTheme(charcoal = store.charcoalTheme) {
                AppRoot(
                    store = store,
                    route = incomingRoute,
                    onRouteHandled = { incomingRoute = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        incomingRoute = intent.getStringExtra(EXTRA_ROUTE)
    }

    companion object {
        const val EXTRA_ROUTE = "vx_route"
    }
}
