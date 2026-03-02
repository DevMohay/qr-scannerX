package com.example.qrscannerx

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview as CameraPreviewClass
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.rememberImagePainter
import com.example.qrscannerx.data.HistoryRepository
import com.example.qrscannerx.model.HistoryItem
import com.example.qrscannerx.model.HistoryItemType
import com.example.qrscannerx.ui.theme.QRScannerXTheme
import com.example.qrscannerx.utils.ImageFormat
import com.example.qrscannerx.utils.ImageSaver
import com.example.qrscannerx.utils.QRCodeGenerator
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QRScannerXTheme {
                QRScannerXApp()
            }
        }
    }
}

@PreviewScreenSizes
@Composable
fun QRScannerXApp() {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.SCAN) }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestinations.entries.forEach {
                item(
                    icon = {
                        Icon(
                            it.icon,
                            contentDescription = it.label
                        )
                    },
                    label = { Text(it.label) },
                    selected = it == currentDestination,
                    onClick = { currentDestination = it }
                )
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            floatingActionButton = {
                if (currentDestination == AppDestinations.SCAN) {
                    FloatingActionButton(
                        onClick = { /* Start scanning logic if needed, currently always active */ },
                        containerColor = com.example.qrscannerx.ui.theme.PrimaryPurple,
                        contentColor = com.example.qrscannerx.ui.theme.PureBlack
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Start Scan")
                    }
                }
            }
        ) { innerPadding ->
            DestinationContent(
                destination = currentDestination,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
fun DestinationContent(destination: AppDestinations, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        when (destination) {
            AppDestinations.SCAN -> ScanScreen()
            AppDestinations.GENERATE -> GenerateQRScreen()
            AppDestinations.HISTORY -> HistoryScreen()
        }
    }
}

@Composable
fun ScanScreen() {
    var scannedText by rememberSaveable { mutableStateOf("") }
    var isScannerActive by rememberSaveable { mutableStateOf(false) }
    var hasCameraPermission by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
        if (isGranted) {
            isScannerActive = true
        }
    }

    LaunchedEffect(Unit) {
        hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "QR Scanner",
            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
            color = com.example.qrscannerx.ui.theme.PrimaryPurple
        )
        
        Spacer(modifier = Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(com.example.qrscannerx.ui.theme.DeepBlue),
            contentAlignment = Alignment.Center
        ) {
            if (isScannerActive && hasCameraPermission) {
                CameraPreview(onBarcodeScanned = { result ->
                    scannedText = result
                    // Add to history
                    HistoryRepository.addScannedItem(result)
                    // Optional: isScannerActive = false // Stop after first scan?
                })
            } else {
                androidx.compose.material3.IconButton(
                    onClick = {
                        if (hasCameraPermission) {
                            isScannerActive = true
                        } else {
                            permissionLauncher.launch(android.Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Start Scan",
                        tint = com.example.qrscannerx.ui.theme.PrimaryPurple,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = scannedText,
            onValueChange = { scannedText = it },
            label = { Text("Scanned Text") },
            modifier = Modifier.fillMaxWidth(),
            readOnly = true,
            shape = RoundedCornerShape(12.dp)
        )
    }
}

@Composable
fun CameraPreview(onBarcodeScanned: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    val scanner = remember { BarcodeScanning.getClient() }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        },
        modifier = Modifier.fillMaxSize(),
        update = { previewView ->
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = CameraPreviewClass.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(analysisExecutor) { imageProxy ->
                            val mediaImage = imageProxy.image
                            if (mediaImage != null) {
                                val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                scanner.process(image)
                                    .addOnSuccessListener { barcodes ->
                                        for (barcode in barcodes) {
                                            barcode.rawValue?.let { value ->
                                                onBarcodeScanned(value)
                                            }
                                        }
                                    }
                                    .addOnCompleteListener {
                                        imageProxy.close()
                                    }
                            } else {
                                imageProxy.close()
                            }
                        }
                    }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalysis
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }, ContextCompat.getMainExecutor(context))
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenerateQRScreen() {
    var inputText by rememberSaveable { mutableStateOf("") }
    var generatedQRBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var selectedFormat by remember { mutableStateOf(ImageFormat.PNG) }
    var isGenerating by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val savedUri = remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Generate QR Code",
            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
            color = com.example.qrscannerx.ui.theme.PrimaryPurple,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        OutlinedTextField(
            value = inputText,
            onValueChange = { inputText = it },
            label = { Text("Enter text to encode") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            shape = RoundedCornerShape(12.dp)
        )

        Button(
            onClick = {
                if (inputText.isNotBlank()) {
                    isGenerating = true
                    CoroutineScope(Dispatchers.Main).launch {
                        val bitmap = QRCodeGenerator.generateQRCode(inputText)
                        if (bitmap != null) {
                            generatedQRBitmap = bitmap
                            isGenerating = false
                            // Add to history
                            HistoryRepository.addGeneratedItem(inputText)
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            enabled = inputText.isNotBlank() && !isGenerating
        ) {
            Text(if (isGenerating) "Generating..." else "Generate QR Code")
        }

        if (generatedQRBitmap != null) {
            Card(
                modifier = Modifier
                    .width(300.dp)
                    .height(300.dp)
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Image(
                    bitmap = generatedQRBitmap!!.asImageBitmap(),
                    contentDescription = "Generated QR Code",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly
            ) {
                ExposedDropdownMenuBox(
                    expanded = showDialog,
                    onExpandedChange = { showDialog = !showDialog }
                ) {
                    TextField(
                        value = selectedFormat.name,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier
                            .menuAnchor()
                            .widthIn(min = 120.dp),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showDialog) },
                        colors = ExposedDropdownMenuDefaults.textFieldColors()
                    )
                    
                    DropdownMenu(
                        expanded = showDialog,
                        onDismissRequest = { showDialog = false }
                    ) {
                        ImageFormat.values().forEach { format ->
                            DropdownMenuItem(
                                text = { Text(text = format.name) },
                                onClick = {
                                    selectedFormat = format
                                    showDialog = false
                                }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        generatedQRBitmap?.let { bitmap ->
                            CoroutineScope(Dispatchers.Main).launch {
                                ImageSaver.saveImage(
                                    context = context,
                                    bitmap = bitmap,
                                    fileName = "QR_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}",
                                    format = selectedFormat,
                                    savedUri = savedUri
                                )
                            }
                        }
                    }
                ) {
                    Icon(Icons.Default.Download, contentDescription = "Download")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Download")
                }
            }
        }
    }
}

@Composable
fun HistoryScreen() {
    var tabIndex by rememberSaveable { mutableStateOf(0) }
    
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Text(
            text = "History",
            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
            color = com.example.qrscannerx.ui.theme.PrimaryPurple,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
        
        // Tab selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            OutlinedButton(
                onClick = { tabIndex = 0 },
                modifier = Modifier.weight(1f),
                colors = if (tabIndex == 0) {
                    androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = com.example.qrscannerx.ui.theme.PrimaryPurple,
                        contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary
                    )
                } else androidx.compose.material3.ButtonDefaults.outlinedButtonColors()
            ) {
                Text("Scanned")
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            OutlinedButton(
                onClick = { tabIndex = 1 },
                modifier = Modifier.weight(1f),
                colors = if (tabIndex == 1) {
                    androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = com.example.qrscannerx.ui.theme.PrimaryPurple,
                        contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary
                    )
                } else androidx.compose.material3.ButtonDefaults.outlinedButtonColors()
            ) {
                Text("Generated")
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Content based on selected tab
        if (tabIndex == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(HistoryRepository.getScannedItems()) { item ->
                    HistoryItemCard(item = item)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(HistoryRepository.getGeneratedItems()) { item ->
                    HistoryItemCard(item = item)
                }
            }
        }
    }
}

@Composable
fun HistoryItemCard(item: HistoryItem) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = item.content,
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(item.timestamp),
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = if (item.type == HistoryItemType.SCANNED) "Scanned" else "Generated",
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = if (item.type == HistoryItemType.SCANNED) 
                    com.example.qrscannerx.ui.theme.PrimaryPurple 
                else 
                    com.example.qrscannerx.ui.theme.DeepBlue
            )
        }
    }
}

enum class AppDestinations(
    val label: String,
    val icon: ImageVector,
) {
    SCAN("Scan", Icons.Default.QrCodeScanner),
    GENERATE("Generate", Icons.Default.AddCircleOutline),
    HISTORY("History", Icons.Default.History),
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    QRScannerXTheme {
        DestinationContent(AppDestinations.SCAN)
    }
}