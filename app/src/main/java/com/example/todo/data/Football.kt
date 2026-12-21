package com.example.todo.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * 축구 경기 하나 (실험실 T.0.0.1). 할 일(todoId)과 짝이에요: 할 일은 홈 목록·알람·달력을 맡고,
 * 이 줄은 팀·스코어·득점자·한줄평을 맡아요. 여행이 tripId로 할 일과 묶이는 것과 같은 방식.
 * 팀 이름은 한글로 저장하고, API 팀 id는 응원팀이 홈인지 원정인지 가르는 데 써요.
 */
@Entity(tableName = "matches", indices = [Index(value = ["todoId"], unique = true)])
data class Match(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val todoId: Long,
    /** football-data.org 경기 id (직접 만든 경기면 null) */
    val apiId: Long? = null,
    val homeId: Long? = null,
    val awayId: Long? = null,
    val home: String,
    val away: String,
    /** 라운드 (EPL 1~38) */
    val round: Int? = null,
    /** 킥오프 (밀리초) */
    val kickoff: Long,
    val homeScore: Int? = null,
    val awayScore: Int? = null,
    /** 득점자: 줄마다 한 명 (예: "손흥민 23'") */
    val scorers: String = "",
    /** 한줄평 */
    val review: String = "",
) {
    val hasScore: Boolean get() = homeScore != null && awayScore != null
    val scoreText: String? get() = if (hasScore) "$homeScore–$awayScore" else null
    val date: LocalDate get() = Instant.ofEpochMilli(kickoff).atZone(ZoneId.systemDefault()).toLocalDate()
    /**
     * 경기 요약 (T.0.0.9부터 득점자·한줄평을 한 칸으로). 예전에 따로 적은 득점자가 있으면 앞에 붙여 보여 줘요.
     * 새로 저장하면 review 칸에 요약이 들어가고 scorers는 비워요 (DB 구조는 그대로).
     */
    val summary: String get() = listOf(scorers.trim(), review.trim()).filter { it.isNotEmpty() }.joinToString("\n")

    /** 요약에서 득점 줄만 ("손흥민 23'", "케인 45+2분"처럼 숫자 뒤에 ' 나 분이 붙은 줄) */
    fun scorerList(): List<String> = summary.lines().map { it.trim() }
        .filter { it.isNotEmpty() && Regex("""\d+(\+\d+)?\s*['’분]""").containsMatchIn(it) }

    /** 시즌 시작 해 (8월~다음 해 7월을 한 시즌으로: 2025-08 ~ 2026-07 → 2025) */
    val season: Int get() = date.let { if (it.monthValue >= 8) it.year else it.year - 1 }

    /** 응원팀(teamId) 기준 득점 / 실점. 응원팀 경기가 아니거나 스코어가 없으면 null */
    fun goalsFor(teamId: Long): Pair<Int, Int>? {
        val h = homeScore ?: return null
        val a = awayScore ?: return null
        return when (teamId) {
            homeId -> h to a
            awayId -> a to h
            else -> null
        }
    }
}

@Dao
interface MatchDao {
    @Query("SELECT * FROM matches ORDER BY kickoff DESC")
    fun getMatches(): Flow<List<Match>>

    @Query("SELECT * FROM matches WHERE apiId IS NOT NULL AND (homeScore IS NULL OR awayScore IS NULL) AND kickoff < :before")
    suspend fun unfinished(before: Long): List<Match>

    @Insert
    suspend fun insert(match: Match): Long

    @Update
    suspend fun update(match: Match)

    @Query("UPDATE matches SET homeScore = :home, awayScore = :away WHERE id = :id")
    suspend fun setScore(id: Long, home: Int, away: Int)

    /** 경기와 짝인 할 일 id 전부 (통계·리마인더에서 뺄 때, 알람 다시 걸 때) */
    @Query("SELECT todoId FROM matches")
    suspend fun todoIds(): List<Long>

    @Query("DELETE FROM matches WHERE todoId = :todoId")
    suspend fun deleteByTodo(todoId: Long)
}

/** API에서 받은 경기 하나 (아직 할 일로 넣기 전) */
data class Fixture(
    val apiId: Long,
    val homeId: Long,
    val awayId: Long,
    val home: String,
    val away: String,
    val round: Int?,
    val kickoff: Long,
    val status: String,
    val homeScore: Int?,
    val awayScore: Int?,
) {
    val time: ZonedDateTime get() = Instant.ofEpochMilli(kickoff).atZone(ZoneId.systemDefault())
    val finished: Boolean get() = status == "FINISHED"
    /** 킥오프 시각이 아직 확정되지 않은 경기 (SCHEDULED: 날짜만 잡힘, TIMED: 시각 확정) */
    val timeTbd: Boolean get() = status == "SCHEDULED" || status == "POSTPONED"
}

