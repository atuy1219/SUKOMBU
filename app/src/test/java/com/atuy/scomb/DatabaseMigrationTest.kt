package com.atuy.scomb

import android.app.Application
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.atuy.scomb.data.db.AppDatabase
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DatabaseMigrationTest {
    @Test fun migrationPreservesExistingClassAndCreatesBulletinStateTable() {
        val context = RuntimeEnvironment.getApplication()
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE class_cell (classId TEXT NOT NULL, userNote TEXT)")
                        db.execSQL("INSERT INTO class_cell (classId, userNote) VALUES ('c1', 'memo')")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                }).build()
        )
        helper.use {
            val db = it.writableDatabase
            AppDatabase.MIGRATION_5_6.migrate(db)
            db.query("SELECT classId, userNote, customizedNumberOfCredit FROM class_cell").use { rows ->
                assertTrue(rows.moveToFirst())
                assertEquals("c1", rows.getString(0))
                assertEquals("memo", rows.getString(1))
                assertTrue(rows.isNull(2))
            }
            db.execSQL("INSERT INTO bulletin_state VALUES ('b1', 1, 0)")
            db.query("SELECT isRead, isLiked FROM bulletin_state WHERE bulletinId = 'b1'").use { rows ->
                assertTrue(rows.moveToFirst())
                assertEquals(1, rows.getInt(0))
                assertEquals(0, rows.getInt(1))
            }
        }
    }
}
