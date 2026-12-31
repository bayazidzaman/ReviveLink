package com.revivelink.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.revivelink.R
import com.revivelink.adb.AdbMdnsDiscovery
import com.revivelink.adb.AdbPairingManager
import com.revivelink.adb.PairingState
import kotlinx.coroutines.launch

@Composable
fun WirelessPairingDialog(
    pairingManager: AdbPairingManager,
    initialIp: String,
    onDismiss: () -> Unit,
    onPairSuccess: (pairedIp: String) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val pairingState by pairingManager.state.collectAsState()

    var isQrMode by remember { mutableStateOf(true) }
    var qrAttemptNonce by remember { mutableIntStateOf(0) }
    var qrCredentials by remember { mutableStateOf(AdbMdnsDiscovery.generateQrCredentials()) }

    var pairingIp by remember { mutableStateOf(initialIp) }
    var pairingPortText by remember { mutableStateOf("") }
    var pairingCodeText by remember { mutableStateOf("") }
    var wirelessPortText by remember { mutableStateOf("") }

    val isPairing = pairingState is PairingState.Pairing

    LaunchedEffect(isQrMode, qrAttemptNonce) {
        if (isQrMode) {
            val creds = AdbMdnsDiscovery.generateQrCredentials()
            qrCredentials = creds
            pairingManager.pairViaQr(creds.first, creds.second)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            pairingManager.resetState()
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!isPairing) {
                pairingManager.resetState()
                onDismiss()
            }
        },
        containerColor = Color(0xFF121215),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFA1A1AA),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Wifi,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.pairing_title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Mode selector: QR Code FIRST (easiest), Pairing Code second
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1A1A1F), RoundedCornerShape(10.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val qrBg = if (isQrMode) Color.White else Color.Transparent
                    val qrFg = if (isQrMode) Color(0xFF09090B) else Color(0xFFA1A1AA)
                    val codeBg = if (!isQrMode) Color.White else Color.Transparent
                    val codeFg = if (!isQrMode) Color(0xFF09090B) else Color(0xFFA1A1AA)

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(qrBg)
                            .clickable {
                                if (!isQrMode) {
                                    pairingManager.resetState()
                                    isQrMode = true
                                }
                            }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.QrCode2, contentDescription = null, tint = qrFg, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.pairing_tab_qr), color = qrFg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(codeBg)
                            .clickable {
                                if (isQrMode) {
                                    pairingManager.resetState()
                                    isQrMode = false
                                }
                            }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Pin, contentDescription = null, tint = codeFg, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.pairing_tab_code), color = codeFg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isQrMode) {
                    Text(
                        text = stringResource(R.string.pairing_qr_instructions),
                        fontSize = 11.5.sp,
                        color = Color(0xFFCBD5E1),
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val qrPayload = remember(qrCredentials) {
                        AdbMdnsDiscovery.buildAdbWifiQrPayload(qrCredentials.first, qrCredentials.second)
                    }
                    val qrBitmap = remember(qrPayload) {
                        QrCodeGenerator.generateQrBitmap(qrPayload, 512)
                    }

                    if (qrBitmap != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .background(Color.White, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Image(
                                bitmap = qrBitmap,
                                contentDescription = stringResource(R.string.pairing_qr_cd),
                                modifier = Modifier.size(190.dp)
                            )
                        }
                    }

                    if (pairingState is PairingState.Error) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = { qrAttemptNonce++ },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.pairing_qr_regenerate), color = Color(0xFF38BDF8), fontSize = 12.sp)
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.pairing_code_instructions),
                        fontSize = 11.5.sp,
                        color = Color(0xFFCBD5E1),
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = pairingIp,
                        onValueChange = { pairingIp = it },
                        label = { Text(stringResource(R.string.pairing_label_ip)) },
                        singleLine = true,
                        enabled = !isPairing,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0x301E293B),
                            unfocusedContainerColor = Color(0x301E293B)
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = pairingPortText,
                            onValueChange = { pairingPortText = it },
                            label = { Text(stringResource(R.string.pairing_label_port)) },
                            placeholder = { Text("e.g. 41635", color = Color(0xFF64748B)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            enabled = !isPairing,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF818CF8),
                                unfocusedBorderColor = Color(0xFF334155),
                                focusedContainerColor = Color(0x301E293B),
                                unfocusedContainerColor = Color(0x301E293B)
                            )
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        OutlinedTextField(
                            value = pairingCodeText,
                            onValueChange = { pairingCodeText = it },
                            label = { Text(stringResource(R.string.pairing_label_code)) },
                            placeholder = { Text("623902", color = Color(0xFF64748B)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            enabled = !isPairing,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF818CF8),
                                unfocusedBorderColor = Color(0xFF334155),
                                focusedContainerColor = Color(0x301E293B),
                                unfocusedContainerColor = Color(0x301E293B)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = wirelessPortText,
                        onValueChange = { wirelessPortText = it },
                        label = { Text(stringResource(R.string.pairing_label_wireless_port)) },
                        placeholder = { Text("e.g. 44001", color = Color(0xFF64748B)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        enabled = !isPairing,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color(0xFF334155),
                            focusedContainerColor = Color(0x301E293B),
                            unfocusedContainerColor = Color(0x301E293B)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                when (val st = pairingState) {
                    is PairingState.Pairing -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0x2238BDF8), RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = Color(0xFF38BDF8),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(st.message, fontSize = 11.5.sp, color = Color(0xFFE0F2FE))
                        }
                    }
                    is PairingState.Success -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0x2210B981), RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(st.message, fontSize = 11.5.sp, color = Color(0xFFA7F3D0))
                        }
                    }
                    is PairingState.Error -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0x22EF4444), RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(st.error, fontSize = 11.5.sp, color = Color(0xFFFCA5A5))
                        }
                    }
                    else -> {}
                }
            }
        },
        confirmButton = {
            if (pairingState is PairingState.Success) {
                Button(
                    onClick = {
                        val pairedIp = (pairingState as PairingState.Success).ip
                        pairingManager.resetState()
                        onPairSuccess(pairedIp)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                ) {
                    Text(stringResource(R.string.pairing_connect_now), color = Color.White, fontWeight = FontWeight.Bold)
                }
            } else if (!isQrMode) {
                Button(
                    onClick = {
                        val pPort = pairingPortText.toIntOrNull() ?: 0
                        val wPort = wirelessPortText.toIntOrNull() ?: 0
                        coroutineScope.launch {
                            pairingManager.pairAndActivate(
                                targetIp = pairingIp.trim(),
                                pairingPort = pPort,
                                pairingCode = pairingCodeText.trim(),
                                connectPort = wPort
                            )
                        }
                    },
                    enabled = !isPairing && pairingIp.isNotBlank() && pairingPortText.isNotBlank() && pairingCodeText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF09090B),
                        disabledContainerColor = Color(0xFF27272A),
                        disabledContentColor = Color(0xFF71717A)
                    )
                ) {
                    Text(stringResource(R.string.action_pair_device), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    pairingManager.resetState()
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.action_close), color = Color(0xFF94A3B8))
            }
        }
    )
}
