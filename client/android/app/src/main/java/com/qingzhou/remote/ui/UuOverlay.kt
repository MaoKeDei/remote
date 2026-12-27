// 远控画面上的悬浮层：状态胶囊 + 悬浮球 + 控制中心。
//
// 视觉对齐 UU 远程 4.53 的「远控时」界面（黑 70% 浮层 + 品牌蓝选中态 +
// 圆角 16dp + 4 列九宫格），参数取自其对 APK 资源的还原报告：
//   black_alpha_70 = #B3000000，Brand1 = #3A7BFC，Brand3 = #DEF0FF
// 与 UU 的差别只在条目：这里只放本工程真实实现得了的功能，不放死按钮。

package com.qingzhou.remote.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardAlt
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qingzhou.remote.R
import kotlin.math.roundToInt

/** UU 远程远控层的设计 token，集中放这里，改风格只改一处。 */
internal object Uu {
    /** black_alpha_70：工具条/控制中心底色 */
    val panel = Color(0xB3000000)
    /** 悬浮球底色，比面板再透一点，避免压住画面 */
    val ball = Color(0x99000000)
    /** Brand1 主品牌蓝：选中态、主按钮 */
    val brand = Color(0xFF3A7BFC)
    /** Brand3 浅蓝底 */
    val brandSoft = Color(0xFFDEF0FF)
    /** 状态胶囊 */
    val chip = Color(0x66000000)
    val text = Color.White
    val textDim = Color(0xFFAEBDCF)
    val danger = Color(0xFFFF6B6B)
    val ok = Color(0xFF4ADE80)
    val warn = Color(0xFFFFC24B)
    const val Radius = 16
}

/** 控制中心的一个条目：图标 + 文字 + 实际动作。 */
internal class UuItem(
    val label: String,
    val icon: ImageVector? = null,
    val resId: Int? = null,
    val danger: Boolean = false,
    val active: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * 顶部连接状态胶囊：「信号良好 · 23 ms」。
 * 延迟分档和 UU 一致：<60 良好，<120 一般，其余偏弱；没有数据就说等待画面。
 */
@Composable
internal fun UuStatusChip(rtt: Int?, modifier: Modifier = Modifier) {
    val (label, dot) = when {
        rtt == null -> "正在建立画面" to Uu.warn
        rtt < 60 -> "信号良好 · $rtt ms" to Uu.ok
        rtt < 120 -> "信号一般 · $rtt ms" to Uu.warn
        else -> "信号偏弱 · $rtt ms" to Uu.danger
    }
    Row(
        modifier
            .clip(CircleShape)
            .background(Uu.chip)
            .border(1.dp, Color(0x26FFFFFF), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(dot))
        Text(label, color = Uu.text, fontSize = 12.sp)
    }
}

/**
 * 可拖动的悬浮球（收起态）。纵向拖动，位置由父组件持有，松手不用回弹。
 */
@Composable
internal fun UuFloatingBall(
    y: Float,
    onDrag: (Float) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .offset { IntOffset(0, y.roundToInt()) }
            .size(44.dp)
            .clip(CircleShape)
            .background(Uu.ball)
            .border(1.dp, Color(0x33FFFFFF), CircleShape)
            .clickable { onOpen() }
            .pointerInput(Unit) {
                detectDragGestures { change, amount ->
                    change.consume()
                    onDrag(amount.y)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.uu_ea),
            contentDescription = "展开控制中心",
            modifier = Modifier.size(22.dp),
            colorFilter = ColorFilter.tint(Uu.text),
            contentScale = ContentScale.Fit,
        )
    }
}

/**
 * 控制中心：从底部升起的一块半透明深色面板，4 列九宫格。
 * 与 UU 的区别：条目按本工程真实能力排布，没有灰掉的占位项。
 */
@Composable
internal fun UuControlCenter(
    visible: Boolean,
    title: String,
    subtitle: String,
    items: List<UuItem>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(tween(180)) { it } + fadeIn(tween(180)),
        exit = slideOutVertically(tween(150)) { it } + fadeOut(tween(150)),
        modifier = modifier,
    ) {
        Column(
            Modifier
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(Uu.Radius.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xCC000000), Uu.panel)),
                )
                .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(Uu.Radius.dp))
                .padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        title.ifBlank { "远程设备" },
                        color = Uu.text, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle.isNotBlank()) {
                        Text(subtitle, color = Uu.textDim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Text(
                    "收起", color = Uu.brandSoft, fontSize = 12.sp,
                    modifier = Modifier.clip(CircleShape).clickable { onDismiss() }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            items.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { item -> UuCell(item) }
                }
            }
        }
    }
}

