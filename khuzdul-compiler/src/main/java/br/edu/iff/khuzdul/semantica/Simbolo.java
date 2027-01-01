package br.edu.iff.khuzdul.semantica;

import br.edu.iff.khuzdul.ast.No;
import java.util.List;

public record Simbolo(
        String nome, Categoria categoria, TipoSemantico tipo, List<TipoSemantico> parametros, No declaracao) {
    public enum Categoria {
        VARIAVEL,
        CONSTANTE,
        PARAMETRO,
        FUNCAO,
        PROCEDIMENTO,
        RECURSO
    }

    public Simbolo {
        parametros = List.copyOf(parametros);
    }

    public boolean gravavel() {
        return categoria == Categoria.VARIAVEL
                || (categoria == Categoria.PARAMETRO && !(tipo instanceof TipoSemantico.Recurso));
    }

    public boolean chamavel() {
        return categoria == Categoria.FUNCAO || categoria == Categoria.PROCEDIMENTO;
    }
}
