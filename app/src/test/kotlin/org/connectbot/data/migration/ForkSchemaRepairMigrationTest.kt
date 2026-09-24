/*
 * ConnectBot: simple, powerful, open-source SSH client for Android
 * Copyright 2026 Kenny Root
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.connectbot.data.migration

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.connectbot.data.ConnectBotDatabase
import org.connectbot.data.entity.AutomationActionType
import org.connectbot.data.sync.SyncDatabase
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * Databases written by this fork's own builds, which added post_login_wait_for to hosts as
 * version 9 and later version 10, before upstream took those numbers for other columns.
 */
@RunWith(RobolectricTestRunner::class)
class ForkSchemaRepairMigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "fork-schema-repair-migration"

    @Before
    fun setUp() {
        context.deleteDatabase(name)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(name)
    }

    @Test
    fun forkVersion10LosesItsColumnAndGainsMosh() = runTest {
        // The fork's version 10 was upstream's version 9 plus post_login_wait_for
        createForkDatabase(schemaVersion = 9, version = 10) { db ->
            db.execSQL("INSERT INTO profiles (name, inline_images) VALUES ('Existing', 'on')")
        }

        val database = openDatabase()
        try {
            val host = database.hostDao().getAll().single()
            assertEquals(0, host.moshPort)
            assertNull(host.moshServer)
            // Upstream's version 21 stores the automatic en_US.UTF-8 default as an empty string
            assertEquals("", host.locale)
            assertNull(host.postLogin)
            val action = database.automationActionDao().getByHost(host.id).single()
            assertEquals(AutomationActionType.SEND_TEXT, action.type)
            assertEquals("uptime", action.text)
            assertEquals("on", database.profileDao().getAll().single().inlineImages)
            // Rebuilding hosts must not cascade into the rows that point at it
            assertEquals("forward", database.portForwardDao().getByHost(host.id).single().nickname)
            assertEquals("box.example", database.knownHostDao().getByHostId(host.id).single().hostname)
        } finally {
            database.close()
        }
    }

    @Test
    fun forkVersion9AlsoGainsInlineImages() = runTest {
        // The fork's version 9 was version 8 plus post_login_wait_for, without upstream's
        // inline_images
        createForkDatabase(schemaVersion = 8, version = 9) { db ->
            db.execSQL("INSERT INTO profiles (name) VALUES ('Existing')")
        }

        val database = openDatabase()
        try {
            val host = database.hostDao().getAll().single()
            assertEquals("uptime", database.automationActionDao().getByHost(host.id).single().text)
            assertEquals("ask", database.profileDao().getAll().single().inlineImages)
        } finally {
            database.close()
        }
    }

    /**
     * Creates the tables of upstream's exported schema [schemaVersion] plus the fork's
     * post_login_wait_for column, with one host using both post-login columns and owning a port
     * forward and a known host key, and stamps the database as [version].
     */
    private fun createForkDatabase(schemaVersion: Int, version: Int, populate: (SQLiteDatabase) -> Unit) {
        val schema = JSONObject(File("schemas/org.connectbot.data.ConnectBotDatabase/$schemaVersion.json").readText())
            .getJSONObject("database")
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.getJSONArray("indices")
                for (j in 0 until indices.length()) {
                    db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            db.execSQL("ALTER TABLE `hosts` ADD COLUMN `post_login_wait_for` TEXT")
            db.execSQL(
                "INSERT INTO hosts (nickname, protocol, username, hostname, port, last_connect, use_keys, " +
                    "post_login, post_login_wait_for, pubkey_id, want_session, compression, stay_connected, " +
                    "quick_disconnect, scrollback_lines, use_ctrl_alt_as_meta_key) " +
                    "VALUES ('box', 'ssh', 'user', 'box.example', 22, 0, 1, 'uptime', '$ ', -1, 1, 0, 0, 0, 140, 0)",
            )
            db.execSQL("INSERT INTO port_forwards (host_id, nickname, type, source_port, dest_port) VALUES (1, 'forward', 'local', 8080, 80)")
            db.execSQL("INSERT INTO known_hosts (host_id, hostname, port, host_key_algo, host_key) VALUES (1, 'box.example', 22, 'ssh-ed25519', x'00')")
            populate(db)
            db.version = version
        }
    }

    // The migrations the app's own builder is given
    private fun openDatabase(): ConnectBotDatabase = Room.databaseBuilder(context, ConnectBotDatabase::class.java, name)
        .openHelperFactory(SyncDatabase.openHelperFactory)
        .addMigrations(
            ConnectBotDatabase.MIGRATION_4_5,
            ConnectBotDatabase.MIGRATION_10_11,
            ConnectBotDatabase.MIGRATION_14_15,
            ConnectBotDatabase.MIGRATION_19_20,
        )
        .build()
}
