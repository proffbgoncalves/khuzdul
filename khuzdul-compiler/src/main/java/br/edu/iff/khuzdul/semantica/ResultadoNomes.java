package br.edu.iff.khuzdul.semantica;

import br.edu.iff.khuzdul.ast.No;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ResultadoNomes {
    public record Problema(No no, String mensagem) {}

    private final Map<No, Simbolo> vinculos;
    private final List<Simbolo> tabela;
    private final List<Problema> problemas;

    public ResultadoNomes(Map<No, Simbolo> vinculos, List<Simbolo> tabela, List<Problema> problemas) {
        this.vinculos = Collections.unmodifiableMap(vinculos);
        this.tabela = List.copyOf(tabela);
        this.problemas = List.copyOf(problemas);
    }

    public Optional<Simbolo> simboloDe(No no) {
        return Optional.ofNullable(vinculos.get(no));
    }

    public List<Simbolo> tabela() {
        return tabela;
    }

    public List<Problema> problemas() {
        return problemas;
    }

    public boolean semErrosDeNomes() {
        return problemas.isEmpty();
    }
}