@Composable
private fun UuCell(item: UuItem) {
    val tint = when {
        item.danger -> Uu.danger
        item.active -> Uu.brand
        else -> Uu.text
    }
    Column(
        Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { item.onClick() }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (item.active) Uu.brand.copy(alpha = 0.22f) else Color(0x14FFFFFF)),
            contentAlignment = Alignment.Center,
        ) {
            when {
                item.resId != null -> Image(
                    painter = painterResource(item.resId),
                    contentDescription = item.label,
                    modifier = Modifier.size(19.dp),
                    colorFilter = ColorFilter.tint(tint),
                    contentScale = ContentScale.Fit,
                )
                item.icon != null -> Icon(item.icon, item.label, tint = tint, modifier = Modifier.size(19.dp))
            }
        }
        Text(item.label, color = tint, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Center)
    }
}

/** 控制中心条目的默认排布，具体动作由 SessionScreen 注入。 */
@Composable
internal fun rememberUuItems(
    onKeyboard: () -> Unit,
    onSpecialKeys: () -> Unit,
    onVirtualMouse: () -> Unit,
    onDisplay: () -> Unit,
    onMetrics: () -> Unit,
    onSendFile: () -> Unit,
    onHideChrome: () -> Unit,
    onDisconnect: () -> Unit,
    virtualMouseOn: Boolean = false,
    metricsOn: Boolean = false,
    minimal: Boolean = false,
): List<UuItem> = remember(virtualMouseOn, metricsOn, minimal) {
    listOf(
        UuItem("键盘", icon = Icons.Default.Keyboard, onClick = onKeyboard),
        UuItem("特殊键", icon = Icons.Default.KeyboardAlt, onClick = onSpecialKeys),
        // UU 的「虚拟鼠标」：开启后滑动移动光标、轻点左键，与直接触摸二选一
        UuItem("虚拟鼠标", icon = Icons.Default.Mouse, active = virtualMouseOn, onClick = onVirtualMouse),
        UuItem("显示", resId = R.drawable.uu_lf, onClick = onDisplay),
        UuItem("仅观看", resId = R.drawable.uu_g0, active = minimal, onClick = onHideChrome),
        UuItem("实时指标", icon = Icons.Default.Speed, active = metricsOn, onClick = onMetrics),
        UuItem("传文件", icon = Icons.Default.UploadFile, onClick = onSendFile),
        UuItem("断开", icon = Icons.Default.PowerSettingsNew, danger = true, onClick = onDisconnect),
    )
}

/**
 * 虚拟鼠标的按键条：只在开了「虚拟鼠标」时出现，细条贴着底边，
 * 位置对齐 UU 的 ScreenMenuToolbar，不占画面中心。
 */
@Composable
internal fun UuMouseBar(
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onMiddle: () -> Unit,
    onScrollUp: () -> Unit,
    onScrollDown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .height(38.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(Uu.ball)
            .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(19.dp))
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        MouseBarKey("左键", onLeft)
        MouseBarKey("右键", onRight)
        MouseBarKey("中键", onMiddle)
        MouseBarKey("上滚", onScrollUp)
        MouseBarKey("下滚", onScrollDown)
    }
}

@Composable
private fun MouseBarKey(label: String, onClick: () -> Unit) {
    Text(
        label, color = Uu.text, fontSize = 12.5.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(15.dp))
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 7.dp),
    )
}

/** 底部系统操作条：返回 / 首页 / 多任务 / 声音（对齐 UU 的 ScreenMenuToolbar 位置）。 */
@Composable
internal fun UuNavStrip(modifier: Modifier = Modifier, onBack: () -> Unit, onHome: () -> Unit, onRecents: () -> Unit, onSound: () -> Unit) {
    Row(
        modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Uu.panel)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        NavGlyph("返回", R.drawable.uu_cq, onBack)
        NavGlyph("首页", R.drawable.uu_ea, onHome)
        NavGlyph("多任务", R.drawable.uu_g0, onRecents)
        NavGlyph("声音", R.drawable.uu_bz, onSound)
    }
}

@Composable
private fun NavGlyph(label: String, resId: Int, onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(resId),
            contentDescription = label,
            modifier = Modifier.size(18.dp),
            colorFilter = ColorFilter.tint(Uu.text),
            contentScale = ContentScale.Fit,
        )
    }
}
