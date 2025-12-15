package com.app.taskmanager.db


import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException
import java.io.File
object Database {
    fun loadEnv(fileName: String = ".env"): Map<String, String> {
        val env = mutableMapOf<String, String>()
        File(fileName).forEachLine { line ->
            val cleanLine = line.trim()
            if (cleanLine.isNotEmpty() && !cleanLine.startsWith("#")) {
                val (key, value) = cleanLine.split("=", limit = 2)
                env[key] = value
            }
        }
        return env
    }

    // Χρήση
    val env = loadEnv()
    private val HOST = env["DB_HOST"]
    private val DB_NAME = env["DB_NAME"]
    private val PASSWORD = env["DB_PASSWORD"]
    private val USER = env["DB_USER"]
    private const val PORT = 5432



    private val URL = "jdbc:postgresql://$HOST:$PORT/$DB_NAME?sslmode=require"

    // Δημιουργία νέας σύνδεσης κάθε φορά
    fun getConnection(): Connection {
        return try {
            DriverManager.getConnection(URL, USER, PASSWORD).also {
               // println("New database connection created")
            }
        } catch (e: SQLException) {
            println(" SQL Error: ${e.message}")
            e.printStackTrace()
            throw RuntimeException("Cannot connect to PostgreSQL: ${e.message}", e)
        }
    }

    // Χρήση με auto-close
    fun <T> useConnection(block: (Connection) -> T): T {
        return getConnection().use { connection ->
            block(connection)
        }
    }
}