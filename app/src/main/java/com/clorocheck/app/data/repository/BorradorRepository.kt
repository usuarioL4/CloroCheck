package com.clorocheck.app.data.repository

import com.clorocheck.app.data.local.BorradorDb
import com.clorocheck.app.data.local.Borrador
import com.clorocheck.app.data.remote.MedicionRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface FuenteBorradores {
    suspend fun listar(usuario: Long): List<Borrador>
    suspend fun guardar(usuario: Long, id: Long?, datos: MedicionRequest)
    suspend fun eliminar(usuario: Long, id: Long)
}
class BorradorRepository(private val db: BorradorDb) : FuenteBorradores {
    override suspend fun listar(usuario: Long) = withContext(Dispatchers.IO) { db.listar(usuario) }
    override suspend fun guardar(usuario: Long, id: Long?, datos: MedicionRequest) = withContext(Dispatchers.IO) { db.guardar(usuario, id, datos) }
    override suspend fun eliminar(usuario: Long, id: Long) = withContext(Dispatchers.IO) { db.eliminar(usuario, id) }
}
