package com.example.kidmode.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.kidmode.PermissionHelper

class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()
    private var attached = false
    private var destroyed = false

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = store

    fun attach() {
        if (attached || destroyed) return
        attached = true
        runCatching {
            savedStateController.performRestore(Bundle())
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }.onFailure {
            Log.w(TAG, "Lifecycle attach failed", it)
        }
    }

    fun detach() {
        if (destroyed) return
        destroyed = true
        try {
            if (attached) {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Lifecycle detach failed", t)
        } finally {
            runCatching { store.clear() }
        }
    }

    private companion object {
        const val TAG = "OverlayLifecycleOwner"
    }
}

/**
 * Main-thread-safe overlay host that cleanly disposes ComposeView compositions,
 * LifecycleOwners, and ViewModelStores on every hide/show cycle so repeated popups never leak or crash.
 */
class OverlayController(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    @Volatile
    private var composeView: ComposeView? = null

    @Volatile
    private var owner: OverlayLifecycleOwner? = null

    @Volatile
    var currentTag: String? = null
        private set

    fun isShowing(): Boolean = composeView != null

    fun show(tag: String, content: @Composable () -> Unit) {
        val showBlock = {
            if (!PermissionHelper.hasOverlayPermission(context)) {
                hideNow()
            } else if (currentTag != tag || composeView == null) {
                hideNow()
                val viewOwner = OverlayLifecycleOwner()
                var addedView: ComposeView? = null
                try {
                    val view = ComposeView(context).apply {
                        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                        setViewTreeLifecycleOwner(viewOwner)
                        setViewTreeSavedStateRegistryOwner(viewOwner)
                        setViewTreeViewModelStoreOwner(viewOwner)
                        setContent { content() }
                    }
                    val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    } else {
                        @Suppress("DEPRECATION")
                        WindowManager.LayoutParams.TYPE_PHONE
                    }
                    val params = WindowManager.LayoutParams(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT,
                        type,
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                        PixelFormat.TRANSLUCENT
                    )
                    viewOwner.attach()
                    windowManager.addView(view, params)
                    addedView = view
                    owner = viewOwner
                    composeView = view
                    currentTag = tag
                } catch (err: Throwable) {
                    Log.e(TAG, "Failed to show overlay $tag", err)
                    if (addedView != null) {
                        hideNow()
                    } else {
                        runCatching { viewOwner.detach() }
                    }
                }
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) showBlock() else mainHandler.post(showBlock)
    }

    /** Safe to call from inside a Compose onClick callback — defers view removal until after the input frame. */
    fun hideDeferred(afterHidden: (() -> Unit)? = null) {
        mainHandler.post {
            hideNow()
            afterHidden?.invoke()
        }
    }

    fun hide() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            hideNow()
        } else {
            mainHandler.post { hideNow() }
        }
    }

    private fun hideNow() {
        val view = composeView
        val viewOwner = owner
        composeView = null
        owner = null
        currentTag = null

        try {
            if (view != null) {
                runCatching { view.disposeComposition() }
                if (view.isAttachedToWindow) {
                    runCatching { windowManager.removeViewImmediate(view) }
                        .onFailure {
                            runCatching { windowManager.removeView(view) }
                        }
                }
                runCatching {
                    view.setViewTreeLifecycleOwner(null)
                    view.setViewTreeSavedStateRegistryOwner(null)
                    view.setViewTreeViewModelStoreOwner(null)
                }
            }
        } finally {
            runCatching { viewOwner?.detach() }
        }
    }

    private companion object {
        const val TAG = "OverlayController"
    }
}
