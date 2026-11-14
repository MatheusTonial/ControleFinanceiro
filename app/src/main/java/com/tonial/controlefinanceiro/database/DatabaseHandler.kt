package com.tonial.controlefinanceiro.database

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.tonial.controlefinanceiro.entity.Categorias
import com.tonial.controlefinanceiro.entity.Contas
import com.tonial.controlefinanceiro.entity.TipoCategoria
import com.tonial.controlefinanceiro.entity.CategoriaMaisGasta
import com.tonial.controlefinanceiro.entity.GastoMensal
import com.tonial.controlefinanceiro.entity.UltimoLancamento
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

// Classe de acesso ao banco de dados SQLite do aplicativo.
class DatabaseHandler private constructor(context: Context) : 
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "bdfile.sqlite"

        // A versão do banco de dados foi incrementada para 7 para adicionar o limite de lançamentos da categoria.
        private const val DATABASE_VERSION = 7

        // Constantes para o tipo de lançamento.
        const val TIPO_LANCAMENTO_UNICO = "unico"
        const val TIPO_LANCAMENTO_RECORRENTE = "recorrente"
        const val TIPO_LANCAMENTO_NORMAL = ""

        @Volatile
        private var INSTANCE: DatabaseHandler? = null

        // Garante que apenas uma instância do DatabaseHandler seja criada (Singleton).
        fun getInstance(context: Context): DatabaseHandler {
            return INSTANCE ?: synchronized(this) {
                val instance = DatabaseHandler(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }

        // Tabela Categorias
        private const val TABLE_CATEGORIAS = "categorias"
        private const val KEY_ID_CATEGORIA = "_id"
        private const val KEY_DESCRICAO_CATEGORIA = "descricao"
        private const val KEY_TIPO_CATEGORIA = "tipo"
        private const val KEY_ORDEM_CATEGORIA = "ordem"
        private const val KEY_LIMITE_CATEGORIA = "limite_lancamentos"

        // Tabela Contas
        private const val TABLE_CONTAS = "contas"
        private const val KEY_ID_CONTA = "_id"
        private const val KEY_DESCRICAO_CONTA = "descricao"
        private const val KEY_VALOR_CONTA = "valor"
        private const val KEY_DATA_CONTA = "data"
        private const val KEY_CATEGORIA_CONTA = "categoria_id"
        private const val KEY_TIPO_LANCAMENTO = "tipo_lancamento"
        
        // Tabela de gastos recorrentes
        private const val TABLE_GASTOS_RECORRENTES = "gastos_recorrentes"
    }

    // Cria as tabelas do banco de dados na primeira execução.
    override fun onCreate(db: SQLiteDatabase?) {
        val createCategoriaTable = "CREATE TABLE $TABLE_CATEGORIAS(" +
                "$KEY_ID_CATEGORIA INTEGER PRIMARY KEY AUTOINCREMENT," +
                "$KEY_DESCRICAO_CATEGORIA TEXT," +
                "$KEY_TIPO_CATEGORIA TEXT," +
                "$KEY_ORDEM_CATEGORIA INTEGER," +
                "$KEY_LIMITE_CATEGORIA INTEGER)"
        db?.execSQL(createCategoriaTable)

        // Inseri algumas categorias iniciais para perda.
        db?.execSQL("INSERT INTO $TABLE_CATEGORIAS ($KEY_DESCRICAO_CATEGORIA, $KEY_TIPO_CATEGORIA, $KEY_ORDEM_CATEGORIA) VALUES ('Mercado', 'Perda', 0)")
        db?.execSQL("INSERT INTO $TABLE_CATEGORIAS ($KEY_DESCRICAO_CATEGORIA, $KEY_TIPO_CATEGORIA, $KEY_ORDEM_CATEGORIA) VALUES ('Alimentação', 'Perda', 1)")
        db?.execSQL("INSERT INTO $TABLE_CATEGORIAS ($KEY_DESCRICAO_CATEGORIA, $KEY_TIPO_CATEGORIA, $KEY_ORDEM_CATEGORIA) VALUES ('Assinaturas', 'Perda', 2)")
        db?.execSQL("INSERT INTO $TABLE_CATEGORIAS ($KEY_DESCRICAO_CATEGORIA, $KEY_TIPO_CATEGORIA, $KEY_ORDEM_CATEGORIA) VALUES ('Condominio', 'Perda', 3)")
        db?.execSQL("INSERT INTO $TABLE_CATEGORIAS ($KEY_DESCRICAO_CATEGORIA, $KEY_TIPO_CATEGORIA, $KEY_ORDEM_CATEGORIA) VALUES ('Internet', 'Perda', 4)")
        db?.execSQL("INSERT INTO $TABLE_CATEGORIAS ($KEY_DESCRICAO_CATEGORIA, $KEY_TIPO_CATEGORIA, $KEY_ORDEM_CATEGORIA) VALUES ('Lazer', 'Perda', 5)")
        db?.execSQL("INSERT INTO $TABLE_CATEGORIAS ($KEY_DESCRICAO_CATEGORIA, $KEY_TIPO_CATEGORIA, $KEY_ORDEM_CATEGORIA) VALUES ('Luz', 'Perda', 6)")
        db?.execSQL("INSERT INTO $TABLE_CATEGORIAS ($KEY_DESCRICAO_CATEGORIA, $KEY_TIPO_CATEGORIA, $KEY_ORDEM_CATEGORIA) VALUES ('Saúde', 'Perda', 8)")
        db?.execSQL("INSERT INTO $TABLE_CATEGORIAS ($KEY_DESCRICAO_CATEGORIA, $KEY_TIPO_CATEGORIA, $KEY_ORDEM_CATEGORIA) VALUES ('Transporte', 'Perda', 9)")
        db?.execSQL("INSERT INTO $TABLE_CATEGORIAS ($KEY_DESCRICAO_CATEGORIA, $KEY_TIPO_CATEGORIA, $KEY_ORDEM_CATEGORIA) VALUES ('Outros', 'Perda', 11)")


        val createContaTable = "CREATE TABLE $TABLE_CONTAS(" +
                "$KEY_ID_CONTA INTEGER PRIMARY KEY AUTOINCREMENT," +
                "$KEY_DESCRICAO_CONTA TEXT," +
                "$KEY_VALOR_CONTA REAL," +
                "$KEY_DATA_CONTA TEXT," +
                "$KEY_CATEGORIA_CONTA INTEGER," +
                // Adiciona a nova coluna KEY_TIPO_LANCAMENTO na criação da tabela.
                "$KEY_TIPO_LANCAMENTO TEXT," +
                "FOREIGN KEY($KEY_CATEGORIA_CONTA) REFERENCES $TABLE_CATEGORIAS($KEY_ID_CATEGORIA))"
        db?.execSQL(createContaTable)
        
        // Cria a tabela de gastos recorrentes.
        val createGastosRecorrentesTable = "CREATE TABLE $TABLE_GASTOS_RECORRENTES(" +
                "$KEY_ID_CONTA INTEGER PRIMARY KEY AUTOINCREMENT," +
                "$KEY_DESCRICAO_CONTA TEXT," +
                "$KEY_VALOR_CONTA REAL," +
                "$KEY_DATA_CONTA TEXT," +
                "$KEY_CATEGORIA_CONTA INTEGER," +
                "$KEY_TIPO_LANCAMENTO TEXT," +
                "FOREIGN KEY($KEY_CATEGORIA_CONTA) REFERENCES $TABLE_CATEGORIAS($KEY_ID_CATEGORIA))"
        db?.execSQL(createGastosRecorrentesTable)
    }

    // O onOpen é chamado toda vez que o banco de dados é aberto.
    // Usamos este método para garantir que o schema do banco de dados esteja sempre correto, mesmo após restaurar um backup antigo.
    override fun onOpen(db: SQLiteDatabase?) {
        super.onOpen(db)
        db?.let {
            // Verifica se a coluna tipo_lancamento existe na tabela contas.
            var columnExists = false
            val cursor = it.rawQuery("SELECT * FROM $TABLE_CONTAS LIMIT 0", null)
            cursor?.use { c ->
                columnExists = c.getColumnIndex(KEY_TIPO_LANCAMENTO) != -1
            }

            // Se a coluna não existir, ela é adicionada.
            if (!columnExists) {
                it.execSQL("ALTER TABLE $TABLE_CONTAS ADD COLUMN $KEY_TIPO_LANCAMENTO TEXT;")
            }

            // Gastos recebidos de outros apps (ex.: Mercadinho). Tabela só aditiva, também cobre backups antigos.
            it.execSQL("CREATE TABLE IF NOT EXISTS importacoes(id_externo TEXT PRIMARY KEY, conta_id INTEGER, criado_em TEXT)")
        }
    }

    // Retorna o id da conta já importada com esse id externo, se ela ainda existir.
    fun getContaImportada(idExterno: String): Long? {
        val db = this.readableDatabase
        db.rawQuery(
            "SELECT i.conta_id FROM importacoes i JOIN $TABLE_CONTAS c ON c.$KEY_ID_CONTA = i.conta_id WHERE i.id_externo = ?",
            arrayOf(idExterno)
        ).use { c -> return if (c.moveToFirst()) c.getLong(0) else null }
    }

    // Grava o lançamento e o vínculo com o id externo numa só transação.
    fun importarConta(conta: Contas, idExterno: String): Long {
        val db = this.writableDatabase
        db.beginTransaction()
        try {
            val id = addConta(conta)
            db.execSQL(
                "INSERT OR REPLACE INTO importacoes(id_externo, conta_id, criado_em) VALUES (?, ?, ?)",
                arrayOf<Any>(idExterno, id, java.time.LocalDateTime.now().toString())
            )
            db.setTransactionSuccessful()
            return id
        } finally {
            db.endTransaction()
        }
    }

    // Procura a categoria de perda pelo nome (sem diferenciar maiúsculas) ou cria no fim da lista.
    fun getOuCriaCategoriaPerda(nome: String): Long {
        val existentes = getAllCategorias()
        existentes.firstOrNull { it.tipo == TipoCategoria.Perda && it.descricao.trim().equals(nome, ignoreCase = true) }
            ?.let { return it._id }
        val ordem = (existentes.maxOfOrNull { it.ordem } ?: -1) + 1
        return addCategoria(Categorias(0, nome, TipoCategoria.Perda, ordem))
    }

    // Executa migrações do banco de dados ao atualizar a versão.
    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int ) {
        // Para versões anteriores a 4, garante que a coluna tipo_lancamento seja adicionada de forma segura.
        if (oldVersion < 4) {
            // Verifica se a coluna tipo_lancamento existe antes de tentar adicioná-la para evitar erros.
            var columnExists = false
            val cursor = db?.rawQuery("SELECT * FROM $TABLE_CONTAS LIMIT 0", null)
            cursor?.use {
                columnExists = it.getColumnIndex(KEY_TIPO_LANCAMENTO) != -1
            }
            if (!columnExists) {
                db?.execSQL("ALTER TABLE $TABLE_CONTAS ADD COLUMN $KEY_TIPO_LANCAMENTO TEXT;")
            }
        }
        if (oldVersion < 5) {
            // Para remover a coluna idRecorrente, fazemos o seguinte:
            // 1. Renomeia a tabela antiga.
            db?.execSQL("ALTER TABLE $TABLE_CONTAS RENAME TO ${TABLE_CONTAS}_old")

            // 2. Cria a nova tabela sem idRecorrente.
            val createContaTable = "CREATE TABLE $TABLE_CONTAS(" +
                    "$KEY_ID_CONTA INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "$KEY_DESCRICAO_CONTA TEXT," +
                    "$KEY_VALOR_CONTA REAL," +
                    "$KEY_DATA_CONTA TEXT," +
                    "$KEY_CATEGORIA_CONTA INTEGER," +
                    "$KEY_TIPO_LANCAMENTO TEXT," +
                    "FOREIGN KEY($KEY_CATEGORIA_CONTA) REFERENCES $TABLE_CATEGORIAS($KEY_ID_CATEGORIA))"
            db?.execSQL(createContaTable)

            // 3. Copia os dados da tabela antiga para a nova.
            db?.execSQL("INSERT INTO $TABLE_CONTAS ($KEY_ID_CONTA, $KEY_DESCRICAO_CONTA, $KEY_VALOR_CONTA, $KEY_DATA_CONTA, $KEY_CATEGORIA_CONTA, $KEY_TIPO_LANCAMENTO) " +
                    "SELECT $KEY_ID_CONTA, $KEY_DESCRICAO_CONTA, $KEY_VALOR_CONTA, $KEY_DATA_CONTA, $KEY_CATEGORIA_CONTA, $KEY_TIPO_LANCAMENTO FROM ${TABLE_CONTAS}_old")

            // 4. Exclui a tabela antiga.
            db?.execSQL("DROP TABLE ${TABLE_CONTAS}_old")
        }
        
        // Adiciona a tabela de gastos recorrentes se a versão for anterior a 6.
        if (oldVersion < 6) {
            val createGastosRecorrentesTable = "CREATE TABLE $TABLE_GASTOS_RECORRENTES(" +
                "$KEY_ID_CONTA INTEGER PRIMARY KEY AUTOINCREMENT," +
                "$KEY_DESCRICAO_CONTA TEXT," +
                "$KEY_VALOR_CONTA REAL," +
                "$KEY_DATA_CONTA TEXT," +
                "$KEY_CATEGORIA_CONTA INTEGER," +
                "$KEY_TIPO_LANCAMENTO TEXT," +
                "FOREIGN KEY($KEY_CATEGORIA_CONTA) REFERENCES $TABLE_CATEGORIAS($KEY_ID_CATEGORIA))"
            db?.execSQL(createGastosRecorrentesTable)
        }

        // Adiciona o limite de lançamentos da categoria se a versão for anterior a 7.
        if (oldVersion < 7) {
            db?.execSQL("ALTER TABLE $TABLE_CATEGORIAS ADD COLUMN $KEY_LIMITE_CATEGORIA INTEGER;")
        }
    }

    // Adiciona uma nova categoria ao banco de dados.
    fun addCategoria(categoria: Categorias): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(KEY_DESCRICAO_CATEGORIA, categoria.descricao)
            put(KEY_TIPO_CATEGORIA, categoria.tipo.name)
            put(KEY_ORDEM_CATEGORIA, categoria.ordem)
            put(KEY_LIMITE_CATEGORIA, categoria.limiteLancamentos)
        }
        return db.insert(TABLE_CATEGORIAS, null, values)
    }
    
    // Atualiza uma categoria existente no banco de dados.
    fun updateCategoria(categoria: Categorias): Int {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(KEY_DESCRICAO_CATEGORIA, categoria.descricao)
            put(KEY_TIPO_CATEGORIA, categoria.tipo.name)
            put(KEY_ORDEM_CATEGORIA, categoria.ordem)
            put(KEY_LIMITE_CATEGORIA, categoria.limiteLancamentos)
        }
        return db.update(TABLE_CATEGORIAS, values, "$KEY_ID_CATEGORIA = ?", arrayOf(categoria._id.toString()))
    }

    // Exclui uma categoria do banco de dados pelo seu ID.
    fun deleteCategoriaById(id: Long) {
        val db = this.writableDatabase
        db.delete(TABLE_CATEGORIAS, "$KEY_ID_CATEGORIA = ?", arrayOf(id.toString()))
    }

    // Busca uma categoria pelo seu ID.
    fun getCategoriaById(id: Long): Categorias? {
        val db = this.readableDatabase
        var categoria: Categorias? = null
        db.rawQuery("SELECT * FROM $TABLE_CATEGORIAS WHERE $KEY_ID_CATEGORIA = ?", arrayOf(id.toString())).use { cursor ->
            if (cursor.moveToFirst()) {
                categoria = Categorias(
                    _id = cursor.getLong(cursor.getColumnIndexOrThrow(KEY_ID_CATEGORIA)),
                    descricao = cursor.getString(cursor.getColumnIndexOrThrow(KEY_DESCRICAO_CATEGORIA)),
                    tipo = TipoCategoria.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(KEY_TIPO_CATEGORIA))),
                    ordem = cursor.getInt(cursor.getColumnIndexOrThrow(KEY_ORDEM_CATEGORIA)),
                    limiteLancamentos = getLimiteLancamentos(cursor)
                )
            }
        }
        return categoria
    }

    // Lê o limite de lançamentos da linha atual (null = categoria sem limite).
    private fun getLimiteLancamentos(cursor: Cursor): Int? {
        val index = cursor.getColumnIndexOrThrow(KEY_LIMITE_CATEGORIA)
        return if (cursor.isNull(index)) null else cursor.getInt(index)
    }

    // Retorna a quantidade de lançamentos da categoria no mês informado e a soma dos valores deles.
    fun getResumoCategoriaNoMes(categoriaId: Long, mes: YearMonth): Pair<Int, BigDecimal> {
        val db = this.readableDatabase
        val query = """
            SELECT COUNT($KEY_ID_CONTA), SUM($KEY_VALOR_CONTA)
            FROM $TABLE_CONTAS
            WHERE $KEY_CATEGORIA_CONTA = ?
            AND strftime('%Y-%m', $KEY_DATA_CONTA) = ?
        """
        var resumo = Pair(0, BigDecimal.ZERO)
        db.rawQuery(query, arrayOf(categoriaId.toString(), mes.toString())).use { cursor ->
            if (cursor.moveToFirst()) {
                resumo = Pair(cursor.getInt(0), BigDecimal(cursor.getDouble(1)))
            }
        }
        return resumo
    }

    // Retorna todas as categorias cadastradas, ordenadas pela ordem e ID.
    fun getAllCategorias(): List<Categorias> {
        val categoriasList = ArrayList<Categorias>()
        val selectQuery = "SELECT * FROM $TABLE_CATEGORIAS ORDER BY $KEY_ORDEM_CATEGORIA ASC, $KEY_ID_CATEGORIA ASC"
        val db = this.readableDatabase
        db.rawQuery(selectQuery, null).use { cursor ->
            if (cursor.moveToFirst()) {
                do {
                    val categoria = Categorias(
                        _id = cursor.getLong(cursor.getColumnIndexOrThrow(KEY_ID_CATEGORIA)),
                        descricao = cursor.getString(cursor.getColumnIndexOrThrow(KEY_DESCRICAO_CATEGORIA)),
                        tipo = TipoCategoria.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(KEY_TIPO_CATEGORIA))),
                        ordem = cursor.getInt(cursor.getColumnIndexOrThrow(KEY_ORDEM_CATEGORIA)),
                        limiteLancamentos = getLimiteLancamentos(cursor)
                    )
                    categoriasList.add(categoria)
                } while (cursor.moveToNext())
            }
        }
        return categoriasList
    }

    // Retorna todas os gastos recorrentes, ordenados pela data.
    fun getAllGastosRecorrentes(): List<Contas> {
        val contasList = ArrayList<Contas>()
        val selectQuery = "SELECT * FROM $TABLE_GASTOS_RECORRENTES ORDER BY $KEY_DATA_CONTA ASC"
        val db = this.readableDatabase
        db.rawQuery(selectQuery, null).use { cursor ->
            if (cursor.moveToFirst()) {
                do {
                    val tipoLancamentoIndex = cursor.getColumnIndex(KEY_TIPO_LANCAMENTO)
                    val tipoLancamento = if (tipoLancamentoIndex != -1 && !cursor.isNull(tipoLancamentoIndex)) cursor.getString(tipoLancamentoIndex) else null

                    val conta = Contas(
                        _id = cursor.getLong(cursor.getColumnIndexOrThrow(KEY_ID_CONTA)),
                        descricao = cursor.getString(cursor.getColumnIndexOrThrow(KEY_DESCRICAO_CONTA)),
                        valor = cursor.getDouble(cursor.getColumnIndexOrThrow(KEY_VALOR_CONTA)),
                        data = LocalDate.parse(cursor.getString(cursor.getColumnIndexOrThrow(KEY_DATA_CONTA))),
                        categoriaId = cursor.getLong(cursor.getColumnIndexOrThrow(KEY_CATEGORIA_CONTA)),
                        tipo_lancamento = tipoLancamento
                    )
                    contasList.add(conta)
                } while (cursor.moveToNext())
            }
        }
        return contasList
    }

    // Adiciona uma nova conta (lançamento) ao banco de dados.
    fun addConta(conta: Contas): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(KEY_DESCRICAO_CONTA, conta.descricao)
            put(KEY_VALOR_CONTA, conta.valor)
            put(KEY_DATA_CONTA, conta.data.toString())
            put(KEY_CATEGORIA_CONTA, conta.categoriaId)
            put(KEY_TIPO_LANCAMENTO, conta.tipo_lancamento)
        }
        return db.insert(TABLE_CONTAS, null, values)
    }

    // Adiciona uma nova conta (lançamento) na tabela de gastos recorrentes.
    fun addGastoRecorrente(conta: Contas): Long {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(KEY_DESCRICAO_CONTA, conta.descricao)
            put(KEY_VALOR_CONTA, conta.valor)
            put(KEY_DATA_CONTA, conta.data.toString())
            put(KEY_CATEGORIA_CONTA, conta.categoriaId)
            put(KEY_TIPO_LANCAMENTO, conta.tipo_lancamento)
        }
        return db.insert(TABLE_GASTOS_RECORRENTES, null, values)
    }

    // Atualiza uma conta existente no banco de dados.
    fun updateConta(conta: Contas): Int {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(KEY_DESCRICAO_CONTA, conta.descricao)
            put(KEY_VALOR_CONTA, conta.valor)
            put(KEY_DATA_CONTA, conta.data.toString())
            put(KEY_CATEGORIA_CONTA, conta.categoriaId)
            put(KEY_TIPO_LANCAMENTO, conta.tipo_lancamento)
        }
        return db.update(TABLE_CONTAS, values, "$KEY_ID_CONTA = ?", arrayOf(conta._id.toString()))
    }

    // Atualiza uma conta existente na tabela de gastos recorrentes.
    fun updateGastoRecorrente(conta: Contas): Int {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put(KEY_DESCRICAO_CONTA, conta.descricao)
            put(KEY_VALOR_CONTA, conta.valor)
            put(KEY_DATA_CONTA, conta.data.toString())
            put(KEY_CATEGORIA_CONTA, conta.categoriaId)
            put(KEY_TIPO_LANCAMENTO, conta.tipo_lancamento)
        }
        return db.update(TABLE_GASTOS_RECORRENTES, values, "$KEY_ID_CONTA = ?", arrayOf(conta._id.toString()))
    }

    // Exclui um lançamento do banco de dados pelo seu ID.
    fun deleteLancamentoById(id: Long) {
        val db = this.writableDatabase
        db.delete(TABLE_CONTAS, "$KEY_ID_CONTA = ?", arrayOf(id.toString()))
    }

    // Exclui um lançamento da tabela de gastos recorrentes pelo seu ID.
    fun deleteGastoRecorrenteById(id: Long) {
        val db = this.writableDatabase
        db.delete(TABLE_GASTOS_RECORRENTES, "$KEY_ID_CONTA = ?", arrayOf(id.toString()))
    }
    
    // Busca uma conta pelo seu ID.
    fun getContaById(id: Long): Contas? {
        val db = this.readableDatabase
        var conta: Contas? = null
        db.rawQuery("SELECT * FROM $TABLE_CONTAS WHERE $KEY_ID_CONTA = ?", arrayOf(id.toString())).use { cursor ->
            if (cursor.moveToFirst()) {
                val tipoLancamentoIndex = cursor.getColumnIndex(KEY_TIPO_LANCAMENTO)
                val tipoLancamento = if (tipoLancamentoIndex != -1 && !cursor.isNull(tipoLancamentoIndex)) cursor.getString(tipoLancamentoIndex) else null
                
                conta = Contas(
                    _id = cursor.getLong(cursor.getColumnIndexOrThrow(KEY_ID_CONTA)),
                    descricao = cursor.getString(cursor.getColumnIndexOrThrow(KEY_DESCRICAO_CONTA)),
                    valor = cursor.getDouble(cursor.getColumnIndexOrThrow(KEY_VALOR_CONTA)),
                    data = LocalDate.parse(cursor.getString(cursor.getColumnIndexOrThrow(KEY_DATA_CONTA))),
                    categoriaId = cursor.getLong(cursor.getColumnIndexOrThrow(KEY_CATEGORIA_CONTA)),
                    tipo_lancamento = tipoLancamento
                )
            }
        }
        return conta
    }

    // Busca uma conta pelo seu ID na tabela de gastos recorrentes.
    fun getGastoRecorrenteById(id: Long): Contas? {
        val db = this.readableDatabase
        var conta: Contas? = null
        db.rawQuery("SELECT * FROM $TABLE_GASTOS_RECORRENTES WHERE $KEY_ID_CONTA = ?", arrayOf(id.toString())).use { cursor ->
            if (cursor.moveToFirst()) {
                val tipoLancamentoIndex = cursor.getColumnIndex(KEY_TIPO_LANCAMENTO)
                val tipoLancamento = if (tipoLancamentoIndex != -1 && !cursor.isNull(tipoLancamentoIndex)) cursor.getString(tipoLancamentoIndex) else null

                conta = Contas(
                    _id = cursor.getLong(cursor.getColumnIndexOrThrow(KEY_ID_CONTA)),
                    descricao = cursor.getString(cursor.getColumnIndexOrThrow(KEY_DESCRICAO_CONTA)),
                    valor = cursor.getDouble(cursor.getColumnIndexOrThrow(KEY_VALOR_CONTA)),
                    data = LocalDate.parse(cursor.getString(cursor.getColumnIndexOrThrow(KEY_DATA_CONTA))),
                    categoriaId = cursor.getLong(cursor.getColumnIndexOrThrow(KEY_CATEGORIA_CONTA)),
                    tipo_lancamento = tipoLancamento
                )
            }
        }
        return conta
    }

    // Filtro opcional de categoria para as queries de totais (categoriaId é Long, então pode ser interpolado com segurança).
    private fun filtroCategoria(categoriaId: Long?): String =
        if (categoriaId != null) "AND T1.$KEY_ID_CATEGORIA = $categoriaId" else ""

    // Retorna o total de gastos no mês atual.
    fun getTotalGastoMesAtual(categoriaId: Long? = null): BigDecimal {
        val db = this.readableDatabase
        val query = """
            SELECT SUM(T2.$KEY_VALOR_CONTA)
            FROM $TABLE_CATEGORIAS T1
            INNER JOIN $TABLE_CONTAS T2 ON T1.$KEY_ID_CATEGORIA = T2.$KEY_CATEGORIA_CONTA
            WHERE T1.$KEY_TIPO_CATEGORIA = '${TipoCategoria.Perda.name}'
            AND strftime('%Y-%m', T2.$KEY_DATA_CONTA) = strftime('%Y-%m', 'now')
            ${filtroCategoria(categoriaId)}
        """
        var total = BigDecimal.ZERO
        db.rawQuery(query, null).use { cursor ->
            if (cursor.moveToFirst()) {
                total = BigDecimal(cursor.getDouble(0))
            }
        }
        return total
    }

    // Retorna o total de gastos do mês anterior para o comparativo sem contabilizar lançamentos unicos.
    fun getTotalGastoMesAnterior(): BigDecimal {
        val db = this.readableDatabase
        val query = """
            SELECT SUM(T2.$KEY_VALOR_CONTA)
            FROM $TABLE_CATEGORIAS T1
            INNER JOIN $TABLE_CONTAS T2 ON T1.$KEY_ID_CATEGORIA = T2.$KEY_CATEGORIA_CONTA
            WHERE T1.$KEY_TIPO_CATEGORIA = '${TipoCategoria.Perda.name}'
            AND strftime('%Y-%m', T2.$KEY_DATA_CONTA) = strftime('%Y-%m', 'now', '-1 month')
            AND (T2.$KEY_TIPO_LANCAMENTO != '$TIPO_LANCAMENTO_UNICO' OR T2.$KEY_TIPO_LANCAMENTO IS NULL)
        """
        var total = BigDecimal.ZERO
        db.rawQuery(query, null).use { cursor ->
            if (cursor.moveToFirst()) {
                // Evita erro se a soma for nula (nenhum gasto no mês anterior).
                if (!cursor.isNull(0)) {
                    total = BigDecimal(cursor.getDouble(0))
                }
            }
        }
        return total
    }

    // Retorna o total de gastos recorrentes no mês atual.
    fun getTotalGastoRecorrenteMesAtual(categoriaId: Long? = null): BigDecimal {
        val db = this.readableDatabase
        val query = """
            SELECT SUM(T2.$KEY_VALOR_CONTA)
            FROM $TABLE_CATEGORIAS T1
            INNER JOIN $TABLE_CONTAS T2 ON T1.$KEY_ID_CATEGORIA = T2.$KEY_CATEGORIA_CONTA
            WHERE T1.$KEY_TIPO_CATEGORIA = '${TipoCategoria.Perda.name}'
            AND strftime('%Y-%m', T2.$KEY_DATA_CONTA) = strftime('%Y-%m', 'now')
            AND T2.$KEY_TIPO_LANCAMENTO == '$TIPO_LANCAMENTO_RECORRENTE'
            ${filtroCategoria(categoriaId)}
        """
        var total = BigDecimal.ZERO
        db.rawQuery(query, null).use { cursor ->
            if (cursor.moveToFirst()) {
                total = BigDecimal(cursor.getDouble(0))
            }
        }
        return total
    }

    // Retorna o total de gastos unicos no mês atual.
    fun getTotalGastoUnicosMesAtual(categoriaId: Long? = null): BigDecimal {
        val db = this.readableDatabase
        val query = """
            SELECT SUM(T2.$KEY_VALOR_CONTA)
            FROM $TABLE_CATEGORIAS T1
            INNER JOIN $TABLE_CONTAS T2 ON T1.$KEY_ID_CATEGORIA = T2.$KEY_CATEGORIA_CONTA
            WHERE T1.$KEY_TIPO_CATEGORIA = '${TipoCategoria.Perda.name}'
            AND strftime('%Y-%m', T2.$KEY_DATA_CONTA) = strftime('%Y-%m', 'now')
            AND T2.$KEY_TIPO_LANCAMENTO == '$TIPO_LANCAMENTO_UNICO'
            ${filtroCategoria(categoriaId)}
        """
        var total = BigDecimal.ZERO
        db.rawQuery(query, null).use { cursor ->
            if (cursor.moveToFirst()) {
                total = BigDecimal(cursor.getDouble(0))
            }
        }
        return total
    }

    // Retorna o total de gastos no mês atual, desconsiderando as variaveis .
    fun getTotalTabelaRecorrenteMesAtual(categoriaId: Long? = null): BigDecimal {
        val db = this.readableDatabase
        val query = """
            SELECT SUM(T2.$KEY_VALOR_CONTA)
            FROM $TABLE_CATEGORIAS T1
            INNER JOIN $TABLE_GASTOS_RECORRENTES T2 ON T1.$KEY_ID_CATEGORIA = T2.$KEY_CATEGORIA_CONTA
            WHERE T1.$KEY_TIPO_CATEGORIA = '${TipoCategoria.Perda.name}'
            AND strftime('%Y-%m', T2.$KEY_DATA_CONTA) = strftime('%Y-%m', 'now')
            ${filtroCategoria(categoriaId)}
        """
        var total = BigDecimal.ZERO
        db.rawQuery(query, null).use { cursor ->
            if (cursor.moveToFirst()) {
                total = BigDecimal(cursor.getDouble(0))
            }
        }
        return total
    }

    // Retorna a contagem de todos os lançamentos do mês atual.
    fun getLancamentosCountMesAtual(): Int {
        val db = this.readableDatabase
        val query = "SELECT COUNT($KEY_ID_CONTA) FROM $TABLE_CONTAS WHERE strftime('%Y-%m', $KEY_DATA_CONTA) = strftime('%Y-%m', 'now')"
        var count = 0
        db.rawQuery(query, null).use { cursor ->
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0)
            }
        }
        return count
    }

    // Retorna as 5 categorias com mais gastos no mês atual.
    fun getCategoriasMaisGastasMesAtual(): List<CategoriaMaisGasta> {
        val categorias = mutableListOf<CategoriaMaisGasta>()
        val db = this.readableDatabase
        val query = """
            SELECT T1.$KEY_DESCRICAO_CATEGORIA, SUM(T2.$KEY_VALOR_CONTA) as total, COUNT(T2.$KEY_ID_CONTA) as quantidade
            FROM $TABLE_CATEGORIAS T1
            INNER JOIN $TABLE_CONTAS T2 ON T1.$KEY_ID_CATEGORIA = T2.$KEY_CATEGORIA_CONTA
            WHERE T1.$KEY_TIPO_CATEGORIA = '${TipoCategoria.Perda.name}'
            AND strftime('%Y-%m', T2.$KEY_DATA_CONTA) = strftime('%Y-%m', 'now')
            GROUP BY T1.$KEY_ID_CATEGORIA
            ORDER BY total DESC
            LIMIT 5
        """
        db.rawQuery(query, null).use { cursor ->
            if (cursor.moveToFirst()) {
                do {
                    val categoria = cursor.getString(cursor.getColumnIndexOrThrow(KEY_DESCRICAO_CATEGORIA))
                    val total = cursor.getDouble(cursor.getColumnIndexOrThrow("total"))
                    val quantidade = cursor.getInt(cursor.getColumnIndexOrThrow("quantidade"))
                    categorias.add(CategoriaMaisGasta(categoria, BigDecimal(total), quantidade))
                } while (cursor.moveToNext())
            }
        }
        return categorias
    }

    // Retorna o total de gastos de cada um dos últimos [meses] meses (incluindo o atual), em ordem cronológica.
    // Meses sem lançamentos entram com total zero.
    fun getTotaisPorMes(meses: Int, categoriaId: Long? = null): List<GastoMensal> {
        val mesAtual = YearMonth.now()
        val mesInicial = mesAtual.minusMonths((meses - 1).toLong())
        val totais = mutableMapOf<String, BigDecimal>()
        val db = this.readableDatabase
        val query = """
            SELECT strftime('%Y-%m', T2.$KEY_DATA_CONTA) AS mes, SUM(T2.$KEY_VALOR_CONTA) AS total
            FROM $TABLE_CATEGORIAS T1
            INNER JOIN $TABLE_CONTAS T2 ON T1.$KEY_ID_CATEGORIA = T2.$KEY_CATEGORIA_CONTA
            WHERE T1.$KEY_TIPO_CATEGORIA = '${TipoCategoria.Perda.name}'
            AND strftime('%Y-%m', T2.$KEY_DATA_CONTA) BETWEEN ? AND ?
            ${filtroCategoria(categoriaId)}
            GROUP BY mes
        """
        db.rawQuery(query, arrayOf(mesInicial.toString(), mesAtual.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                totais[cursor.getString(0)] = BigDecimal(cursor.getDouble(1))
            }
        }
        return (0 until meses).map { i ->
            val mes = mesInicial.plusMonths(i.toLong())
            GastoMensal(mes, totais[mes.toString()] ?: BigDecimal.ZERO)
        }
    }

    // Retorna o total gasto por categoria no mês informado, da maior para a menor.
    fun getGastosPorCategoria(mes: YearMonth): List<CategoriaMaisGasta> {
        val categorias = mutableListOf<CategoriaMaisGasta>()
        val db = this.readableDatabase
        val query = """
            SELECT T1.$KEY_DESCRICAO_CATEGORIA, SUM(T2.$KEY_VALOR_CONTA) as total, COUNT(T2.$KEY_ID_CONTA) as quantidade
            FROM $TABLE_CATEGORIAS T1
            INNER JOIN $TABLE_CONTAS T2 ON T1.$KEY_ID_CATEGORIA = T2.$KEY_CATEGORIA_CONTA
            WHERE T1.$KEY_TIPO_CATEGORIA = '${TipoCategoria.Perda.name}'
            AND strftime('%Y-%m', T2.$KEY_DATA_CONTA) = ?
            GROUP BY T1.$KEY_ID_CATEGORIA
            ORDER BY total DESC
        """
        db.rawQuery(query, arrayOf(mes.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                val categoria = cursor.getString(cursor.getColumnIndexOrThrow(KEY_DESCRICAO_CATEGORIA))
                val total = cursor.getDouble(cursor.getColumnIndexOrThrow("total"))
                val quantidade = cursor.getInt(cursor.getColumnIndexOrThrow("quantidade"))
                categorias.add(CategoriaMaisGasta(categoria, BigDecimal(total), quantidade))
            }
        }
        return categorias
    }

    // Retorna o total gasto em cada dia do mês informado (chave = dia do mês). Dias sem gasto não aparecem.
    fun getGastosDiarios(mes: YearMonth, categoriaId: Long? = null): Map<Int, BigDecimal> {
        val gastos = mutableMapOf<Int, BigDecimal>()
        val db = this.readableDatabase
        val query = """
            SELECT CAST(strftime('%d', T2.$KEY_DATA_CONTA) AS INTEGER) AS dia, SUM(T2.$KEY_VALOR_CONTA) AS total
            FROM $TABLE_CATEGORIAS T1
            INNER JOIN $TABLE_CONTAS T2 ON T1.$KEY_ID_CATEGORIA = T2.$KEY_CATEGORIA_CONTA
            WHERE T1.$KEY_TIPO_CATEGORIA = '${TipoCategoria.Perda.name}'
            AND strftime('%Y-%m', T2.$KEY_DATA_CONTA) = ?
            ${filtroCategoria(categoriaId)}
            GROUP BY dia
        """
        db.rawQuery(query, arrayOf(mes.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                gastos[cursor.getInt(0)] = BigDecimal(cursor.getDouble(1))
            }
        }
        return gastos
    }

    // Retorna os lançamentos do mes atual.
    fun getUltimosLancamentos(): List<UltimoLancamento> {
        val lancamentos = mutableListOf<UltimoLancamento>()
        val db = this.readableDatabase
        val query = """
            SELECT 
                T2.$KEY_ID_CONTA, 
                T2.$KEY_DESCRICAO_CONTA AS lancamento_descricao, 
                T1.$KEY_DESCRICAO_CATEGORIA AS categoria_descricao, 
                T2.$KEY_VALOR_CONTA, 
                T2.$KEY_DATA_CONTA, 
                T1.$KEY_TIPO_CATEGORIA
            FROM $TABLE_CATEGORIAS T1
            INNER JOIN $TABLE_CONTAS T2 ON T1.$KEY_ID_CATEGORIA = T2.$KEY_CATEGORIA_CONTA
            WHERE date(T2.$KEY_DATA_CONTA) <= date('now')
            AND strftime('%Y-%m', T2.$KEY_DATA_CONTA) = strftime('%Y-%m', 'now')
            ORDER BY T2.$KEY_DATA_CONTA DESC, T2.$KEY_ID_CONTA DESC
        """
        db.rawQuery(query, null).use { cursor ->
            if (cursor.moveToFirst()) {
                do {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(KEY_ID_CONTA))
                    val descricao = cursor.getString(cursor.getColumnIndexOrThrow("lancamento_descricao"))
                    val categoria = cursor.getString(cursor.getColumnIndexOrThrow("categoria_descricao"))
                    val valor = cursor.getDouble(cursor.getColumnIndexOrThrow(KEY_VALOR_CONTA))
                    val data = cursor.getString(cursor.getColumnIndexOrThrow(KEY_DATA_CONTA))
                    val tipo = cursor.getString(cursor.getColumnIndexOrThrow(KEY_TIPO_CATEGORIA))
                    lancamentos.add(UltimoLancamento(id, descricao, categoria, BigDecimal(valor), data, tipo))
                } while (cursor.moveToNext())
            }
        }
        return lancamentos
    }
    
    // Retorna o histórico de lançamentos com base nos filtros de data e categoria.
    fun getHistorico(
    dataInicio: String,
    dataFim: String,
    categoriaId: Long? = null
): List<UltimoLancamento> {
    val lancamentos = mutableListOf<UltimoLancamento>()
    val db = this.readableDatabase
    var query = """
        SELECT
            T2.$KEY_ID_CONTA,
            T2.$KEY_DESCRICAO_CONTA AS lancamento_descricao,
            T1.$KEY_DESCRICAO_CATEGORIA AS categoria_descricao,
            T2.$KEY_VALOR_CONTA,
            T2.$KEY_DATA_CONTA,
            T1.$KEY_TIPO_CATEGORIA
        FROM $TABLE_CATEGORIAS T1
        INNER JOIN $TABLE_CONTAS T2 ON T1.$KEY_ID_CATEGORIA = T2.$KEY_CATEGORIA_CONTA
        WHERE date(T2.$KEY_DATA_CONTA) BETWEEN date(?) AND date(?)
    """

    val selectionArgs = mutableListOf(dataInicio, dataFim)

    if (categoriaId != null) {
        query += " AND T1.$KEY_ID_CATEGORIA = ?"
        selectionArgs.add(categoriaId.toString())
    }

    query += " ORDER BY T2.$KEY_DATA_CONTA DESC"

    db.rawQuery(query, selectionArgs.toTypedArray()).use { cursor ->
        if (cursor.moveToFirst()) {
            do {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(KEY_ID_CONTA))
                val descricao = cursor.getString(cursor.getColumnIndexOrThrow("lancamento_descricao"))
                val categoria = cursor.getString(cursor.getColumnIndexOrThrow("categoria_descricao"))
                val valor = cursor.getDouble(cursor.getColumnIndexOrThrow(KEY_VALOR_CONTA))
                val data = cursor.getString(cursor.getColumnIndexOrThrow(KEY_DATA_CONTA))
                val tipo = cursor.getString(cursor.getColumnIndexOrThrow(KEY_TIPO_CATEGORIA))
                lancamentos.add(UltimoLancamento(id, descricao, categoria, BigDecimal(valor), data, tipo))
            } while (cursor.moveToNext())
        }
    }
    return lancamentos
}
}