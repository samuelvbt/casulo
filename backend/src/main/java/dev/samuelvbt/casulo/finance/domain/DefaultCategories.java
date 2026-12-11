package dev.samuelvbt.casulo.finance.domain;

import java.util.List;

/**
 * As 16 categorias com que todo espaço novo nasce.
 *
 * <p>A migration V3 tem uma cópia desta lista para os espaços que já existiam; ela é uma foto
 * daquele momento (migrations são imutáveis). Para espaços novos, a fonte é esta classe.
 */
public final class DefaultCategories {

    public record DefaultCategory(String name, String color) {
    }

    public static final List<DefaultCategory> ALL = List.of(
            new DefaultCategory("Moradia", "#3E8E4A"),
            new DefaultCategory("Contas da casa", "#2E7D8C"),
            new DefaultCategory("Mercado", "#B5651D"),
            new DefaultCategory("Alimentação fora/Delivery", "#C0563A"),
            new DefaultCategory("Combustível", "#C9A227"),
            new DefaultCategory("Transporte (outros)", "#8A7A2E"),
            new DefaultCategory("Saúde/Farmácia", "#4F8FD6"),
            new DefaultCategory("Casa & Manutenção", "#6B4FB8"),
            new DefaultCategory("Lazer", "#A8457A"),
            new DefaultCategory("Vestuário", "#7A5C9E"),
            new DefaultCategory("Cuidados pessoais", "#D07A9E"),
            new DefaultCategory("Assinaturas", "#5B7FA6"),
            new DefaultCategory("Presentes", "#B84A4A"),
            new DefaultCategory("Pets", "#7C9A3E"),
            new DefaultCategory("Outros", "#7A7A7A"),
            new DefaultCategory("Telefone/Celular", "#3FA7A0"));

    private DefaultCategories() {
    }
}
