package com.tonial.controlefinanceiro

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.tonial.controlefinanceiro.database.DatabaseHandler
import com.tonial.controlefinanceiro.entity.Contas
import com.tonial.controlefinanceiro.widget.WidgetUpdateWorker
import java.time.LocalDate

// Recebe um gasto de outro app (ex.: Mercadinho) e grava direto, sem abrir tela.
// Extras (texto): valor "64.73", data "yyyy-MM-dd", descricao, categoria, idExterno.
// Devolve RESULT_OK com status "added" ou "duplicate"; RESULT_CANCELED com status "invalid" se faltar dado.
class ImportarGastoActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val status = try {
            importar(intent)
        } catch (e: Exception) {
            "invalid"
        }
        when (status) {
            "added" -> Toast.makeText(applicationContext, "Gasto adicionado ao Controle Financeiro", Toast.LENGTH_SHORT).show()
            "duplicate" -> Toast.makeText(applicationContext, "Esse gasto já estava lançado", Toast.LENGTH_SHORT).show()
            else -> Toast.makeText(applicationContext, "Não foi possível lançar o gasto", Toast.LENGTH_SHORT).show()
        }
        setResult(if (status == "invalid") RESULT_CANCELED else RESULT_OK, Intent().putExtra("status", status))
        finish()
    }

    private fun importar(intent: Intent): String {
        val valor = intent.getStringExtra("valor")?.replace(',', '.')?.toDoubleOrNull()
        val data = intent.getStringExtra("data")?.let { LocalDate.parse(it) }
        val descricao = intent.getStringExtra("descricao")?.trim().orEmpty()
        val categoria = intent.getStringExtra("categoria")?.trim().takeUnless { it.isNullOrEmpty() } ?: "Mercado"
        val idExterno = intent.getStringExtra("idExterno")?.trim().orEmpty()
        if (valor == null || valor <= 0 || data == null || descricao.isEmpty() || idExterno.isEmpty()) return "invalid"

        val db = DatabaseHandler.getInstance(this)
        if (db.getContaImportada(idExterno) != null) return "duplicate"

        val categoriaId = db.getOuCriaCategoriaPerda(categoria)
        db.importarConta(
            Contas(0, descricao, valor, data, categoriaId, DatabaseHandler.TIPO_LANCAMENTO_NORMAL),
            idExterno
        )
        WidgetUpdateWorker.enqueue(applicationContext)
        return "added"
    }
}
