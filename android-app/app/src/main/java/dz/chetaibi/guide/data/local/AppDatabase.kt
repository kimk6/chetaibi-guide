package dz.chetaibi.guide.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CategoryEntity::class,
        PlaceEntity::class,
        ItineraryEntity::class,
        EventEntity::class,
        EmergencyContactEntity::class,
        HistoryEntryEntity::class,
        MunicipalityProfileEntity::class,
        MayorEntity::class,
        ArchivePhotoEntity::class,
        ThenAndNowEntity::class,
        AnnouncementEntity::class,
        DirectoryItemEntity::class,
        OnboardingSlideEntity::class,
        FavoriteEntity::class,
        PendingSubmissionEntity::class,
    ],
    version = 8,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun guideDao(): GuideDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE places ADD COLUMN mediaJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE history_entries ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS municipality_profile (
                        id TEXT NOT NULL PRIMARY KEY,
                        nameAr TEXT NOT NULL,
                        nameFr TEXT NOT NULL,
                        foundedNoteAr TEXT NOT NULL,
                        foundedNoteFr TEXT NOT NULL,
                        descriptionAr TEXT NOT NULL,
                        descriptionFr TEXT NOT NULL,
                        addressAr TEXT NOT NULL,
                        addressFr TEXT NOT NULL,
                        postalCode TEXT NOT NULL,
                        dairaAr TEXT NOT NULL,
                        dairaFr TEXT NOT NULL,
                        wilayaAr TEXT NOT NULL,
                        wilayaFr TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        email TEXT NOT NULL,
                        openingHoursAr TEXT NOT NULL,
                        openingHoursFr TEXT NOT NULL,
                        servicesJson TEXT NOT NULL,
                        heroImageUrl TEXT NOT NULL,
                        latitude REAL,
                        longitude REAL,
                        version INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS mayors (
                        id TEXT NOT NULL PRIMARY KEY,
                        nameAr TEXT NOT NULL,
                        nameFr TEXT NOT NULL,
                        periodAr TEXT NOT NULL,
                        periodFr TEXT NOT NULL,
                        isDec INTEGER NOT NULL,
                        isCurrent INTEGER NOT NULL,
                        photoUrl TEXT NOT NULL,
                        bioAr TEXT NOT NULL,
                        bioFr TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        version INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS archive_photos (
                        id TEXT NOT NULL PRIMARY KEY,
                        titleAr TEXT NOT NULL,
                        titleFr TEXT NOT NULL,
                        eraLabel TEXT NOT NULL,
                        yearLabel TEXT NOT NULL,
                        captionAr TEXT NOT NULL,
                        captionFr TEXT NOT NULL,
                        imageUrl TEXT NOT NULL,
                        creditNote TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        version INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS then_and_now (
                        id TEXT NOT NULL PRIMARY KEY,
                        titleAr TEXT NOT NULL,
                        titleFr TEXT NOT NULL,
                        descriptionAr TEXT NOT NULL,
                        descriptionFr TEXT NOT NULL,
                        oldYearLabel TEXT NOT NULL,
                        newYearLabel TEXT NOT NULL,
                        oldImageUrl TEXT NOT NULL,
                        newImageUrl TEXT NOT NULL,
                        placeId TEXT,
                        sortOrder INTEGER NOT NULL,
                        version INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS announcements (
                        id TEXT NOT NULL PRIMARY KEY,
                        titleAr TEXT NOT NULL,
                        titleFr TEXT NOT NULL,
                        kind TEXT NOT NULL,
                        imageUrl TEXT NOT NULL,
                        startsAt TEXT,
                        endsAt TEXT,
                        sortOrder INTEGER NOT NULL,
                        isPublished INTEGER NOT NULL,
                        version INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS directory_items (
                        id TEXT NOT NULL PRIMARY KEY,
                        nameAr TEXT NOT NULL,
                        nameFr TEXT NOT NULL,
                        category TEXT NOT NULL,
                        descriptionAr TEXT NOT NULL,
                        descriptionFr TEXT NOT NULL,
                        addressAr TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        openingHoursAr TEXT NOT NULL,
                        latitude REAL,
                        longitude REAL,
                        sortOrder INTEGER NOT NULL,
                        isPublished INTEGER NOT NULL,
                        version INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE itineraries ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS onboarding_slides (
                        id TEXT NOT NULL PRIMARY KEY,
                        badgeAr TEXT NOT NULL,
                        badgeFr TEXT NOT NULL,
                        titleAr TEXT NOT NULL,
                        titleFr TEXT NOT NULL,
                        bodyAr TEXT NOT NULL,
                        bodyFr TEXT NOT NULL,
                        imageUrl TEXT NOT NULL,
                        imageKey TEXT NOT NULL,
                        accentColor TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        isPublished INTEGER NOT NULL,
                        version INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE announcements ADD COLUMN createdAt TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE announcements ADD COLUMN imagesJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "chetaibi_guide.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8).build().also { instance = it }
            }
        }
    }
}
