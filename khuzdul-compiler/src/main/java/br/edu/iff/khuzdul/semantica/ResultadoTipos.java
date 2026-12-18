package br.edu.iff.khuzdul.semantica;

import br.edu.iff.khuzdul.ast.No;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class ResultadoTipos {
    public record Problema(No no, String mensagem) {}

    private final Map<No, TipoSemantico> tipos;
    private final Set<No> limitesDinamicos;
    private final List<Problema> problemas;

    public ResultadoTipos(Map<No, TipoSemantico> tipos, List<Problema> problemas, Set<No> limites) {
        this.tipos = Collections.unmodifiableMap(tipos);
        this.limitesDinamicos = Collections.newSetFromMap(new IdentityHashMap<>());
        this.limitesDinamicos.addAll(limites);
        this.problemas = List.copyOf(problemas);
    }

    public Optional<TipoSemantico> tipoDe(No expressao) {
        return Optional.ofNullable(tipos.get(expressao));
    }

    public List<Problema> problemas() {
        return problemas;
    }

    public boolean semErrosNestaEtapa() {
        return problemas.isEmpty();
    }

    public boolean exigeVerificacaoDeLimites(No indice) {
        return limitesDinamicos.contains(indice);
    }
}