/** 순위표 한 줄 */
data class Standing(
    val position: Int,
    val teamId: Long,
    val team: String,
    val played: Int,
    val won: Int,
    val draw: Int,
    val lost: Int,
    val goalsFor: Int,
    val goalsAgainst: Int,
    val points: Int,
) {
    val goalDiff: Int get() = goalsFor - goalsAgainst
}

/** EPL 팀 (API id, 한글 이름, 이모지). 목록에 없는 팀은 API의 짧은 영어 이름을 그대로 써요. */
data class EplTeam(val id: Long, val name: String, val emoji: String)

/**
 * EPL 팀 한글 이름표 (football-data.org 팀 id 기준).
 * 승격·강등으로 팀이 바뀌어도 API에서 받은 팀 목록을 쓰니 동작은 그대로고, 이름만 영어로 보여요.
 */
object EplNames {
    private val table = listOf(
        EplTeam(57, "아스널", "🔴"),
        EplTeam(58, "아스톤 빌라", "🟣"),
        EplTeam(1044, "본머스", "🍒"),
        EplTeam(402, "브렌트퍼드", "🐝"),
        EplTeam(397, "브라이턴", "🕊️"),
        EplTeam(328, "번리", "🟤"),
        EplTeam(61, "첼시", "🔵"),
        EplTeam(354, "크리스털 팰리스", "🦅"),
        EplTeam(62, "에버턴", "🔷"),
        EplTeam(63, "풀럼", "⚫"),
        EplTeam(341, "리즈", "⚪"),
        EplTeam(338, "레스터", "🦊"),
        EplTeam(64, "리버풀", "🔴"),
        EplTeam(65, "맨시티", "🩵"),
        EplTeam(66, "맨유", "👹"),
        EplTeam(67, "뉴캐슬", "⚫"),
        EplTeam(351, "노팅엄", "🌳"),
        EplTeam(340, "사우샘프턴", "😇"),
        EplTeam(71, "선덜랜드", "🐈‍⬛"),
        EplTeam(73, "토트넘", "⚪"),
        EplTeam(349, "입스위치", "🚜"),
        EplTeam(563, "웨스트햄", "⚒️"),
        EplTeam(76, "울버햄튼", "🐺"),
    ).associateBy { it.id }

    /** 2부에서 올라온 팀처럼 id 표에 없는 팀: API 영어 이름으로 찾아요 */
    private val byEnglish = mapOf(
        "Arsenal" to "아스널", "Aston Villa" to "아스톤 빌라", "Bournemouth" to "본머스", "Brentford" to "브렌트퍼드",
        "Brighton Hove" to "브라이턴", "Brighton" to "브라이턴", "Burnley" to "번리", "Chelsea" to "첼시",
        "Crystal Palace" to "크리스털 팰리스", "Everton" to "에버턴", "Fulham" to "풀럼", "Leeds United" to "리즈",
        "Leicester City" to "레스터", "Liverpool" to "리버풀", "Man City" to "맨시티", "Man United" to "맨유",
        "Newcastle" to "뉴캐슬", "Nottingham" to "노팅엄", "Southampton" to "사우샘프턴", "Sunderland" to "선덜랜드",
        "Tottenham" to "토트넘", "Ipswich Town" to "입스위치", "West Ham" to "웨스트햄", "Wolverhampton" to "울버햄튼",
        "Hull City" to "헐 시티", "Coventry City" to "코번트리", "Middlesbrough" to "미들즈브러",
        "Sheffield Utd" to "셰필드 유나이티드", "Sheffield United" to "셰필드 유나이티드", "Norwich" to "노리치",
        "Norwich City" to "노리치", "West Brom" to "웨스트브롬", "Watford" to "왓퍼드", "Luton Town" to "루턴",
        "Stoke City" to "스토크", "Millwall" to "밀월", "Derby County" to "더비", "Bristol City" to "브리스톨 시티",
        "Swansea" to "스완지", "Swansea City" to "스완지", "Blackburn" to "블랙번", "Preston" to "프레스턴",
        "QPR" to "QPR", "Portsmouth" to "포츠머스", "Wrexham" to "렉섬", "Charlton" to "찰턴", "Oxford United" to "옥스퍼드",
    )

    /** T.0.0.10: "Hull City AFC"·"Hull"처럼 꼬리말이 붙거나 줄어든 영어 이름도 한글로 */
    fun name(id: Long, fallback: String): String {
        table[id]?.let { return it.name }
        val en = fallback.trim()
        byEnglish[en]?.let { return it }
        val bare = en.replace(Regex("""\s+(AFC|FC)$"""), "").replace(Regex("""^(AFC|FC)\s+"""), "").trim()
        byEnglish[bare]?.let { return it }
        return byEnglish.entries.firstOrNull { (k, _) -> k.startsWith("$bare ") || bare.startsWith("$k ") }?.value ?: en
    }
    fun emoji(id: Long?): String = id?.let { table[it]?.emoji } ?: "⚽"
}

