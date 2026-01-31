package com.example.qrcode_generator

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.qrcode_generator.ui.theme.QRCode_GeneratorTheme
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.journeyapps.barcodescanner.BarcodeEncoder
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.io.OutputStream
import java.util.*

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var darkMode by remember { mutableStateOf(false) }

            Crossfade(targetState = darkMode) { isDark ->
                QRCode_GeneratorTheme(darkTheme = isDark) {
                    Scaffold(
                        topBar = {
                            TopAppBar(
                                title = { Text("QR Generator PRO") },
                                actions = {
                                    IconButton(onClick = { darkMode = !darkMode }) {
                                        Icon(
                                            imageVector = if (darkMode)
                                                Icons.Default.LightMode
                                            else Icons.Default.DarkMode,
                                            contentDescription = null
                                        )
                                    }
                                }
                            )
                        }
                    ) { padding ->
                        QRAppUI(Modifier.padding(padding))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QRAppUI(modifier: Modifier = Modifier) {

    val context = LocalContext.current

    var input by remember { mutableStateOf("") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var qrColor by remember { mutableStateOf(Color.Black) }

    val historyList = remember { mutableStateListOf<String>() }

    // Scanner
    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ScanContract()
    ) { result ->
        result.contents?.let {
            input = it
            Toast.makeText(context, "QR Scanned", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text("Enter Text / URL") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Button(onClick = {
                if (input.isNotEmpty()) {
                    qrBitmap = generateQRCode(input, qrColor.toArgb())
                    historyList.add(0, input)
                }
            }) {
                Text("Generate")
            }

            Button(onClick = {
                val options = ScanOptions()
                options.setPrompt("Scan QR Code")
                scannerLauncher.launch(options)
            }) {
                Text("Scan")
            }
        }

        Spacer(Modifier.height(15.dp))

        AnimatedVisibility(
            visible = qrBitmap != null,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut()
        ) {
            qrBitmap?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(220.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        qrBitmap?.let { bitmap ->

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {

                Button(onClick = { saveQRCode(context, bitmap) }) {
                    Text("Save")
                }

                Button(onClick = { shareQRCode(context, bitmap) }) {
                    Text("Share")
                }
            }
        }

        Spacer(Modifier.height(15.dp))

        // COLOR PICKER
        Text("QR Color Options")

        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth()
        ) {

            ColorButton(androidx.compose.ui.graphics.Color.Black) { qrColor = it }
            ColorButton(androidx.compose.ui.graphics.Color.Blue) { qrColor = it }
            ColorButton(androidx.compose.ui.graphics.Color.Red) { qrColor = it }
            ColorButton(androidx.compose.ui.graphics.Color.Green) { qrColor = it }
        }

        Spacer(Modifier.height(15.dp))

        // HISTORY
        Text("QR History", style = MaterialTheme.typography.titleMedium)

        LazyColumn {
            items(historyList) { item ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    elevation = CardDefaults.cardElevation(6.dp)
                ) {
                    Text(
                        text = item,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

// QR Generator
fun generateQRCode(text: String, color: Int): Bitmap {

    val hints = Hashtable<EncodeHintType, Any>()
    hints[EncodeHintType.MARGIN] = 1

    val encoder = BarcodeEncoder()
    val bitmap = encoder.encodeBitmap(
        text,
        BarcodeFormat.QR_CODE,
        400,
        400,
        hints
    )

    for (x in 0 until bitmap.width) {
        for (y in 0 until bitmap.height) {
            if (bitmap.getPixel(x, y) == android.graphics.Color.BLACK) {
                bitmap.setPixel(x, y, color)
            }
        }
    }

    return bitmap
}

// Color Button
@Composable
fun ColorButton(color: androidx.compose.ui.graphics.Color, onClick: (androidx.compose.ui.graphics.Color) -> Unit) {

    Box(
        modifier = Modifier
            .size(40.dp)
            .background(color)
            .padding(4.dp)
            .clickable { onClick(color) }
    )
}

// Save QR
fun saveQRCode(context: android.content.Context, bitmap: Bitmap) {

    val resolver = context.contentResolver

    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, "QR_${System.currentTimeMillis()}.png")
        put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
        put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/QRGenerator")
    }

    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)

    val stream: OutputStream? = uri?.let { resolver.openOutputStream(it) }

    stream?.use {
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
    }

    Toast.makeText(context, "Saved Successfully", Toast.LENGTH_SHORT).show()
}

// Share QR
fun shareQRCode(context: android.content.Context, bitmap: Bitmap) {

    val path = MediaStore.Images.Media.insertImage(
        context.contentResolver,
        bitmap,
        "QR_Code",
        null
    )

    val uri = Uri.parse(path)

    val intent = Intent(Intent.ACTION_SEND)
    intent.type = "image/*"
    intent.putExtra(Intent.EXTRA_STREAM, uri)

    context.startActivity(Intent.createChooser(intent, "Share QR"))
}
