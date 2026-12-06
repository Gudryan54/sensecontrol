package com.sensecontrol.repositorio;

import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import com.sensecontrol.conexao.ConexaoMongoDB;
import com.sensecontrol.modelo.Alerta;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static com.mongodb.client.model.Filters.and;
import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Filters.gte;

/** Acesso à coleção "alertas" (Etapa 5). */
public final class AlertaRepositorio {

    private static final String NOME_COLECAO = "alertas";
    private static final ZoneId FUSO_HORARIO = ZoneId.of("America/Sao_Paulo");

    private MongoCollection<Document> colecao() {
        return ConexaoMongoDB.obterBanco().getCollection(NOME_COLECAO);
    }

    public Alerta inserir(Alerta alerta) {
        Document documento = alerta.toDocument();
        colecao().insertOne(documento);
        return Alerta.fromDocument(documento);
    }

    /** Alertas mais recentes primeiro; opcionalmente só os ainda não lidos. */
    public List<Alerta> listar(boolean somenteNaoLidos, int limite) {
        Bson filtro = somenteNaoLidos ? eq("lido", false) : new Document();
        FindIterable<Document> resultado = colecao()
                .find(filtro)
                .sort(Sorts.descending("criadoEm"))
                .limit(limite);

        List<Alerta> alertas = new ArrayList<>();
        for (Document documento : resultado) {
            alertas.add(Alerta.fromDocument(documento));
        }
        return alertas;
    }

    public List<Alerta> listarRecentes(int limite) {
        return listar(false, limite);
    }

    public long contarNaoLidos() {
        return colecao().countDocuments(eq("lido", false));
    }

    /** Atualiza só o campo "lido" do documento ($set), sem regravar o alerta inteiro. */
    public void marcarComoLido(String id) {
        colecao().updateOne(eq("_id", new ObjectId(id)), Updates.set("lido", true));
    }

    /** @return quantidade de alertas que foram alterados */
    public long marcarTodosComoLidos() {
        return colecao().updateMany(eq("lido", false), Updates.set("lido", true)).getModifiedCount();
    }

    /** Usado pelo detector de desperdício para não gerar o mesmo alerta várias vezes no mesmo dia. */
    public boolean existeAlertaHoje(int sensorId, String tipo) {
        Document encontrado = colecao().find(and(
                eq("sensorId", sensorId),
                eq("tipo", tipo),
                gte("criadoEm", inicioDeHoje()))).first();

        return encontrado != null;
    }

    /**
     * Apaga os alertas criados hoje - usado pelo botão "Limpar dados de hoje". Sem isso,
     * como o detector só gera um alerta por dia, uma segunda demonstração no mesmo dia
     * não mostraria o alerta aparecendo.
     *
     * @return quantidade de documentos apagados
     */
    public long excluirCriadosHoje() {
        return colecao().deleteMany(gte("criadoEm", inicioDeHoje())).getDeletedCount();
    }

    public long excluirTodos() {
        return colecao().deleteMany(new Document()).getDeletedCount();
    }

    private static Date inicioDeHoje() {
        return Date.from(LocalDate.now(FUSO_HORARIO).atStartOfDay(FUSO_HORARIO).toInstant());
    }
}
