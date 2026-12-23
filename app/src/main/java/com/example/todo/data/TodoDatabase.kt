package com.example.todo.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Todo::class, Category::class, Subtask::class, Trip::class, Diary::class, RegionMark::class,
        Routine::class, RoutineLog::class, Match::class,
    ],
    version = 12,
    exportSchema = false,
)
abstract class TodoDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
    abstract fun recordDao(): RecordDao
    abstract fun routineDao(): RoutineDao
    abstract fun matchDao(): MatchDao

    companion object {
        @Volatile private var instance: TodoDatabase? = null

        private const val CREATE_CATEGORIES =
            "CREATE TABLE IF NOT EXISTS categories (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, colorIndex INTEGER NOT NULL)"

        /** 기본 카테고리 4개: 생활, 공부, 운동, 업무 */
        private const val INSERT_DEFAULT_CATEGORIES =
            "INSERT INTO categories (id, name, colorIndex) VALUES " +
                "(1, '생활', 0), (2, '공부', 1), (3, '운동', 2), (4, '업무', 3)"

        /** 0.0.0 → 0.1.0: 카테고리 표 추가, 할 일에 카테고리·별표 칸 추가. 기존 할 일은 "분류 없음". */
        private val MIGRATION_1_3 = object : Migration(1, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(CREATE_CATEGORIES)
                db.execSQL(INSERT_DEFAULT_CATEGORIES)
                db.execSQL("ALTER TABLE todos ADD COLUMN categoryId INTEGER")
                db.execSQL("ALTER TABLE todos ADD COLUMN starred INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * 이전 시험판(DB 2, 이모지 카테고리 글자) → 0.1.0.
         * 겹치는 카테고리는 새 카테고리로 옮기고, 나머지는 "분류 없음".
         */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(CREATE_CATEGORIES)
                db.execSQL(INSERT_DEFAULT_CATEGORIES)
                db.execSQL(
                    "CREATE TABLE todos_new (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, " +
                        "date INTEGER NOT NULL, isDone INTEGER NOT NULL, createdAt INTEGER NOT NULL, " +
                        "categoryId INTEGER, starred INTEGER NOT NULL DEFAULT 0)",
                )
                db.execSQL(
                    "INSERT INTO todos_new (id, title, date, isDone, createdAt, categoryId, starred) " +
                        "SELECT id, title, date, isDone, createdAt, " +
                        "CASE category WHEN 'PERSONAL' THEN 1 WHEN 'STUDY' THEN 2 " +
                        "WHEN 'HEALTH' THEN 3 WHEN 'WORK' THEN 4 ELSE NULL END, 0 FROM todos",
                )
                db.execSQL("DROP TABLE todos")
                db.execSQL("ALTER TABLE todos_new RENAME TO todos")
            }
        }

        /** 빌드 2 → 3: 할 일에 메모 칸 추가 (1.0·시험판은 1→3, 2→3 다음에 이어서 실행됩니다) */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE todos ADD COLUMN memo TEXT NOT NULL DEFAULT ''")
            }
        }

        /** 0.1.0 → 0.2.0: 알람·인증 사진 칸, 하위 할 일 표 추가 */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE todos ADD COLUMN alarmMinute INTEGER")
                db.execSQL("ALTER TABLE todos ADD COLUMN photo TEXT")
                db.execSQL("ALTER TABLE todos ADD COLUMN photoAt INTEGER")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS subtasks (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, todoId INTEGER NOT NULL, " +
                        "title TEXT NOT NULL, isDone INTEGER NOT NULL, position INTEGER NOT NULL, " +
                        "FOREIGN KEY(todoId) REFERENCES todos(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_subtasks_todoId ON subtasks (todoId)"
                )
            }
        }

        /** 0.2.1 → 새 버전: 여행·일기·지도 표 추가, 할 일에 여행 칸 추가 */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE todos ADD COLUMN tripId INTEGER")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS trips (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, " +
                        "startDay INTEGER NOT NULL, endDay INTEGER NOT NULL, colorIndex INTEGER NOT NULL, " +
                        "createdAt INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS diaries (" +
                        "day INTEGER PRIMARY KEY NOT NULL, emoji TEXT, text TEXT NOT NULL DEFAULT '', " +
                        "places TEXT NOT NULL DEFAULT '', updatedAt INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS regions (" +
                        "regionId TEXT PRIMARY KEY NOT NULL, color INTEGER NOT NULL, " +
                        "mode TEXT NOT NULL DEFAULT 'color', photos TEXT NOT NULL DEFAULT '', " +
                        "cover INTEGER NOT NULL DEFAULT 0, memo TEXT NOT NULL DEFAULT '', paintedAt INTEGER NOT NULL)",
                )
            }
        }

        /** 1.3.x → 0.4.0: 할 일 순서 칸. 예전 순서(중요 표시 먼저, 그다음 추가한 순서)를 그대로 옮겨 담아요. */
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE todos ADD COLUMN position INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE todos SET position = createdAt - CASE WHEN starred THEN 1000000000000000 ELSE 0 END")
            }
        }

        /** 0.5.7 → 0.5.8: 캘린더 전용 일정 칸 (기존 할 일은 모두 홈 할 일) */
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE todos ADD COLUMN calendarOnly INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** 0.5.8 → 0.5.9: 소요 시간·루틴 칸, 루틴 표 */
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE todos ADD COLUMN durationMinutes INTEGER")
                db.execSQL("ALTER TABLE todos ADD COLUMN routineId INTEGER")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS routines (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, categoryId INTEGER, " +
                        "days INTEGER NOT NULL, alarmMinute INTEGER, startDay INTEGER NOT NULL, createdAt INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS routine_log (" +
                        "routineId INTEGER NOT NULL, day INTEGER NOT NULL, PRIMARY KEY(routineId, day))",
                )
            }
        }

        /** 0.5.15 → 0.5.16: 루틴 기간(마지막 날). 기존 루틴은 오늘부터 한 달로 정해 둬요 */
        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val end = java.time.LocalDate.now().plusMonths(1).toEpochDay()
                db.execSQL("ALTER TABLE routines ADD COLUMN endDay INTEGER NOT NULL DEFAULT $end")
            }
        }

        /** 0.5.18 → 0.5.19: 축구 경기 표 (할 일과 todoId로 짝) */
        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS matches (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, todoId INTEGER NOT NULL, apiId INTEGER, " +
                        "homeId INTEGER, awayId INTEGER, home TEXT NOT NULL, away TEXT NOT NULL, round INTEGER, " +
                        "kickoff INTEGER NOT NULL, homeScore INTEGER, awayScore INTEGER, " +
                        "scorers TEXT NOT NULL, review TEXT NOT NULL)",
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_matches_todoId ON matches (todoId)")
            }
        }

        /** 0.5.23 → 0.5.24: 보관함 칸 (날짜 없이 모아 둔 할 일) */
        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE todos ADD COLUMN archived INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** 처음 설치할 때도 기본 카테고리를 넣어 둡니다. */
        private val seedOnCreate = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(INSERT_DEFAULT_CATEGORIES)
            }
        }

        /** 백업 복원: DB 파일을 바꿔 넣기 전에 닫아요 (복원 뒤에는 앱을 다시 시작해요) */
        fun closeForRestore() = synchronized(this) {
            instance?.close()
            instance = null
        }

        /** 앱 전체에서 DB를 하나만 만들어 같이 쓰도록 합니다(싱글톤). */
        fun get(context: Context): TodoDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TodoDatabase::class.java,
                    "todo.db",
                ).addMigrations(MIGRATION_1_3, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12)
                    .addCallback(seedOnCreate)
                    .build().also { instance = it }
            }
    }
}
