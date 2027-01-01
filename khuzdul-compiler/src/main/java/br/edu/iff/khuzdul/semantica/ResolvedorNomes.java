package br.edu.iff.khuzdul.semantica;

import br.edu.iff.khuzdul.ast.No;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class ResolvedorNomes {
    public ResultadoNomes analisar(No programa) {
        return new Sessao().analisar(programa);
    }

    private static final class Sessao {
        private final Escopo global = new Escopo(null);
        private final Map<No, Simbolo> vinculos = new IdentityHashMap<>();
        private final List<Simbolo> tabela = new ArrayList<>();
        private final List<ResultadoNomes.Problema> problemas = new ArrayList<>();
        private boolean inicializadorGlobal;

        private ResultadoNomes analisar(No programa) {
            List<No> rotinas = new ArrayList<>();
            List<No> blocos = new ArrayList<>();
            inicializadorGlobal = true;
            for (No parte : programa.filhos()) {
                switch (parte.nome()) {
                    case "Recursos" -> parte.filhos().forEach(this::recurso);
                    case "Variável", "Constante" -> declaracao(parte, global);
                    case "Rotina" -> {
                        assinatura(parte);
                        rotinas.add(parte);
                    }
                    default -> blocos.add(parte.filhos().get(0));
                }
            }
            inicializadorGlobal = false;
            rotinas.forEach(this::rotina);
            for (No bloco : blocos) visitar(bloco, global);
            return new ResultadoNomes(vinculos, tabela, problemas);
        }

        private void recurso(No recurso) {
            List<No> f = recurso.filhos();
            if (f.size() > 4) visitar(f.get(4), global);
            declarar(recurso, f.get(1), Simbolo.Categoria.RECURSO, tipo(f.get(0)), List.of(), global);
        }

        private void declaracao(No declaracao, Escopo escopo) {
            List<No> f = declaracao.filhos();
            if (f.size() > 2) visitar(f.get(2), escopo);
            Simbolo.Categoria categoria =
                    declaracao.nome().equals("Constante") ? Simbolo.Categoria.CONSTANTE : Simbolo.Categoria.VARIAVEL;
            declarar(declaracao, f.get(1), categoria, tipo(f.get(0)), List.of(), escopo);
        }

        private void assinatura(No rotina) {
            List<No> f = rotina.filhos();
            List<TipoSemantico> parametros = new ArrayList<>();
            for (No parametro : f.subList(2, f.size() - 1))
                parametros.add(tipo(parametro.filhos().get(0)));
            TipoSemantico retorno = tipo(f.get(0));
            Simbolo.Categoria categoria =
                    retorno == TipoSemantico.Basico.VAZIO ? Simbolo.Categoria.PROCEDIMENTO : Simbolo.Categoria.FUNCAO;
            declarar(rotina, f.get(1), categoria, retorno, parametros, global);
        }

        private void rotina(No rotina) {
            List<No> f = rotina.filhos();
            Simbolo simbolo = vinculos.get(rotina);
            Escopo local = new Escopo(global);
            List<No> parametros = f.subList(2, f.size() - 1);
            for (int i = 0; i < parametros.size(); i++) {
                No parametro = parametros.get(i);
                declarar(
                        parametro,
                        parametro.filhos().get(1),
                        Simbolo.Categoria.PARAMETRO,
                        simbolo.parametros().get(i),
                        List.of(),
                        local);
            }
            for (No comando : f.get(f.size() - 1).filhos()) visitar(comando, local);
        }

        private void visitar(No no, Escopo escopo) {
            List<No> f = no.filhos();
            if (no.nome().startsWith("Nome ")) {
                vincular(no, no, escopo, false);
                return;
            }
            switch (no.nome()) {
                case "Bloco" -> {
                    Escopo interno = new Escopo(escopo);
                    for (No filho : f) visitar(filho, interno);
                }
                case "Variável", "Constante" -> declaracao(no, escopo);
                case "Chamada" -> {
                    if (inicializadorGlobal) {
                        erro(no, "Chamada proibida em inicializador global: " + texto(f.get(0)));
                    } else {
                        vincular(no, f.get(0), escopo, true);
                    }
                    if (f.size() > 1) visitar(f.get(1), escopo);
                }
                case "Se" -> {
                    visitar(f.get(0), escopo);
                    int resto = 1;
                    if (f.get(1).nome().startsWith("Nome ")) {
                        Escopo presenca = new Escopo(escopo);
                        declarar(
                                f.get(1),
                                f.get(1),
                                Simbolo.Categoria.VARIAVEL,
                                new TipoSemantico.Inteiro(false, 8),
                                List.of(),
                                presenca);
                        visitar(f.get(2), presenca);
                        resto = 3;
                    }
                    for (No filho : f.subList(resto, f.size())) visitar(filho, escopo);
                }
                case "Para" -> {
                    Escopo cabecalho = new Escopo(escopo);
                    for (No filho : f) visitar(filho, cabecalho);
                }
                default -> {
                    for (No filho : f) visitar(filho, escopo);
                }
            }
        }

        private void declarar(
                No declaracao,
                No nome,
                Simbolo.Categoria categoria,
                TipoSemantico tipo,
                List<TipoSemantico> parametros,
                Escopo escopo) {
            Simbolo simbolo = new Simbolo(texto(nome), categoria, tipo, parametros, declaracao);
            if (escopo.declarar(simbolo)) {
                tabela.add(simbolo);
            } else {
                erro(nome, "Declaração duplicada no mesmo escopo: " + simbolo.nome());
            }
            vinculos.put(declaracao, simbolo);
            vinculos.put(nome, simbolo);
        }

        private void vincular(No uso, No nome, Escopo escopo, boolean chamada) {
            Simbolo simbolo = escopo.resolver(texto(nome));
            if (simbolo == null) {
                erro(nome, "Não foi declarado: " + texto(nome));
                return;
            }
            vinculos.put(uso, simbolo);
            if (chamada != simbolo.chamavel()) {
                erro(nome, "Categoria inadequada para " + (chamada ? "chamada: " : "valor: ") + simbolo.nome());
            }
        }

        private TipoSemantico tipo(No tipo) {
            try {
                return TipoSemantico.ler(tipo.nome());
            } catch (IllegalArgumentException e) {
                erro(tipo, "Tipo inválido: " + e.getMessage());
                return TipoSemantico.Basico.ERRO;
            }
        }

        private String texto(No nome) {
            return nome.nome().substring("Nome ".length());
        }

        private void erro(No no, String mensagem) {
            problemas.add(new ResultadoNomes.Problema(no, mensagem));
        }
    }
}
