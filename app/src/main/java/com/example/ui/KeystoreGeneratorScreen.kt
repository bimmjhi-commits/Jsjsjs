package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.GeneratedKeystoreResult
import com.example.security.KeystoreConfig
import com.example.security.KeystoreGenerator
import com.example.ui.theme.ArchivoBlackFontFamily
import com.example.ui.theme.NeoBlack
import com.example.ui.theme.NeoBlue
import com.example.ui.theme.NeoCream
import com.example.ui.theme.NeoNeonGreen
import com.example.ui.theme.NeoPink
import com.example.ui.theme.NeoPurple
import com.example.ui.theme.NeoRed
import com.example.ui.theme.NeoWhite
import com.example.ui.theme.NeoYellow
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun KeystoreGeneratorTab() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var appName by rememberSaveable { mutableStateOf("Voice Changer Pro") }
    var alias by rememberSaveable { mutableStateOf("mykey") }
    var storePassword by rememberSaveable { mutableStateOf("password123") }
    var keyPassword by rememberSaveable { mutableStateOf("password123") }
    var ownerName by rememberSaveable { mutableStateOf("VoiceChanger Dev") }
    var organization by rememberSaveable { mutableStateOf("MyApp") }
    var city by rememberSaveable { mutableStateOf("Jakarta") }
    var country by rememberSaveable { mutableStateOf("ID") }

    var showPasswords by rememberSaveable { mutableStateOf(false) }
    var isGenerating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<GeneratedKeystoreResult?>(null) }

    val saveJksLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        val bytes = result?.keystoreBytes ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                }
                Toast.makeText(context, "File release.keystore berhasil disimpan!", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal menyimpan file: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Card
        NeoBrutalCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = NeoYellow,
            borderWidth = 3.dp,
            shadowOffset = 6.dp,
            cornerRadius = 6.dp
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = NeoBlack, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "KEYSTORE GENERATOR",
                            fontFamily = ArchivoBlackFontFamily,
                            color = NeoBlack,
                            fontSize = 15.sp
                        )
                    }
                    NeoTiltedLabel(text = "AUTO", backgroundColor = NeoPink, rotationDegrees = 5f)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Buat file keystore (.jks) RSA-2048 & kode Base64 otomatis langsung di HP tanpa terminal.",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = NeoBlack,
                    fontSize = 12.sp
                )
            }
        }

        // Form Card
        NeoBrutalCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = NeoWhite,
            borderWidth = 3.dp,
            shadowOffset = 6.dp,
            cornerRadius = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NeoKeystoreInputField(
                    label = "NAMA APLIKASI",
                    value = appName,
                    onValueChange = { appName = it },
                    testTag = "ks_input_app_name"
                )
                NeoKeystoreInputField(
                    label = "ALIAS (DEFAULT: mykey)",
                    value = alias,
                    onValueChange = { alias = it },
                    testTag = "ks_input_alias"
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeoKeystorePasswordField(
                        label = "PASS KEYSTORE",
                        value = storePassword,
                        show = showPasswords,
                        onToggleShow = { showPasswords = !showPasswords },
                        onValueChange = { storePassword = it },
                        modifier = Modifier.weight(1f),
                        testTag = "ks_input_store_pass"
                    )
                    NeoKeystorePasswordField(
                        label = "PASS KEY",
                        value = keyPassword,
                        show = showPasswords,
                        onToggleShow = { showPasswords = !showPasswords },
                        onValueChange = { keyPassword = it },
                        modifier = Modifier.weight(1f),
                        testTag = "ks_input_key_pass"
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeoKeystoreInputField(
                        label = "NAMA",
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        modifier = Modifier.weight(1f),
                        testTag = "ks_input_owner"
                    )
                    NeoKeystoreInputField(
                        label = "ORGANISASI",
                        value = organization,
                        onValueChange = { organization = it },
                        modifier = Modifier.weight(1f),
                        testTag = "ks_input_org"
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeoKeystoreInputField(
                        label = "KOTA",
                        value = city,
                        onValueChange = { city = it },
                        modifier = Modifier.weight(1.4f),
                        testTag = "ks_input_city"
                    )
                    NeoKeystoreInputField(
                        label = "NEGARA (ID)",
                        value = country,
                        onValueChange = { country = it.take(2).uppercase() },
                        modifier = Modifier.weight(1f),
                        testTag = "ks_input_country"
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Big Neon Green Neobrutalism Button #00FF88
                NeoBrutalButton(
                    onClick = {
                        if (storePassword.length < 6 || keyPassword.length < 6) {
                            errorMessage = "Password minimal 6 karakter agar valid untuk Android Keystore."
                            return@NeoBrutalButton
                        }
                        errorMessage = null
                        isGenerating = true
                        scope.launch {
                            try {
                                val cfg = KeystoreConfig(
                                    appName = appName,
                                    alias = alias,
                                    storePassword = storePassword,
                                    keyPassword = keyPassword,
                                    ownerName = ownerName,
                                    organization = organization,
                                    city = city,
                                    country = country
                                )
                                val generated = withContext(Dispatchers.Default) {
                                    KeystoreGenerator.generate(cfg)
                                }
                                result = generated
                            } catch (e: Exception) {
                                errorMessage = "Gagal membuat keystore: ${e.message}"
                            } finally {
                                isGenerating = false
                            }
                        }
                    },
                    enabled = !isGenerating,
                    backgroundColor = NeoNeonGreen,
                    borderWidth = 3.dp,
                    shadowOffset = 6.dp,
                    cornerRadius = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("generate_keystore_button")
                ) {
                    if (isGenerating) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                color = NeoBlack,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "SEDANG MEMBUAT KEYSTORE...",
                                fontFamily = ArchivoBlackFontFamily,
                                color = NeoBlack,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Key, contentDescription = null, tint = NeoBlack)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "GENERATE KEYSTORE OTOMATIS",
                                fontFamily = ArchivoBlackFontFamily,
                                color = NeoBlack,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NeoRed)
                            .border(2.dp, NeoBlack)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            fontFamily = SpaceGroteskFontFamily,
                            color = NeoWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Result Section
        result?.let { res ->
            NeoBrutalCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = NeoNeonGreen,
                borderWidth = 3.dp,
                shadowOffset = 6.dp,
                cornerRadius = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeoBlack)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "FILE KEYSTORE BERHASIL DIBUAT!",
                                fontFamily = ArchivoBlackFontFamily,
                                color = NeoBlack,
                                fontSize = 13.sp
                            )
                            Text(
                                "RSA-2048 • PKCS12 (.jks) • SHA-256",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = NeoBlack,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NeoYellow)
                            .border(2.5.dp, NeoBlack)
                            .padding(8.dp)
                    ) {
                        Text(
                            "Paste kode ini ke GitHub > Settings > Secrets > KEYSTORE_BASE64",
                            fontFamily = SpaceGroteskFontFamily,
                            color = NeoBlack,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    OutlinedTextField(
                        value = res.base64,
                        onValueChange = {},
                        readOnly = true,
                        maxLines = 4,
                        label = { Text("KEYSTORE_BASE64", fontFamily = ArchivoBlackFontFamily, fontSize = 10.sp) },
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NeoWhite)
                            .testTag("keystore_base64_output"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeoBlack,
                            unfocusedBorderColor = NeoBlack,
                            focusedTextColor = NeoBlack,
                            unfocusedTextColor = NeoBlack,
                            focusedLabelColor = NeoBlack,
                            unfocusedLabelColor = NeoBlack
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeoBrutalButton(
                            onClick = { copyToClipboard(context, "KEYSTORE_BASE64", res.base64) },
                            backgroundColor = NeoYellow,
                            borderWidth = 3.dp,
                            shadowOffset = 4.dp,
                            cornerRadius = 4.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_base64_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = NeoBlack, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("COPY BASE64", fontFamily = ArchivoBlackFontFamily, fontSize = 11.sp, color = NeoBlack)
                            }
                        }

                        NeoBrutalButton(
                            onClick = { saveJksLauncher.launch("release.keystore") },
                            backgroundColor = NeoBlue,
                            borderWidth = 3.dp,
                            shadowOffset = 4.dp,
                            cornerRadius = 4.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("download_jks_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Download, contentDescription = null, tint = NeoBlack, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("DOWNLOAD .JKS", fontFamily = ArchivoBlackFontFamily, fontSize = 11.sp, color = NeoBlack)
                            }
                        }
                    }
                }
            }

            // 4 GitHub Secrets Pre-filled Card
            NeoBrutalCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = NeoPink,
                borderWidth = 3.dp,
                shadowOffset = 6.dp,
                cornerRadius = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "4 GITHUB SECRETS YANG HARUS DIISI",
                        fontFamily = ArchivoBlackFontFamily,
                        color = NeoBlack,
                        fontSize = 13.sp
                    )

                    NeoSecretCopyRow(
                        secretName = "KEYSTORE_BASE64",
                        displayValue = "${res.base64.take(26)}... (${res.base64.length} chars)",
                        onCopy = { copyToClipboard(context, "KEYSTORE_BASE64", res.base64) }
                    )
                    NeoSecretCopyRow(
                        secretName = "KEY_ALIAS",
                        displayValue = res.alias,
                        onCopy = { copyToClipboard(context, "KEY_ALIAS", res.alias) }
                    )
                    NeoSecretCopyRow(
                        secretName = "KEY_PASSWORD",
                        displayValue = res.keyPassword,
                        onCopy = { copyToClipboard(context, "KEY_PASSWORD", res.keyPassword) }
                    )
                    NeoSecretCopyRow(
                        secretName = "STORE_PASSWORD",
                        displayValue = res.storePassword,
                        onCopy = { copyToClipboard(context, "STORE_PASSWORD", res.storePassword) }
                    )
                }
            }

            // Alternative: keystore.properties & keytool command
            NeoBrutalCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = NeoWhite,
                borderWidth = 3.dp,
                shadowOffset = 6.dp,
                cornerRadius = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "CADANGAN: KEYSTORE.PROPERTIES & KEYTOOL",
                        fontFamily = ArchivoBlackFontFamily,
                        color = NeoBlack,
                        fontSize = 12.sp
                    )
                    Text(
                        text = res.keystoreProperties,
                        color = NeoBlack,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NeoCream)
                            .border(2.dp, NeoBlack)
                            .padding(10.dp)
                    )
                    NeoBrutalButton(
                        onClick = { copyToClipboard(context, "keystore.properties", res.keystoreProperties) },
                        backgroundColor = NeoPurple,
                        borderWidth = 3.dp,
                        shadowOffset = 4.dp,
                        cornerRadius = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text("COPY KEYSTORE.PROPERTIES", fontFamily = ArchivoBlackFontFamily, fontSize = 11.sp, color = NeoBlack)
                    }

                    Text(
                        text = res.keytoolCommand,
                        color = NeoBlack,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NeoCream)
                            .border(2.dp, NeoBlack)
                            .padding(10.dp)
                    )
                    NeoBrutalButton(
                        onClick = { copyToClipboard(context, "Perintah keytool", res.keytoolCommand) },
                        backgroundColor = NeoBlue,
                        borderWidth = 3.dp,
                        shadowOffset = 4.dp,
                        cornerRadius = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text("COPY PERINTAH KEYTOOL", fontFamily = ArchivoBlackFontFamily, fontSize = 11.sp, color = NeoBlack)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun NeoKeystoreInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontFamily = ArchivoBlackFontFamily, fontSize = 10.sp) },
        singleLine = true,
        shape = RoundedCornerShape(4.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(NeoCream)
            .testTag(testTag),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NeoBlack,
            unfocusedBorderColor = NeoBlack,
            focusedTextColor = NeoBlack,
            unfocusedTextColor = NeoBlack,
            focusedLabelColor = NeoBlack,
            unfocusedLabelColor = NeoBlack
        )
    )
}

