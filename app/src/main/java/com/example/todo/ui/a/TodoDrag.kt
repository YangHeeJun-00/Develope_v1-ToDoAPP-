package com.example.todo.ui.a

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 할 일 카드(그리고 카테고리 제목)를 꾹 눌러 끌어 옮기기.
 *
 * 목록의 묶음 부분을 한 줄로 펼친 순서(묶음 제목 키 "h-…"와 할 일 id)를 들고 있다가,
 * 끄는 카드의 가운데가 다른 카드나 묶음 제목을 넘으면 그 자리로 순서를 바꿔요.
 * 제목을 넘어 내려가면 그 묶음 맨 위, 올라가면 윗 묶음 맨 아래로 들어가요(= 카테고리 바꾸기).
 * 손을 놓으면 [onDrop]으로 최종 순서를 넘겨 저장하고, 저장된 목록이 올 때까지 그 순서를 계속 보여 줘요.
 *
 * 카테고리 제목을 꾹 눌러 끌면 카테고리 순서를 바꿔요. 끄는 동안 그 묶음의 할 일은 접어 두고,
 * 끄는 제목의 가운데가 다른 카테고리 제목의 가운데를 넘으면 그 묶음 앞/뒤로 자리를 바꿔요.
 * 손을 놓으면 [onGroupDrop]으로 제목 키 순서를 넘겨요. ("분류 없음"은 늘 맨 아래라 끌 수 없어요)
 */
