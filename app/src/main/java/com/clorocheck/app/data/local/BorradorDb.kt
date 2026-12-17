package com.clorocheck.app.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.clorocheck.app.data.remote.MedicionRequest

data class Borrador(val id: Long, val granja: String, val punto: String, val nivel: Double)

/** Base local independiente de H2; cada consulta y escritura está limitada al dueño. */
class BorradorDb(context: Context) : SQLiteOpenHelper(context.applicationContext, "borradores.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE borradores (id INTEGER PRIMARY KEY AUTOINCREMENT, usuarioId INTEGER NOT NULL, granja TEXT NOT NULL, punto TEXT NOT NULL, nivel REAL NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    fun listar(usuario: Long): List<Borrador> = readableDatabase.query("borradores", null,
        "usuarioId = ?", arrayOf(usuario.toString()), null, null, "id DESC").use { cursor ->
        buildList {
            while (cursor.moveToNext()) add(Borrador(cursor.getLong(0), cursor.getString(2), cursor.getString(3), cursor.getDouble(4)))
        }
    }
    fun guardar(usuario: Long, id: Long?, datos: MedicionRequest) {
        val values = ContentValues().apply {
            put("usuarioId", usuario); put("granja", datos.granja); put("punto", datos.punto); put("nivel", datos.nivel)
        }
        if (id == null) writableDatabase.insertOrThrow("borradores", null, values)
        else check(writableDatabase.update("borradores", values, "id = ? AND usuarioId = ?", arrayOf(id.toString(), usuario.toString())) == 1) { "Borrador no encontrado" }
    }
    fun eliminar(usuario: Long, id: Long) {
        check(writableDatabase.delete("borradores", "id = ? AND usuarioId = ?", arrayOf(id.toString(), usuario.toString())) == 1) { "Borrador no encontrado" }
    }
}