@Composable
private fun NeoKeystorePasswordField(
    label: String,
    value: String,
    show: Boolean,
    onToggleShow: () -> Unit,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontFamily = ArchivoBlackFontFamily, fontSize = 10.sp) },
        singleLine = true,
        shape = RoundedCornerShape(4.dp),
        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = onToggleShow, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (show) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = "Toggle password",
                    tint = NeoBlack,
                    modifier = Modifier.size(18.dp)
                )
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .background(NeoCream)
            .testTag(testTag),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = NeoBlack,
            unfocusedBorderColor = NeoBlack,
            focusedTextColor = NeoBlack,
            unfocusedTextColor = NeoBlack,
            focusedLabelColor = NeoBlack,
            unfocusedLabelColor = NeoBlack
        )
    )
}

@Composable
private fun NeoSecretCopyRow(
    secretName: String,
    displayValue: String,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(NeoWhite)
            .border(2.5.dp, NeoBlack)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(secretName, fontFamily = ArchivoBlackFontFamily, color = NeoBlack, fontSize = 11.sp)
            Text(
                displayValue,
                color = NeoBlack,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        NeoBrutalButton(
            onClick = onCopy,
            backgroundColor = NeoYellow,
            borderWidth = 2.5.dp,
            shadowOffset = 3.dp,
            cornerRadius = 4.dp,
            modifier = Modifier
                .width(64.dp)
                .height(38.dp)
        ) {
            Text("COPY", fontFamily = ArchivoBlackFontFamily, fontSize = 10.sp, color = NeoBlack)
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label disalin ke clipboard!", Toast.LENGTH_SHORT).show()
}
