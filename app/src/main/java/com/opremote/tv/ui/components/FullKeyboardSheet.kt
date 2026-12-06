package com.opremote.tv.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opremote.tv.ir.RemoteKey
import com.opremote.tv.ui.theme.OpColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullKeyboardSheet(
    onDismiss: () -> Unit,
    onCharPressed: (Char) -> Unit,
    onSpecialKey: (RemoteKey) -> Unit,
    onSendText: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var typedText by remember { mutableStateOf("") }
    var isShift by remember { mutableStateOf(false) }
    var isSymbols by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OpColors.SkyMid,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TV Keyboard",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = OpColors.DeepInk
                    )
                    Text(
                        text = "Tap keys to type directly on OnePlus TV",
                        fontSize = 12.sp,
                        color = OpColors.MutedSlate
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(OpColors.CardWhite)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close keyboard",
                        tint = OpColors.DeepInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Input preview & Send All bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = typedText,
                    onValueChange = { typedText = it },
                    placeholder = {
                        Text(
                            text = "Type or tap keys below...",
                            color = OpColors.MutedSlate,
                            fontSize = 14.sp
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OpColors.CardWhite,
                        unfocusedContainerColor = OpColors.CardWhite,
                        focusedBorderColor = OpColors.VibrantPurple,
                        unfocusedBorderColor = OpColors.SoftBorder,
                        focusedTextColor = OpColors.DeepInk,
                        unfocusedTextColor = OpColors.DeepInk
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = {
                        if (typedText.isNotEmpty()) {
                            onSendText(typedText)
                            typedText = ""
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = OpColors.VibrantPurple,
                    modifier = Modifier.height(52.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = "Send text",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Number row
            val numRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
            KeyboardRow(keys = numRow) { label ->
                typedText += label
                onCharPressed(label.first())
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (!isSymbols) {
                val row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
                    .map { if (isShift) it.uppercase() else it }
                val row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
                    .map { if (isShift) it.uppercase() else it }
                val row3 = listOf("z", "x", "c", "v", "b", "n", "m")
                    .map { if (isShift) it.uppercase() else it }

                KeyboardRow(keys = row1) { label ->
                    typedText += label
                    onCharPressed(label.first())
                }
                Spacer(modifier = Modifier.height(8.dp))
                KeyboardRow(
                    keys = row2,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) { label ->
                    typedText += label
                    onCharPressed(label.first())
                }
                Spacer(modifier = Modifier.height(8.dp))

                // Row 3 with Shift & Backspace
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SpecialKeyButton(
                        onClick = { isShift = !isShift },
                        containerColor = if (isShift) OpColors.VibrantPurple else Color(0xFFE3E9F3),
                        contentColor = if (isShift) Color.White else OpColors.DeepInk,
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardCapslock,
                            contentDescription = "Shift",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    row3.forEach { label ->
                        KeyButton(
                            label = label,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                typedText += label
                                onCharPressed(label.first())
                            }
                        )
                    }
                    SpecialKeyButton(
                        onClick = {
                            if (typedText.isNotEmpty()) {
                                typedText = typedText.dropLast(1)
                            }
                            onSpecialKey(RemoteKey.KEYBOARD_BACKSPACE)
                        },
                        containerColor = Color(0xFFE3E9F3),
                        contentColor = OpColors.DeepInk,
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Backspace,
                            contentDescription = "Backspace",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                val sym1 = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
                val sym2 = listOf("*", "\"", "'", ":", ";", "!", "?", "~", "`")
                val sym3 = listOf(".", ",", "=", "%", "\\", "|", "^")

                KeyboardRow(keys = sym1) { label ->
                    typedText += label
                    onCharPressed(label.first())
                }
                Spacer(modifier = Modifier.height(8.dp))
                KeyboardRow(
                    keys = sym2,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) { label ->
                    typedText += label
                    onCharPressed(label.first())
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    sym3.forEach { label ->
                        KeyButton(
                            label = label,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                typedText += label
                                onCharPressed(label.first())
                            }
                        )
                    }
                    SpecialKeyButton(
                        onClick = {
                            if (typedText.isNotEmpty()) {
                                typedText = typedText.dropLast(1)
                            }
                            onSpecialKey(RemoteKey.KEYBOARD_BACKSPACE)
                        },
                        containerColor = Color(0xFFE3E9F3),
                        contentColor = OpColors.DeepInk,
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Backspace,
                            contentDescription = "Backspace",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom Space & Enter row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpecialKeyButton(
                    onClick = { isSymbols = !isSymbols },
                    containerColor = Color(0xFFE3E9F3),
                    contentColor = OpColors.DeepInk,
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text(
                        text = if (isSymbols) "ABC" else "?123",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                SpecialKeyButton(
                    onClick = {
                        typedText += " "
                        onSpecialKey(RemoteKey.KEYBOARD_SPACE)
                    },
                    containerColor = OpColors.CardWhite,
                    contentColor = OpColors.MutedSlate,
                    modifier = Modifier.weight(3.6f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SpaceBar,
                        contentDescription = "Space",
                        modifier = Modifier.size(20.dp)
                    )
                }
                KeyButton(
                    label = ".",
                    modifier = Modifier.weight(0.9f),
                    onClick = {
                        typedText += "."
                        onCharPressed('.')
                    }
                )
                SpecialKeyButton(
                    onClick = {
                        onSpecialKey(RemoteKey.KEYBOARD_ENTER)
                    },
                    containerColor = OpColors.BrightGreen,
                    contentColor = Color.White,
                    modifier = Modifier.weight(1.6f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardReturn,
                        contentDescription = "Enter",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun KeyboardRow(
    keys: List<String>,
    modifier: Modifier = Modifier,
    onKeyClick: (String) -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        keys.forEach { label ->
            KeyButton(
                label = label,
                modifier = Modifier.weight(1f),
                onClick = { onKeyClick(label) }
            )
        }
    }
}

@Composable
private fun KeyButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .shadow(1.dp, RoundedCornerShape(10.dp), ambientColor = Color(0x14000000))
            .clip(RoundedCornerShape(10.dp))
            .background(OpColors.CardWhite)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = OpColors.DeepInk
        )
    }
}

@Composable
private fun SpecialKeyButton(
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier.height(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
