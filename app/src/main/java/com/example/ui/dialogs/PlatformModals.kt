package com.example.ui.dialogs

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.net.toUri
import com.example.R
import com.example.data.ControlScheme
import com.example.data.GameData
import com.example.data.OfficialFinancialConfig
import com.example.data.PlayerSaveData
import com.example.data.QrGenerator
import com.example.data.WorldConfig
import com.example.ui.components.HoloPanel
import com.example.ui.theme.BlueDeep
import com.example.ui.theme.CyanButton
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldPix
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RedSoft
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SpaceBg
import com.example.ui.theme.TextWhite
import java.util.Locale

@Composable
fun PixCheckoutDialog(
    world: WorldConfig,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val fin = remember { OfficialFinancialConfig() }
    val qrBitmap = remember(fin.officialPixLink) {
        QrGenerator.createQrBitmap(fin.officialPixLink, 340)?.asImageBitmap()
    }
    var copiedLink by remember { mutableStateOf(false) }
    var linkError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onClose) {
        HoloPanel(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fase ${world.phaseOrder} · Acesso Pago Pix", color = CyanPrimary, fontSize = 11.sp)
                        Text("Desbloquear ${world.name}", style = MaterialTheme.typography.titleLarge)
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("pix_close_button"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = SlateLight)
                    }
                }

                Text(
                    "Valor oficial: R$ ${String.format(Locale.US, "%.2f", world.priceBrl).replace('.', ',')} · Favorecido: ${fin.recipientName}",
                    color = TextWhite,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0F172A))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.QrCode2, null, tint = CyanPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("QR Code Oficial Pix", color = CyanPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = "QR Code Oficial Nubank",
                            modifier = Modifier
                                .size(170.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .padding(8.dp),
                        )
                    }

                    Text(
                        "${fin.nubankInstitution} · Banco ${fin.nubankBankCode} · Ag ${fin.nubankAgency} · Conta ${fin.nubankAccount}",
                        color = SlateLight,
                        fontSize = 11.sp,
                    )

                    Button(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, fin.officialPixLink.toUri())
                                context.startActivity(intent)
                                linkError = false
                            } catch (_: ActivityNotFoundException) {
                                linkError = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BlueDeep, contentColor = TextWhite),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("pix_open_link_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Abrir Link Oficial Nubank", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cb?.setPrimaryClip(ClipData.newPlainText("Link Oficial Pix", fin.officialPixLink))
                            copiedLink = true
                        },
                        border = BorderStroke(1.dp, if (copiedLink) EmeraldPix else SlateBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("pix_copy_link_button"),
                    ) {
                        Icon(
                            imageVector = if (copiedLink) Icons.Filled.Check else Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = if (copiedLink) EmeraldPix else CyanPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (copiedLink) "Link Pix Copiado!" else "Copiar Link Oficial Pix",
                            color = if (copiedLink) EmeraldPix else TextWhite,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        )
                    }

                    if (linkError) {
                        Text(
                            "Nenhum navegador disponível neste aparelho — use \"Copiar Link Oficial Pix\".",
                            color = RedSoft,
                            fontSize = 11.sp,
                        )
                    }
                }

                HorizontalDivider(color = SlateBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0A142B))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(Icons.Filled.CloudOff, null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.firebase_sync_notice_body),
                        color = SlateLight,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }

                Text("Suporte oficial: ${fin.supportEmail}", color = SlateMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun CustomerAccountDialog(
    save: PlayerSaveData,
    onClose: () -> Unit,
) {
    val fin = remember { OfficialFinancialConfig() }

    Dialog(onDismissRequest = onClose) {
        HoloPanel(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Conta do Piloto & Suporte", style = MaterialTheme.typography.titleLarge)
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("account_close_button"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = SlateLight)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0F172A))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Perfil Local Ativo", color = CyanPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Recorde: ${save.highScore} · Energia: ${save.energyCoins} · Missões: ${save.completedMissions.size}/${GameData.MISSIONS.size}",
                        color = TextWhite,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                    )
                }

                Text(
                    stringResource(R.string.firebase_sync_notice_body),
                    color = SlateLight,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )

                Text("Suporte: ${fin.supportEmail}", color = SlateMuted, fontSize = 11.sp)

                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanButton, contentColor = SpaceBg),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                    Text("Voltar ao Jogo", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AdminPanelNoticeDialog(onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose) {
        HoloPanel(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Área Administrativa", style = MaterialTheme.typography.titleLarge)
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("admin_close_button"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = SlateLight)
                    }
                }

                Text(
                    stringResource(R.string.firebase_sync_notice_body),
                    color = SlateLight,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )

                OutlinedButton(
                    onClick = onClose,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                    Text("Fechar", color = TextWhite)
                }
            }
        }
    }
}

@Composable
fun ControlSchemeDialog(
    current: ControlScheme,
    onSelect: (ControlScheme) -> Unit,
    onClose: () -> Unit,
) {
    Dialog(onDismissRequest = onClose) {
        HoloPanel(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsEsports,
                            contentDescription = null,
                            tint = CyanPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                        Column {
                            Text("Controles de Voo", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Escolha como movimentar e virar a nave",
                                color = SlateLight,
                                fontSize = 11.sp,
                            )
                        }
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("control_modal_close_button"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Fechar", tint = SlateLight)
                    }
                }

                ControlScheme.entries.forEach { scheme ->
                    val selected = scheme == current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) CyanPrimary.copy(alpha = 0.16f) else Color(0xFF0F172A))
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) CyanPrimary else SlateBorder,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .minimumInteractiveComponentSize()
                            .testTag("control_option_${scheme.name.lowercase()}")
                            .clickable {
                                onSelect(scheme)
                                onClose()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = scheme.title,
                                color = if (selected) CyanPrimary else TextWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = scheme.description,
                                color = SlateLight,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                            )
                        }
                        if (selected) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selecionado",
                                tint = CyanPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanButton, contentColor = SpaceBg),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                    Text("Confirmar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