@Stable
internal class TodoDragState(
    private val listState: LazyListState,
    private val scope: CoroutineScope,
    private val haptic: HapticFeedback,
    private val edgePx: Float,
    private val maxSpeedPx: Float,
) {
    /** 지금 끄는 할 일 */
    var draggingId by mutableStateOf<Long?>(null)
        private set

    /** 지금 끄는 카테고리 묶음의 제목 키 ("h-…") */
    var draggingGroup by mutableStateOf<String?>(null)
        private set

    /** 놓은 뒤 제자리로 스르륵 돌아가는 중인 칸 (할 일 id 또는 묶음 제목 키) */
    private var settlingKey by mutableStateOf<Any?>(null)

    /** 끄는 중인 칸 (할 일 id 또는 묶음 제목 키) */
    private val draggingKey: Any? get() = draggingId ?: draggingGroup

    val isDragging: Boolean get() = draggingKey != null

    /** 끄는 동안(그리고 저장된 목록이 올 때까지) 보여 줄 순서. null이면 DB 순서 그대로 */
    var order by mutableStateOf<List<Any>?>(null)
        private set

    /** 묶음을 끄는 동안(그리고 저장된 순서가 올 때까지) 보여 줄 카테고리 제목 키 순서. null이면 저장된 순서 그대로 */
    var groupOrder by mutableStateOf<List<String>?>(null)
        private set

    private var pointerY by mutableFloatStateOf(0f)
    private var settleOffset by mutableFloatStateOf(0f)
    private var lastOffset = 0f
    private var grab = 0f
    private var startOrder: List<Any> = emptyList()
    private var startGroupOrder: List<String> = emptyList()

    var onDrop: (order: List<Any>, movedId: Long) -> Unit = { _, _ -> }
    var onGroupDrop: (order: List<String>) -> Unit = {}

    /** 이 칸(할 일 id 또는 묶음 제목 키)이 떠 있는지 */
    fun isLifted(key: Any): Boolean = draggingKey == key || settlingKey == key

    /** 이 묶음을 끄는 중이라 할 일을 접어 둘지 */
    fun isFolded(groupKey: String): Boolean = draggingGroup == groupKey || settlingKey == groupKey

    /** 칸을 원래 자리에서 얼마나 옮겨 그릴지 (그리는 단계에서 읽어서 늘 최신 자리 기준) */
    fun offsetOf(key: Any): Float {
        if (settlingKey == key) return settleOffset
        if (draggingKey != key) return 0f
        val me = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return lastOffset
        lastOffset = pointerY - grab - me.offset
        return lastOffset
    }

    /** 꾹 누른 자리의 칸이 할 일이면 할 일을, 카테고리 제목이면 묶음을 끌기 시작해요 */
    fun start(y: Float, current: List<Any>, groups: List<String>): Boolean {
        val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { y >= it.offset && y < it.offset + it.size }
            ?: return false
        val key = item.key
        val isTodo = key is Long && key in current
        val isGroup = key is String && key in groups
        if (!isTodo && !isGroup) return false
        pointerY = y
        grab = y - item.offset
        lastOffset = 0f
        settlingKey = null
        if (isTodo) {
            startOrder = current
            order = current
            draggingId = key as Long
        } else {
            startGroupOrder = groups
            groupOrder = groups
            draggingGroup = key as String
        }
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        return true
    }

    fun move(y: Float) {
        pointerY = y
        update()
    }

    /**
     * 끄는 카드의 가운데가 다른 칸의 가운데를 넘으면 순서를 바꿔요.
     * (칸 높이가 달라도 바꾼 직후 되돌아가지 않도록 가운데끼리 비교)
     */
    fun update() {
        if (draggingGroup != null) {
            updateGroup()
            return
        }
        val id = draggingId ?: return
        val cur = order ?: return
        val info = listState.layoutInfo
        val me = info.visibleItemsInfo.firstOrNull { it.key == id } ?: return
        val middle = pointerY - grab + me.size / 2f
        val others = info.visibleItemsInfo.filter { it.key != id && it.key in cur }
        val below = others
            .filter { it.index > me.index && middle > it.offset + it.size / 2f }
            .maxByOrNull { it.index }
        val above = others
            .filter { it.index < me.index && middle < it.offset + it.size / 2f }
            .minByOrNull { it.index }
        val target = below ?: above ?: return
        val next = moved(cur, id, target.key, down = target === below) ?: return
        if (next == cur) return
        // 맨 위에 보이는 칸이 바뀌어도 화면이 따라 튀지 않게
        val first = listState.firstVisibleItemIndex
        if (me.index == first || target.index == first) {
            listState.requestScrollToItem(first, listState.firstVisibleItemScrollOffset)
        }
        order = next
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    /** 끄는 카테고리 제목의 가운데가 다른 카테고리 제목의 가운데를 넘으면 그 묶음 앞/뒤로 옮겨요 */
    private fun updateGroup() {
        val key = draggingGroup ?: return
        val cur = groupOrder ?: return
        val info = listState.layoutInfo
        val me = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return
        val middle = pointerY - grab + me.size / 2f
        val heads = info.visibleItemsInfo.filter { it.key != key && it.key in cur }
        val below = heads
            .filter { it.index > me.index && middle > it.offset + it.size / 2f }
            .maxByOrNull { it.index }
        val above = heads
            .filter { it.index < me.index && middle < it.offset + it.size / 2f }
            .minByOrNull { it.index }
        val target = below ?: above ?: return
        val next = cur.toMutableList()
        next.remove(key)
        val t = next.indexOf(target.key as? String ?: return)
        if (t < 0) return
        next.add(if (target === below) t + 1 else t, key)
        if (next == cur) return
        val first = listState.firstVisibleItemIndex
        if (me.index == first || target.index == first) {
            listState.requestScrollToItem(first, listState.firstVisibleItemScrollOffset)
        }
        groupOrder = next
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun end() {
        val key = draggingKey ?: return
        val from = offsetOf(key)
        val id = draggingId
        if (id != null) {
            val final = order
            draggingId = null
            if (final != null && final != startOrder) onDrop(final, id) else order = null
        } else {
            val final = groupOrder
            draggingGroup = null
            if (final != null && final != startGroupOrder) onGroupDrop(final) else groupOrder = null
        }
        settleOffset = from
        settlingKey = key
        scope.launch {
            animate(from, 0f, animationSpec = tween(180)) { v, _ -> settleOffset = v }
            if (settlingKey == key) settlingKey = null
        }
    }

    /** 저장된 목록이 왔으니 DB 순서로 돌아가요 (끄는 중이면 그대로) */
    fun clearPending() {
        if (draggingId == null) order = null
    }

    /** 저장된 카테고리 순서가 왔으니 그 순서로 돌아가요 (끄는 중이면 그대로) */
    fun clearGroupPending() {
        if (draggingGroup == null) groupOrder = null
    }

    /** 위·아래 끝 가까이 끌면 목록을 굴려요 */
    suspend fun autoScroll() {
        while (draggingKey != null) {
            withFrameNanos { }
            val h = listState.layoutInfo.viewportSize.height.toFloat()
            val y = pointerY
            val speed = when {
                y < edgePx -> -maxSpeedPx * ((edgePx - y) / edgePx).coerceIn(0f, 1f)
                y > h - edgePx -> maxSpeedPx * ((y - (h - edgePx)) / edgePx).coerceIn(0f, 1f)
                else -> 0f
            }
            if (speed != 0f) {
                listState.scrollBy(speed)
                update()
            }
        }
    }

    private companion object {
        /** id를 target 앞(올라갈 때)·뒤(내려갈 때)로. 제목을 넘으면 그 묶음 맨 위 / 윗 묶음 맨 아래 */
        fun moved(cur: List<Any>, id: Long, target: Any, down: Boolean): List<Any>? {
            val list = cur.toMutableList()
            list.remove(id)
            val t = list.indexOf(target)
            if (t < 0) return null
            when {
                target is Long -> list.add(if (down) t + 1 else t, id)
                down -> list.add(t + 1, id)
                t == 0 -> return null
                else -> list.add(t, id)
            }
            return list
        }
    }
}

@Composable
internal fun rememberTodoDrag(listState: LazyListState): TodoDragState {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val state = remember(listState) {
        with(density) { TodoDragState(listState, scope, haptic, edgePx = 90.dp.toPx(), maxSpeedPx = 22.dp.toPx()) }
    }
    val dragging = state.isDragging
    LaunchedEffect(dragging) {
        if (dragging) state.autoScroll()
    }
    return state
}

/**
 * 목록 전체에 다는 손가락 감지. 꾹 누르기 전에는 아무것도 가로채지 않아서 스크롤·누르기는 그대로고,
 * 꾹 누른 뒤부터는 손가락 움직임을 먼저 가져가서 목록 스크롤·카드 누르기가 일어나지 않아요.
 */
internal fun Modifier.todoDragContainer(
    state: TodoDragState,
    currentOrder: () -> List<Any>,
    currentGroups: () -> List<String>,
): Modifier =
    pointerInput(state) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val slop = viewConfiguration.touchSlop
            // 꾹 누르기 시간 안에 손을 떼거나 움직이면 보통 누르기·스크롤
            val released = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                var gone = false
                while (!gone) {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    val c = ev.changes.firstOrNull { it.id == down.id }
                    gone = c == null || !c.pressed || (c.position - down.position).getDistance() > slop
                }
                true
            }
            if (released != null) return@awaitEachGesture
            if (!state.start(down.position.y, currentOrder(), currentGroups())) return@awaitEachGesture
            try {
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                    c.consume()
                    if (!c.pressed) break
                    state.move(c.position.y)
                }
            } finally {
                state.end()
            }
        }
    }
