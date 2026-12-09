package com.example.todo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.todo.ui.theme.A

/** 동그라미 두 개를 위아래로 붙인 모양 (그림자와 바탕을 한 번에 두르려고) */
private val TwoCircles = GenericShape { size, _ ->
    val d = size.width
    addOval(Rect(0f, 0f, d, d))
    addOval(Rect(0f, d, d, d * 2))
}

/**
 * 오른쪽에 붙는 "맨 위로 / 맨 아래로" 버튼.
 * 목록이 스크롤될 만큼 길 때만 보이고, 더 갈 곳이 없는 쪽은 흐리게 보여요.
 * 키보드가 열려 있을 때는 입력줄을 가리지 않게 숨겨요.
 */
@Composable
fun ScrollJumpButtons(
    listState: LazyListState,
    tint: Color,
    border: Color,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val canUp by remember(listState) { derivedStateOf { listState.canScrollBackward } }
    val canDown by remember(listState) { derivedStateOf { listState.canScrollForward } }
    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    AnimatedVisibility(
        visible = (canUp || canDown) && !imeOpen,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Column(
            Modifier
                .shadow(8.dp, TwoCircles, ambientColor = tint.copy(alpha = 0.35f), spotColor = tint.copy(alpha = 0.35f))
                .background(A.Card, TwoCircles),
        ) {
            JumpCircle(IconPaths.TO_TOP, "맨 위로", canUp, tint, border) {
                scope.launch { listState.animateScrollToItem(0) }
            }
            JumpCircle(IconPaths.TO_BOTTOM, "맨 아래로", canDown, tint, border) {
                scope.launch {
                    val last = listState.layoutInfo.totalItemsCount - 1
                    if (last >= 0) listState.animateScrollToItem(last)
                }
            }
        }
    }
}

@Composable
private fun JumpCircle(
    path: String,
    label: String,
    enabled: Boolean,
    tint: Color,
    border: Color,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .border(1.dp, border, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        StrokeIcon(path, if (enabled) tint else tint.copy(alpha = 0.3f), 20.dp, strokeWidth = 2.4f)
    }
}
