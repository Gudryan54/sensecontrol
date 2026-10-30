package com.sensecontrol.modelo;

import java.time.LocalDate;

/**
 * Consumo total de um sensor em um dia - resultado de uma consulta de
 * agregação sobre "leituras" (ver ConsumoDiarioRepositorio), não um
 * documento próprio no banco nesta entrega.
 *
 * Simplificação deliberada em relação ao desenho original (documentado em
 * docs/MODELO_DADOS_NOSQL.md): em vez de manter uma coleção "consumo_diario"
 * atualizada a cada leitura (via $inc/upsert), o total é somado sob demanda
 * por agregação. Com o volume de dados de uma demonstração acadêmica isso é
 * imperceptível em velocidade, e remove uma peça do sistema que poderia
 * ficar inconsistente com "leituras" se uma escrita falhasse no meio do
 * caminho.
 */
public record ConsumoDiario(LocalDate data, double total) {
}
