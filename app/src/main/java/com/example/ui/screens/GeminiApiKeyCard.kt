package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.GeminiApiException
import com.example.ai.GeminiKeyStore
import com.example.ai.GeminiRestClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import java.io.IOException

private const val AI_STUDIO_API_KEY_URL = "https://aistudio.google.com/apikey"

@Composable
fun GeminiApiKeyCard(
    isArabic: Boolean,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val keyStore = remember(context) { GeminiKeyStore.getInstance(context) }
    val hasKey by keyStore.hasKeyFlow.collectAsStateWithLifecycle()
    val maskedHint = remember(hasKey) { keyStore.getMaskedHint() }
    val scope = rememberCoroutineScope()

    var keyInput by remember { mutableStateOf("") }
    var showKeyText by remember { mutableStateOf(false) }
    var isTesting by remember { mutableStateOf(false) }
    var testFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val cardShape = RoundedCornerShape(20.dp)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = cardShape,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                shape = cardShape
            )
            .testTag("gemini_api_key_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row + status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isArabic) "الذكاء الاصطناعي (مدرب أهدافي)" else "AI (Smart Goal Coach)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                val badgeColor = if (hasKey) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.tertiaryContainer
                }
                val badgeTextColor = if (hasKey) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onTertiaryContainer
                }
                Surface(
                    color = badgeColor,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("gemini_key_status_badge")
                ) {
                    Text(
                        text = if (hasKey) {
                            if (isArabic) "مربوط وجاهز" else "Connected"
                        } else {
                            if (isArabic) "غير مربوط" else "Not set"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeTextColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = if (isArabic) {
                    if (hasKey && maskedHint.isNotBlank()) {
                        "المفتاح المحفوظ: $maskedHint — يمكنك استبداله بلصق مفتاح جديد أدناه."
                    } else {
                        "أدخل مفتاح Gemini الشخصي لتفعيل «مدرب أهدافي الذكي» على هذا الجهاز مباشرة دون أي خادم وسيط أو رموز Firebase."
                    }
                } else {
                    if (hasKey && maskedHint.isNotBlank()) {
                        "Saved key: $maskedHint — paste a new key below to replace it."
                    } else {
                        "Enter your personal Gemini API key to enable Smart Goal Coach directly on this device without Firebase App Check tokens."
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = keyInput,
                onValueChange = {
                    keyInput = it
                    testFeedback = null
                },
                label = {
                    Text(if (isArabic) "مفتاح Gemini API" else "Gemini API Key")
                },
                placeholder = {
                    Text(if (isArabic) "الصق المفتاح هنا..." else "Paste your API key here...")
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Key, contentDescription = null)
                },
                trailingIcon = {
                    IconButton(
                        onClick = { showKeyText = !showKeyText },
                        modifier = Modifier.testTag("toggle_gemini_key_visibility")
                    ) {
                        Icon(
                            imageVector = if (showKeyText) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showKeyText) {
                                if (isArabic) "إخفاء المفتاح" else "Hide key"
                            } else {
                                if (isArabic) "إظهار المفتاح" else "Show key"
                            }
                        )
                    }
                },
                visualTransformation = if (showKeyText) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gemini_api_key_input")
            )

            // Primary actions: Save & Test
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val trimmed = keyInput.trim()
                        if (trimmed.isEmpty()) return@Button
                        val saved = runCatching { keyStore.saveApiKey(trimmed) }.getOrElse { false }
                        if (saved) {
                            keyInput = ""
                            showKeyText = false
                            testFeedback = true to if (isArabic) {
                                "تم حفظ المفتاح مشفّراً على الجهاز."
                            } else {
                                "Key saved and encrypted on this device."
                            }
                            onShowMessage(
                                if (isArabic) "تم حفظ مفتاح Gemini بنجاح" else "Gemini API key saved"
                            )
                        } else {
                            testFeedback = false to if (isArabic) {
                                "تعذّر حفظ المفتاح. يرجى المحاولة مرة أخرى."
                            } else {
                                "Could not save the key. Please try again."
                            }
                        }
                    },
                    enabled = keyInput.isNotBlank() && !isTesting,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_gemini_key_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(if (isArabic) "حفظ المفتاح" else "Save Key", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        val typed = keyInput.trim()
                        val candidate = typed.ifEmpty { keyStore.getApiKey() }
                        if (candidate.isBlank()) return@OutlinedButton
                        val usingUnsaved = typed.isNotEmpty()
                        isTesting = true
                        testFeedback = null
                        scope.launch {
                            try {
                                val modelUsed = GeminiRestClient.testApiKey(candidate)
                                testFeedback = true to if (isArabic) {
                                    if (usingUnsaved) {
                                        "الاتصال ناجح ($modelUsed). اضغط «حفظ المفتاح» لتفعيله."
                                    } else {
                                        "الاتصال ناجح والمفتاح جاهز للعمل ($modelUsed)."
                                    }
                                } else {
                                    if (usingUnsaved) {
                                        "Connection succeeded ($modelUsed). Tap Save Key to store it."
                                    } else {
                                        "Connection succeeded and key is ready ($modelUsed)."
                                    }
                                }
                            } catch (e: TimeoutCancellationException) {
                                testFeedback = false to if (isArabic) {
                                    "انتهت مهلة الاتصال بخادم Gemini. تأكد من الإنترنت وحاول مجدداً."
                                } else {
                                    "Connection timed out. Check your internet and try again."
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: GeminiApiException) {
                                testFeedback = false to formatKeyTestError(e, isArabic)
                            } catch (_: IOException) {
                                testFeedback = false to if (isArabic) {
                                    "تعذّر الاتصال بخادم Gemini. تحقق من اتصال الإنترنت."
                                } else {
                                    "Could not reach Gemini servers. Check your connection."
                                }
                            } catch (_: Exception) {
                                testFeedback = false to if (isArabic) {
                                    "حدث خطأ غير متوقع أثناء اختبار المفتاح."
                                } else {
                                    "Unexpected error while testing the API key."
                                }
                            } finally {
                                isTesting = false
                            }
                        }
                    },
                    enabled = !isTesting && (keyInput.isNotBlank() || hasKey),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("test_gemini_key_button")
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            Icons.Rounded.NetworkCheck,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(if (isArabic) "اختبار الاتصال" else "Test Connection", maxLines = 1)
                }
            }

            // Inline test/save feedback banner
            testFeedback?.let { (isSuccess, msg) ->
                Surface(
                    color = if (isSuccess) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isSuccess) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        } else {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gemini_key_test_feedback")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (isSuccess) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSuccess) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            }
                        )
                    }
                }
            }

            // Helper link + optional delete button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(AI_STUDIO_API_KEY_URL))
                            context.startActivity(intent)
                        }.onFailure {
                            onShowMessage(
                                if (isArabic) {
                                    "تعذّر فتح المتصفح. افتح aistudio.google.com/apikey يدوياً."
                                } else {
                                    "Could not open browser. Visit aistudio.google.com/apikey"
                                }
                            )
                        }
                    },
                    modifier = Modifier.testTag("open_aistudio_apikey_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = if (isArabic) {
                            "الحصول على مفتاح مجاني"
                        } else {
                            "Get a free API key"
                        },
                        maxLines = 1
                    )
                }

                if (hasKey) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("clear_gemini_key_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = if (isArabic) "حذف المفتاح" else "Remove",
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1
                        )
                    }
                }
            }

            // Privacy note
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = if (isArabic) {
                            "يُحفظ مفتاحك مشفّراً على جهازك فقط (Android Keystore)، ومستثنى من النسخ الاحتياطي وتصدير JSON، ولا يُرسل إلا مباشرة إلى Google Gemini عبر HTTPS."
                        } else {
                            "Your key is encrypted locally via Android Keystore, excluded from backups and JSON exports, and sent only directly to Google Gemini over HTTPS."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = {
                Text(if (isArabic) "حذف مفتاح Gemini؟" else "Remove Gemini API key?")
            },
            text = {
                Text(
                    if (isArabic) {
                        "سيُحذف المفتاح المشفّر من هذا الجهاز فقط. تبقى أهدافك ومحادثاتك محفوظة بالكامل."
                    } else {
                        "This removes the encrypted key from this device only. Your goals and chats remain saved."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        keyStore.clearApiKey()
                        keyInput = ""
                        testFeedback = null
                        onShowMessage(
                            if (isArabic) "تم حذف مفتاح Gemini" else "Gemini API key removed"
                        )
                    }
                ) {
                    Text(
                        text = if (isArabic) "حذف" else "Remove",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }
}

private fun formatKeyTestError(e: GeminiApiException, isArabic: Boolean): String {
    return when (e.statusCode) {
        400, 401, 403 -> if (isArabic) {
            "المفتاح غير صالح أو لا يملك صلاحية الوصول إلى Gemini (رمز ${e.statusCode})."
        } else {
            "Invalid API key or permission denied (HTTP ${e.statusCode})."
        }
        404 -> if (isArabic) {
            "النموذج المطلوب غير متاح لهذا المفتاح حالياً (404)."
        } else {
            "Requested Gemini model is not available for this key (404)."
        }
        429 -> if (isArabic) {
            "تم تجاوز حد الطلبات مؤقتاً (429). انتظر قليلاً وحاول مجدداً."
        } else {
            "Rate limit exceeded (429). Wait a moment and try again."
        }
        else -> if (isArabic) {
            "فشل اختبار الاتصال (رمز ${e.statusCode}). حاول مرة أخرى لاحقاً."
        } else {
            "Connection test failed (HTTP ${e.statusCode}). Please try again."
        }
    }
}
