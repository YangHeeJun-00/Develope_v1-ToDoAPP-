package com.example.todo.data

import android.content.Context
import org.json.JSONObject
import kotlin.math.hypot

/**
 * 우리나라 시·군 경계 지도 (assets/korea_map.json).
 * 경계 자료: 통계청(KOSTAT) 2018 시군구 경계, southkorea-maps 정리본. 군위군은 대구에 넣었어요.
 * 좌표는 가로 1000 기준의 정수이고, 점마다 앞 점과의 차이를 64글자 방식으로 줄여 저장했어요.
 */
class MapRegion(
    val id: String,
    /** 시·도 짧은 이름 (서울, 경기, 강원 …) */
    val prov: String,
    /** 지역 이름 (서울특별시, 강릉시 …) */
    val name: String,
    /** 지도에 쓰는 짧은 이름 (서울, 강릉 …) */
    val base: String,
    /** 특별시·광역시·세종처럼 한 칸짜리인지 */
    val city: Boolean,
    /** 경계 고리들: [x0, y0, x1, y1, …] */
    val rings: List<FloatArray>,
    /** 이름표 자리 */
    val cx: Float,
    val cy: Float,
    /** 감싸는 상자: minX, minY, maxX, maxY */
    val box: FloatArray,
    val area: Float,
) {
    /** 여행·일기 글에서 이 지역을 찾을 때 쓰는 이름들 */
    val keys: List<String> = listOf(base, name).distinct()

    fun matches(text: String?): Boolean = !text.isNullOrBlank() && keys.any { text.contains(it) }

    /** 점이 지역 안에 있는지 (짝홀 규칙) */
    fun contains(x: Float, y: Float): Boolean {
        if (x < box[0] - 1 || x > box[2] + 1 || y < box[1] - 1 || y > box[3] + 1) return false
        var inside = false
        for (r in rings) {
            val n = r.size / 2
            var j = n - 1
            for (i in 0 until n) {
                val xi = r[i * 2]; val yi = r[i * 2 + 1]
                val xj = r[j * 2]; val yj = r[j * 2 + 1]
                if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) inside = !inside
                j = i
            }
        }
        return inside
    }
}

class KoreaMap(
    val width: Float,
    val height: Float,
    /** 울릉도·독도 상자: x, y, w, h */
    val inset: FloatArray,
    val regions: List<MapRegion>,
    /** 시·도 경계 고리들 */
    val provinceRings: List<FloatArray>,
) {
    private val byId = regions.associateBy { it.id }
    fun region(id: String?): MapRegion? = if (id == null) null else byId[id]

    /** 지도 좌표 (x, y)를 누른 지역. 겹치면 더 작은 지역. 바로 위가 아니면 근처의 아주 작은 섬(독도, 작은 섬나라)을 찾아요 */
    fun hit(x: Float, y: Float): MapRegion? =
        regions.filter { it.contains(x, y) }.minByOrNull { it.area }
            ?: regions.filter { it.area < 120f }
                .map { it to hypot(it.cx - x, it.cy - y) }
                .filter { (_, d) -> d < 9f }
                .minByOrNull { (_, d) -> d }?.first

    /** 글(여행 이름, 장소)에 나온 지역들 */
    fun matching(text: String?): List<MapRegion> = regions.filter { it.matches(text) }

    companion object {
        /** 시·도 전체 이름 (도 아래 시·군에 붙여 보여요) */
        val ProvinceFull = mapOf(
            "경기" to "경기도", "강원" to "강원특별자치도", "충북" to "충청북도", "충남" to "충청남도",
            "전북" to "전북특별자치도", "전남" to "전라남도", "경북" to "경상북도", "경남" to "경상남도",
            "제주" to "제주특별자치도",
        )

        private val cache = HashMap<String, KoreaMap>()

        /** 지도 파일: korea_map.json(국내), world_map.json(세계), map_asia.json 등(대륙별 나라) */
        fun get(context: Context, asset: String = "korea_map.json"): KoreaMap = synchronized(this) {
            cache.getOrPut(asset) { load(context, asset) }
        }

        private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

        private fun decode(s: String): FloatArray {
            val out = ArrayList<Float>(s.length)
            var acc = 0
            var shift = 0
            var odd = false
            var x = 0
            var y = 0
            var dx = 0
            for (ch in s) {
                val v = ALPHABET.indexOf(ch)
                if (v < 0) continue
                acc = acc or ((v and 31) shl shift)
                if (v >= 32) {
                    shift += 5
                    continue
                }
                val value = if (acc and 1 == 1) -((acc + 1) shr 1) else acc shr 1
                acc = 0
                shift = 0
                if (!odd) {
                    dx = value
                    odd = true
                } else {
                    x += dx
                    y += value
                    out.add(x.toFloat())
                    out.add(y.toFloat())
                    odd = false
                }
            }
            return out.toFloatArray()
        }

        private fun load(context: Context, asset: String): KoreaMap {
            val text = context.assets.open(asset).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val o = JSONObject(text)
            val ins = o.getJSONArray("inset")
            val regions = ArrayList<MapRegion>()
            val ra = o.getJSONArray("regions")
            for (i in 0 until ra.length()) {
                val r = ra.getJSONObject(i)
                val id = r.getString("id")
                val name = r.getString("name")
                val city = !id.contains(':')
                val base = when {
                    r.has("base") -> r.getString("base")
                    city -> r.getString("short")
                    name.length > 2 -> name.removeSuffix("시").removeSuffix("군")
                    else -> name
                }
                val c = r.getJSONArray("c")
                val b = r.getJSONArray("b")
                regions += MapRegion(
                    id = id,
                    prov = r.getString("prov"),
                    name = name,
                    base = base,
                    city = city,
                    rings = r.getString("d").split(' ').map(::decode).filter { it.size >= 6 },
                    cx = c.getDouble(0).toFloat(),
                    cy = c.getDouble(1).toFloat(),
                    box = FloatArray(4) { b.getDouble(it).toFloat() },
                    area = r.getDouble("a").toFloat(),
                )
            }
            val provs = ArrayList<FloatArray>()
            val pa = o.getJSONArray("provs")
            for (i in 0 until pa.length()) {
                pa.getJSONObject(i).getString("d").split(' ').map(::decode).filter { it.size >= 6 }.forEach { provs += it }
            }
            return KoreaMap(
                width = o.getDouble("w").toFloat(),
                height = o.getDouble("h").toFloat(),
                inset = FloatArray(4) { ins.getDouble(it).toFloat() },
                regions = regions,
                provinceRings = provs,
            )
        }
    }
}
