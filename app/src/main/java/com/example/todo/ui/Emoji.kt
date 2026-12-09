package com.example.todo.ui

import android.icu.text.BreakIterator
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todo.ui.theme.Look
import com.example.todo.ui.theme.A

/** 이모지 고르기 분류 (안드로이드 기본 이모지 글꼴로 보여요) */
class EmojiCategory(val icon: String, val name: String, val list: List<String>)

private fun e(s: String) = s.split(' ').filter { it.isNotEmpty() }

val EmojiCategories = listOf(
    EmojiCategory("😀", "표정", e("😀 😃 😄 😁 😆 😅 🤣 😂 🙂 🙃 😉 😊 😇 🥰 😍 🤩 😘 😋 😛 😜 🤪 😎 🤓 🥳 😏 😒 😞 😔 😟 😕 🙁 😣 😖 😫 😩 🥺 😢 😭 😤 😠 😡 🤯 😳 🥵 🥶 😱 😨 😰 😥 😓 🤗 🤔 🤭 🤫 😶 😐 😑 😬 🙄 😯 😮 😲 🥱 😴 🤤 😪 😵 🤐 🥴 🤢 🤮 🤧 😷 🤒 🤕")),
    EmojiCategory("👋", "사람과 몸짓", e("👋 🤚 ✋ 👌 ✌️ 🤞 🤟 🤘 👍 👎 👏 🙌 🙏 💪 🤝 ✍️ 💅 👀 🧠 🧘 🏃 🚶 💃 🕺 🛌 🙆 🙅 🤷 🙋 🤦")),
    EmojiCategory("🐶", "동물과 자연", e("🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🐔 🐧 🐦 🐤 🦆 🦉 🐴 🦄 🐝 🦋 🐌 🐢 🐬 🐳 🐟 🌸 🌼 🌻 🌹 🍀 🌿 🌳 🌵 🌈 ☀️ ⛅ 🌧️ ⛈️ ❄️ ☃️ 🌊 🔥 ⭐ 🌙")),
    EmojiCategory("🍔", "음식", e("🍎 🍊 🍋 🍌 🍉 🍇 🍓 🍑 🍒 🥝 🍅 🥑 🥕 🌽 🍞 🥐 🧀 🍳 🥞 🍔 🍟 🍕 🌭 🌮 🍜 🍝 🍣 🍱 🍛 🍚 🍙 🍤 🍰 🎂 🍩 🍪 🍫 🍦 ☕ 🍵 🧋 🍺 🍷 🥂")),
    EmojiCategory("⚽", "활동", e("⚽ 🏀 ⚾ 🎾 🏐 🏓 🏸 ⛳ 🎳 🏊 🚴 🏋️ 🧗 ⛷️ 🏂 🎮 🎲 🧩 🎨 🎬 🎤 🎧 🎸 🎹 📚 ✏️ 🏆 🥇 🎉 🎊 🎁")),
    EmojiCategory("✈️", "여행과 장소", e("✈️ 🚄 🚗 🚌 🚲 🛵 🚢 ⛵ 🗺️ 🏝️ 🏖️ 🏕️ ⛰️ 🗻 🌋 🏞️ 🏙️ 🌃 🌉 🎡 🎢 🏰 🗼 🏯 ⛩️ 🏠 🏢 🏫 🏥 🛫 🛬 🧳 🎒 📸 🌅")),
    EmojiCategory("💡", "사물", e("⌚ 📱 💻 ⌨️ 💡 🔦 📷 📺 📻 ⏰ 🔋 🔑 🎈 🛍️ 💰 💳 📝 📌 📎 ✂️ 🧸 🕯️ 🛁 🧹 🧺 💊 🩹")),
    EmojiCategory("❤️", "기호", e("❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❣️ 💕 💯 💢 💤 💫 ✨ ⚡ 🎵 ✅ ❌ ⭕ ❓ ❗ ⚠️ 🆗 🆕 🔔")),
)

/** 기본으로 보여 줄 최근 이모지 (아직 고른 적이 없을 때) */
val DefaultRecentEmojis = listOf("😆", "🙂", "😐", "😢", "😴", "🥰")

/** 글자에서 첫 번째 이모지 한 개 (키보드로 직접 넣은 이모지용). 이모지가 아니면 null. */
fun firstEmoji(text: String): String? {
    val it = BreakIterator.getCharacterInstance()
    it.setText(text)
    var start = it.first()
    var end = it.next()
    while (end != BreakIterator.DONE) {
        val g = text.substring(start, end)
        val cp = g.codePointAt(0)
        val isEmoji = cp >= 0x1F000 || cp in 0x2600..0x27BF || cp in 0x2300..0x23FF || cp in 0x2B00..0x2BFF ||
            cp == 0x00A9 || cp == 0x00AE || cp in 0x2190..0x21FF || cp in 0x3030..0x303D || g.contains('️')
        if (isEmoji) return g
        start = end
        end = it.next()
    }
    return null
}

/**
 * 이모지 고르기: 위에 분류 탭(최근 사용 + 8가지), 아래 8칸 격자.
 * 맨 아래 칸에 키보드로 아무 이모지나 직접 넣을 수도 있어요.
 */
@Composable
fun EmojiPicker(selected: String?, recent: List<String>, look: Look, onPick: (String) -> Unit) {
    val recentList = recent.ifEmpty { DefaultRecentEmojis }
    var tab by rememberSaveable { mutableIntStateOf(if (recent.isEmpty()) 1 else 0) }
    var typed by remember { mutableStateOf("") }
    val list = if (tab == 0) recentList else EmojiCategories[tab - 1].list
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(look.fieldBg)
            .padding(10.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            (listOf("🕘" to "최근 사용") + EmojiCategories.map { it.icon to it.name }).forEachIndexed { i, (icon, name) ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (i == tab) A.Card else Color.Transparent)
                        .clickable { tab = i }
                        .semantics { contentDescription = name },
                ) {
                    Text(icon, fontSize = 20.sp)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (tab == 0) "최근 사용" else EmojiCategories[tab - 1].name,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = look.sub,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .height(200.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            list.chunked(8).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { em ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (em == selected) look.primary.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { onPick(em) },
                        ) {
                            Text(em, fontSize = 25.sp)
                        }
                    }
                    repeat(8 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("키보드로 넣기", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = look.sub)
            Spacer(Modifier.width(8.dp))
            HintField(
                value = typed,
                onValueChange = { v ->
                    val em = firstEmoji(v)
                    if (em != null) {
                        onPick(em)
                        typed = ""
                    } else {
                        typed = v
                    }
                },
                hint = "이모지 키보드에서 아무거나",
                textColor = look.text,
                hintColor = look.sub,
                cursorColor = look.primary,
                fontSize = 14,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(A.Card)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            )
        }
    }
}
