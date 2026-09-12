package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.theme.AppTheme
import com.example.ui.screens.ConvertedFilesScreen
import com.example.ui.screens.ExcelViewerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PdfEditorScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.PhotoToTextScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.screens.TextResultScreen
import com.example.ui.screens.WordViewerScreen
import com.example.viewmodel.AppScreen
import com.example.viewmodel.PdfStudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: PdfStudioViewModel = viewModel()
            val context = LocalContext.current

            LaunchedEffect(Unit) {
                viewModel.initApp(context)
            }

            val currentTheme by viewModel.currentTheme.collectAsState()
            val currentScreen by viewModel.currentScreen.collectAsState()
            val statusAlert by viewModel.statusAlert.collectAsState()

            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(statusAlert) {
                statusAlert?.let { message ->
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    viewModel.dismissAlert()
                }
            }

            // Handle system back navigation
            BackHandler(enabled = currentScreen !is AppScreen.Home) {
                when (currentScreen) {
                    is AppScreen.Editor -> {
                        // Go back to Reader
                        val doc = (currentScreen as AppScreen.Editor).doc
                        viewModel.navigateTo(AppScreen.Reader(doc))
                    }
                    else -> viewModel.navigateTo(AppScreen.Home)
                }
            }

            AppTheme(themeType = currentTheme) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (val screen = currentScreen) {
                            is AppScreen.Home -> {
                                HomeScreen(viewModel = viewModel)
                            }
                            is AppScreen.Reader -> {
                                PdfReaderScreen(
                                    doc = screen.doc,
                                    viewModel = viewModel
                                )
                            }
                            is AppScreen.Editor -> {
                                PdfEditorScreen(
                                    doc = screen.doc,
                                    viewModel = viewModel
                                )
                            }
                            is AppScreen.WordViewer -> {
                                WordViewerScreen(
                                    doc = screen.doc,
                                    convertedFile = screen.convertedFile,
                                    viewModel = viewModel
                                )
                            }
                            is AppScreen.ExcelViewer -> {
                                ExcelViewerScreen(
                                    doc = screen.doc,
                                    convertedFile = screen.convertedFile,
                                    viewModel = viewModel
                                )
                            }
                            is AppScreen.ConvertedFilesList -> {
                                ConvertedFilesScreen(viewModel = viewModel)
                            }
                            is AppScreen.PhotoToTextHub -> {
                                PhotoToTextScreen(viewModel = viewModel)
                            }
                            is AppScreen.TextResultViewer -> {
                                TextResultScreen(
                                    title = screen.title,
                                    initialText = screen.initialText,
                                    sourceBitmap = screen.sourceBitmap,
                                    sourcePdfTitle = screen.sourcePdfTitle,
                                    convertedFile = screen.convertedFile,
                                    viewModel = viewModel
                                )
                            }
                            is AppScreen.Store -> {
                                StoreScreen(
                                    viewModel = viewModel,
                                    onBackClick = { viewModel.navigateTo(AppScreen.Home) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