/**
 * 축구 설정: 응원팀(API id·이름)과 football-data.org API 키.
 * API 키는 백업 ZIP·계정·안드로이드 자동 백업 어디에도 올라가지 않도록 football_secret.xml에 따로 둬요.
 */
class FootballPrefs private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("football", Context.MODE_PRIVATE)

    /** 실험실에서 켰는지 (기본: 꺼짐). 꺼 두면 홈 메뉴·카드 스코어·결과 창·내 정보 카드가 숨고, 기록은 그대로 남아요 */
    private val _enabled = MutableStateFlow(prefs.getBoolean(KEY_ENABLED, false))
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    fun setEnabled(on: Boolean) {
        _enabled.value = on
        prefs.edit().putBoolean(KEY_ENABLED, on).apply()
    }

    /**
     * T.0.0.11: 경기 할 일을 달성률·연속 달성·리마인더에 셀지 (기본: 안 셈).
     * 꺼 두면 경기는 목록·달력에는 그대로 보이고, 숫자 계산에서만 빠져요.
     */
    private val _countInStats = MutableStateFlow(prefs.getBoolean(KEY_STATS, false))
    val countInStats: StateFlow<Boolean> = _countInStats.asStateFlow()

    fun setCountInStats(on: Boolean) {
        _countInStats.value = on
        prefs.edit().putBoolean(KEY_STATS, on).apply()
    }

    /**
     * T.0.0.11: API 키는 따로 떼어 둔 파일(football_secret.xml)에 둬요.
     * 이 파일은 안드로이드 자동 백업(구글 드라이브)과 기기 간 이전에서도 빠져요 (res/xml 백업 규칙).
     * 예전 버전에서 football.xml에 넣어 둔 키는 처음 열 때 옮기고 지워요.
     */
    private val secret = context.getSharedPreferences("football_secret", Context.MODE_PRIVATE).also { sp ->
        prefs.getString(KEY_API, null)?.let { old ->
            if (sp.getString(KEY_API, null).isNullOrEmpty()) sp.edit().putString(KEY_API, old).apply()
            prefs.edit().remove(KEY_API).apply()
        }
    }

    private val _apiKey = MutableStateFlow(secret.getString(KEY_API, "") ?: "")
    val apiKey: StateFlow<String> = _apiKey.asStateFlow()

    private val _teamId = MutableStateFlow(prefs.getLong(KEY_TEAM, 0L).takeIf { it != 0L })
    val teamId: StateFlow<Long?> = _teamId.asStateFlow()

    private val _teamName = MutableStateFlow(prefs.getString(KEY_TEAM_NAME, "") ?: "")
    val teamName: StateFlow<String> = _teamName.asStateFlow()

    fun setApiKey(key: String) {
        _apiKey.value = key.trim()
        secret.edit().putString(KEY_API, key.trim()).apply()
    }

    fun setTeam(id: Long, name: String) {
        _teamId.value = id
        _teamName.value = name
        prefs.edit().putLong(KEY_TEAM, id).putString(KEY_TEAM_NAME, name).apply()
    }

    companion object {
        private const val KEY_ENABLED = "lab_enabled"
        private const val KEY_API = "api_key"
        private const val KEY_STATS = "count_in_stats"
        private const val KEY_TEAM = "team_id"
        private const val KEY_TEAM_NAME = "team_name"

        @Volatile private var instance: FootballPrefs? = null
        fun get(context: Context): FootballPrefs =
            instance ?: synchronized(this) { instance ?: FootballPrefs(context.applicationContext).also { instance = it } }
    }
}

/**
 * football-data.org v4 (무료 등급: EPL 포함, 분당 10번). 스코어는 실시간이 아니라 조금 늦게 들어와요.
 * 모든 함수는 IO 스레드에서 돌고, 실패하면 이유를 담은 예외를 던져요.
 */
object FootballApi {
    private const val BASE = "https://api.football-data.org/v4"

