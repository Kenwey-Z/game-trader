package com.alejandro.gametrader.ui.componentes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Redeem
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alejandro.gametrader.recursos.Res
import com.alejandro.gametrader.recursos.emoticonos_animales
import com.alejandro.gametrader.recursos.emoticonos_caras
import com.alejandro.gametrader.recursos.emoticonos_gestos
import com.alejandro.gametrader.recursos.emoticonos_juegos
import com.alejandro.gametrader.recursos.emoticonos_objetos
import com.alejandro.gametrader.recursos.emoticonos_simbolos
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Un grupo del selector: su icono, su nombre (para la accesibilidad) y sus emoticonos
private class GrupoEmoticonos(val icono: ImageVector, val nombre: StringResource, val emoticonos: List<String>)

// Una selección de los emoticonos más usados, por grupos, incluidos los de videojuegos. No hace falta ninguna librería:
// los dibuja la fuente de emoticonos del sistema (Android, iOS y Windows tienen la suya)
private val GRUPOS = listOf(
    GrupoEmoticonos(
        Icons.Outlined.EmojiEmotions, Res.string.emoticonos_caras,
        ("😀 😃 😄 😁 😆 😅 😂 🤣 😊 😇 🙂 😉 😍 🥰 😘 😋 😛 😜 🤪 😎 🤩 🥳 🤔 🤨 😐 😑 😶 🙄 😏 😬 😌 😔 " +
            "😴 🤤 😷 🤒 🤯 😵 🥴 😕 😟 🙁 😮 😯 😲 😳 🥺 😢 😭 😱 😖 😣 😞 😓 😩 😫 🥱 😤 😡 🤬 😈 💀 🤡 👻 🤖").split(" "),
    ),
    GrupoEmoticonos(
        Icons.Outlined.ThumbUp, Res.string.emoticonos_gestos,
        ("👍 👎 👌 ✌️ 🤞 🤟 🤘 🤙 👋 🤚 ✋ 🖐️ 👏 🙌 🤝 🙏 💪 👀 🫶 🤷 🤦 🙋 🙈 🙉 🙊 " +
            "👉 👈 👆 👇 ☝️ ✍️ 💅").split(" "),
    ),
    GrupoEmoticonos(
        Icons.Outlined.SportsEsports, Res.string.emoticonos_juegos,
        ("🎮 🕹️ 👾 🎲 ♟️ 🧩 🃏 🎯 🏆 🥇 🥈 🥉 🏅 🎰 💾 💿 📀 📼 📺 🖥️ 💻 ⌨️ 🖱️ 🔋 🔌 " +
            "🍄 ⭐ 🌟 💎 🗡️ 🛡️ 🏰 🐉 🚀 🛸 🏎️ ⚽ 🏀").split(" "),
    ),
    GrupoEmoticonos(
        Icons.Outlined.Pets, Res.string.emoticonos_animales,
        ("🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🐔 🐧 🐦 🦉 🦄 🐝 🦋 🐢 🐍 🦖 🐙 🐬 🐳 " +
            "🌵 🌲 🌸 🌻 🍀 🍕 🍔 🍟 🌮 🍩 🍪 🎂 🍿 ☕ 🍺").split(" "),
    ),
    GrupoEmoticonos(
        Icons.Outlined.Redeem, Res.string.emoticonos_objetos,
        ("🎁 📦 📮 ✉️ 📱 📷 💡 🔦 🔧 🔨 🧰 🛒 💳 💰 💸 🏷️ 🧾 📍 🗺️ 🚚 🚗 🚲 ✈️ ⏰ ⌛ 📅 " +
            "🔑 🔒 🎉 🎊 🎈 🎵 🎧 🎤 📚 ✏️").split(" "),
    ),
    GrupoEmoticonos(
        Icons.Outlined.Favorite, Res.string.emoticonos_simbolos,
        ("❤️ 🧡 💛 💚 💙 💜 🖤 🤍 💔 💕 💯 ✨ 🔥 ⚡ 💥 💫 ✅ ❌ ❗ ❓ ⚠️ 🆕 🆗 🆒 🔝 " +
            "➡️ ⬅️ ⬆️ ⬇️ 🔄 ➕ ➖ 💬 💭 🔔").split(" "),
    ),
)

// Panel para elegir un emoticono: los grupos arriba y, debajo, los emoticonos del grupo elegido en una cuadrícula.
// Al tocar uno se llama a [alElegir] y el panel sigue abierto, para poder poner varios seguidos
@Composable
fun SelectorEmoticonos(alElegir: (String) -> Unit, modifier: Modifier = Modifier) {
    var grupo by rememberSaveable { mutableStateOf(0) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 3.dp,
    ) {
        Column(Modifier.padding(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                GRUPOS.forEachIndexed { indice, actual ->
                    val elegido = indice == grupo
                    IconButton(
                        onClick = { grupo = indice },
                        // El grupo elegido, con fondo y en el color principal; los demás, más apagados
                        colors = if (elegido) {
                            IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                    ) {
                        Icon(actual.icono, contentDescription = stringResource(actual.nombre))
                    }
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(44.dp),
                modifier = Modifier.fillMaxWidth().height(208.dp),
            ) {
                items(GRUPOS[grupo].emoticonos, key = { it }) { emoticono ->
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).clickable { alElegir(emoticono) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(emoticono, fontSize = 24.sp)
                    }
                }
            }
        }
    }
}
