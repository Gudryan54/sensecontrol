package com.sensecontrol.modelo;

import org.bson.Document;
import org.bson.types.ObjectId;

import java.time.Instant;
import java.util.Date;
import java.util.Objects;

/**
 * Recomendação textual gerada a partir de um alerta (Etapa 6).
 * Equivalente à tabela "recomendacoes" da implementação anterior.
 */
public final class Recomendacao {

    private final String id;
    private final String alertaId;
    private final String titulo;
    private final String descricao;
    private final Instant criadoEm;

    public Recomendacao(String id, String alertaId, String titulo, String descricao, Instant criadoEm) {
        this.id = id;
        this.alertaId = alertaId;
        this.titulo = Objects.requireNonNull(titulo);
        this.descricao = Objects.requireNonNull(descricao);
        this.criadoEm = Objects.requireNonNull(criadoEm);
    }

    public static Recomendacao nova(String alertaId, String titulo, String descricao) {
        return new Recomendacao(null, alertaId, titulo, descricao, Instant.now());
    }

    public Document toDocument() {
        Document documento = new Document()
                .append("alertaId", alertaId)
                .append("titulo", titulo)
                .append("descricao", descricao)
                .append("criadoEm", Date.from(criadoEm));

        if (id != null) {
            documento.append("_id", new ObjectId(id));
        }
        return documento;
    }

    public static Recomendacao fromDocument(Document documento) {
        Object idBruto = documento.get("_id");
        String id = (idBruto instanceof ObjectId objectId) ? objectId.toHexString() : null;

        return new Recomendacao(
                id,
                documento.getString("alertaId"),
                documento.getString("titulo"),
                documento.getString("descricao"),
                documento.getDate("criadoEm").toInstant());
    }

    public String getId() {
        return id;
    }

    public String getAlertaId() {
        return alertaId;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