    private fun get(path: String, key: String): JSONObject {
        if (key.isBlank()) error("API 키를 먼저 넣어 주세요")
        val conn = URL(BASE + path).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 15_000
        conn.setRequestProperty("X-Auth-Token", key)
        try {
            val code = conn.responseCode
            when (code) {
                200 -> return JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                400, 401, 403 -> error("API 키가 맞지 않거나 쓸 수 없는 자료예요 ($code)")
                429 -> error("잠깐 너무 자주 불렀어요. 1분 뒤에 다시 해 주세요")
                else -> error("축구 정보를 받지 못했어요 ($code)")
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun parse(m: JSONObject): Fixture {
        val home = m.getJSONObject("homeTeam")
        val away = m.getJSONObject("awayTeam")
        val full = m.optJSONObject("score")?.optJSONObject("fullTime")
        fun teamName(t: JSONObject): String {
            val id = t.optLong("id")
            val en = t.optString("shortName").takeIf { it.isNotBlank() && it != "null" } ?: t.optString("name")
            return EplNames.name(id, en)
        }
        fun score(k: String): Int? = full?.takeUnless { it.isNull(k) }?.optInt(k)
        return Fixture(
            apiId = m.getLong("id"),
            homeId = home.optLong("id"),
            awayId = away.optLong("id"),
            home = teamName(home),
            away = teamName(away),
            round = m.optInt("matchday").takeIf { it > 0 },
            kickoff = Instant.parse(m.getString("utcDate")).toEpochMilli(),
            status = m.optString("status"),
            homeScore = score("home"),
            awayScore = score("away"),
        )
    }

    /** EPL 팀 목록 (응원팀 고르기): (id, 한글 이름) 가나다순 */
    suspend fun teams(key: String): List<Pair<Long, String>> = withContext(Dispatchers.IO) {
        val arr = get("/competitions/PL/teams", key).getJSONArray("teams")
        (0 until arr.length()).map { i ->
            val t = arr.getJSONObject(i)
            val id = t.getLong("id")
            val en = t.optString("shortName").takeIf { it.isNotBlank() && it != "null" } ?: t.optString("name")
            id to EplNames.name(id, en)
        }.sortedBy { it.second }
    }

    /**
     * 응원팀의 다가오는 EPL 경기 (가까운 순, 최대 12경기).
     * 0.5.20: API의 limit은 가까운 경기부터 자르지 않아서(시즌 끝 쪽 경기만 왔어요) 남은 경기를 다 받아 앱에서 잘라요.
     */
    suspend fun upcoming(key: String, teamId: Long): List<Fixture> = withContext(Dispatchers.IO) {
        val arr = get("/teams/$teamId/matches?competitions=PL&status=SCHEDULED,TIMED,POSTPONED", key).getJSONArray("matches")
        val now = System.currentTimeMillis()
        (0 until arr.length()).map { parse(arr.getJSONObject(it)) }
            .filter { it.kickoff > now - 2 * 60 * 60 * 1000L }
            .sortedBy { it.kickoff }
            .take(12)
    }

    /** 응원팀의 이번 시즌 EPL 경기 전부 (지난 경기 + 남은 경기, 날짜순) */
    suspend fun season(key: String, teamId: Long): List<Fixture> = withContext(Dispatchers.IO) {
        val arr = get("/teams/$teamId/matches?competitions=PL", key).getJSONArray("matches")
        (0 until arr.length()).map { parse(arr.getJSONObject(it)) }.sortedBy { it.kickoff }
    }

    /** EPL 순위표 (전체 순위, 1위부터) */
    suspend fun standings(key: String): List<Standing> = withContext(Dispatchers.IO) {
        val groups = get("/competitions/PL/standings", key).getJSONArray("standings")
        val total = (0 until groups.length()).map { groups.getJSONObject(it) }
            .firstOrNull { it.optString("type") == "TOTAL" } ?: groups.getJSONObject(0)
        val table = total.getJSONArray("table")
        (0 until table.length()).map { i ->
            val row = table.getJSONObject(i)
            val t = row.getJSONObject("team")
            val id = t.optLong("id")
            val en = t.optString("shortName").takeIf { it.isNotBlank() && it != "null" } ?: t.optString("name")
            Standing(
                position = row.optInt("position"),
                teamId = id,
                team = EplNames.name(id, en),
                played = row.optInt("playedGames"),
                won = row.optInt("won"),
                draw = row.optInt("draw"),
                lost = row.optInt("lost"),
                goalsFor = row.optInt("goalsFor"),
                goalsAgainst = row.optInt("goalsAgainst"),
                points = row.optInt("points"),
            )
        }.sortedBy { it.position }
    }

    /** EPL 이번 시즌 전체 경기 (380경기, 날짜순). 축구 기록 > EPL 일정에서 라운드별로 보여 줘요 */
    suspend fun league(key: String): List<Fixture> = withContext(Dispatchers.IO) {
        val arr = get("/competitions/PL/matches", key).getJSONArray("matches")
        (0 until arr.length()).map { parse(arr.getJSONObject(it)) }.sortedBy { it.kickoff }
    }

    /** 경기 id들의 지금 상태 (스코어 채우기) */
    suspend fun matches(key: String, ids: List<Long>): List<Fixture> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val arr = get("/matches?ids=" + ids.joinToString(","), key).getJSONArray("matches")
        (0 until arr.length()).map { parse(arr.getJSONObject(it)) }
    }
}
