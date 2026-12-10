package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

private val TELEGRAM_FORMAT_REGEX = Regex(
    "(```[\\s\\S]+?```|\\*\\*.+?\\*\\*|__.+?__|~~.+?~~|\\|\\|.+?\\|\\||`[^`]+`|@[a-zA-Z0-9_]{3,32}|https?://\\S+)"
)

/**
 * Pre-compiled Telegram-style rich text parser supporting:
 * **bold**, __italic__, ~~strike~~, `code`, ```multiline code```, ||spoiler||, @mentions, and URLs.
 */
fun parseTelegramFormatting(
    input: String,
    codeBackground: Color,
    linkColor: Color,
    spoilerRevealed: Boolean = true,
    spoilerMaskColor: Color = codeBackground
): AnnotatedString {
    if (input.isEmpty()) return AnnotatedString("")
    return buildAnnotatedString {
        var lastIndex = 0
        for (match in TELEGRAM_FORMAT_REGEX.findAll(input)) {
            if (match.range.first > lastIndex) {
                append(input.substring(lastIndex, match.range.first))
            }
            val token = match.value
            when {
                token.startsWith("```") && token.endsWith("```") && token.length > 6 -> {
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = codeBackground
                        )
                    )
                    append(token.substring(3, token.length - 3).trim('\n'))
                    pop()
                }
                token.startsWith("**") && token.endsWith("**") && token.length > 4 -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(token.substring(2, token.length - 2))
                    pop()
                }
                token.startsWith("__") && token.endsWith("__") && token.length > 4 -> {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(token.substring(2, token.length - 2))
                    pop()
                }
                token.startsWith("~~") && token.endsWith("~~") && token.length > 4 -> {
                    pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                    append(token.substring(2, token.length - 2))
                    pop()
                }
                token.startsWith("||") && token.endsWith("||") && token.length > 4 -> {
                    val inner = token.substring(2, token.length - 2)
                    if (spoilerRevealed) {
                        pushStyle(SpanStyle(background = spoilerMaskColor.copy(alpha = 0.32f)))
                        append(inner)
                        pop()
                    } else {
                        pushStyle(
                            SpanStyle(
                                color = Color.Transparent,
                                background = spoilerMaskColor
                            )
                        )
                        append(inner)
                        pop()
                    }
                }
                token.startsWith("`") && token.endsWith("`") && token.length > 2 -> {
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = codeBackground
                        )
                    )
                    append(token.substring(1, token.length - 1))
                    pop()
                }
                token.startsWith("@") -> {
                    pushStyle(
                        SpanStyle(
                            color = linkColor,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    append(token)
                    pop()
                }
                token.startsWith("http://") || token.startsWith("https://") -> {
                    pushStyle(
                        SpanStyle(
                            color = linkColor,
                            textDecoration = TextDecoration.Underline
                        )
                    )
                    append(token)
                    pop()
                }
                else -> append(token)
            }
            lastIndex = match.range.last + 1
        }
        if (lastIndex < input.length) {
            append(input.substring(lastIndex))
        }
    }
}

@Composable
fun RichFormattedMessageText(
    text: String,
    style: TextStyle = LocalTextStyle.current,
    modifier: Modifier = Modifier
) {
    val hasSpoiler = remember(text) { text.contains("||") }
    var spoilerRevealed by remember(text) { mutableStateOf(false) }

    val codeBg = MaterialTheme.colorScheme.surfaceVariant
    val linkColor = MaterialTheme.colorScheme.primary
    val spoilerMask = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f)

    val formatted = remember(text, spoilerRevealed, codeBg, linkColor, spoilerMask) {
        parseTelegramFormatting(
            input = text,
            codeBackground = codeBg,
            linkColor = linkColor,
            spoilerRevealed = !hasSpoiler || spoilerRevealed,
            spoilerMaskColor = spoilerMask
        )
    }

    Text(
        text = formatted,
        style = style,
        modifier = if (hasSpoiler) {
            modifier.clickable { spoilerRevealed = !spoilerRevealed }
        } else {
            modifier
        }
    )
}
