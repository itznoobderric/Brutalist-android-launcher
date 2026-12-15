package com.brutallauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brutallauncher.ui.LauncherViewModel
import com.brutallauncher.ui.drawer.AppDrawerOverlay
import com.brutallauncher.ui.home.HomeScreen
import com.brutallauncher.ui.theme.BrutalLauncherTheme

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            viewModel.refreshApps()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bgInt = Color.parseColor("#F4EFE6")
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(bgInt, bgInt),
            navigationBarStyle = SystemBarStyle.light(bgInt, bgInt)
        )

        val packageFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            this,
            packageChangeReceiver,
            packageFilter,
            ContextCompat.RECEIVER_EXPORTED
        )

        setContent {
            BrutalLauncherTheme {
                val apps by viewModel.filteredApps.collectAsStateWithLifecycle()
                val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
                val isDrawerOpen by viewModel.isDrawerOpen.collectAsStateWithLifecycle()
                val drawerOpenSession by viewModel.drawerOpenSession.collectAsStateWithLifecycle()
                val homeEntranceTrigger by viewModel.homeEntranceTrigger.collectAsStateWithLifecycle()
                val hiddenPackages by viewModel.hiddenPackages.collectAsStateWithLifecycle()
                val showHiddenOnly by viewModel.showHiddenOnly.collectAsStateWithLifecycle()

                Box(modifier = Modifier.fillMaxSize()) {
                    HomeScreen(
                        entranceTrigger = homeEntranceTrigger,
                        onOpenDrawer = viewModel::openDrawer
                    )

                    AppDrawerOverlay(
                        isOpen = isDrawerOpen,
                        openSession = drawerOpenSession,
                        apps = apps,
                        hiddenCount = hiddenPackages.size,
                        showHiddenOnly = showHiddenOnly,
                        searchQuery = searchQuery,
                        onSearchQueryChange = viewModel::onSearchQueryChanged,
                        onClose = viewModel::closeDrawer,
                        onHideApp = viewModel::hideApp,
                        onUnhideApp = viewModel::unhideApp,
                        onToggleShowHidden = viewModel::toggleShowHiddenOnly
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onHomeResumed()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.closeDrawer()
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(packageChangeReceiver) }
        super.onDestroy()
    }
}
