package br.edu.iff.khuzdul.semantica;

import br.edu.iff.khuzdul.ast.No;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class VerificadorInicializacao {
    private final List<String> erros = new ArrayList<>();
    private ResultadoNomes nomes;

    public List<String> verificar(No programa, ResultadoNomes nomes) {
        this.nomes = nomes;
        Set<Simbolo> pendentes = new LinkedHashSet<>();
        for (No parte : programa.filhos()) {
            if (parte.nome().equals("Variável") && parte.filhos().size() == 2) {
                Simbolo simbolo = nomes.simboloDe(parte).get();
                if (simbolo.tipo() == TipoSemantico.Basico.INSTANTE) {
                    pendentes.add(simbolo);
                }
            }
            if (parte.nome().equals("Inicialização")) {
                visitar(parte.filhos().get(0), pendentes);
            }
        }
        for (Simbolo simbolo : pendentes) {
            erro(simbolo.declaracao().filhos().get(1), simbolo.nome() + " não foi inicializado em mahignin");
        }
        return erros;
    }

    private void visitar(No no, Set<Simbolo> pendentes) {
        List<No> f = no.filhos();
        switch (no.nome()) {
            case "Atribuição" -> {
                visitar(f.get(1), pendentes);
                if (f.get(0).nome().startsWith("Nome ")) {
                    pendentes.remove(nomes.simboloDe(f.get(0)).get());
                } else {
                    visitar(f.get(0), pendentes);
                }
            }
            case "Chamada" -> {
                f.stream().skip(1).forEach(filho -> visitar(filho, pendentes));
                for (Simbolo simbolo : pendentes) {
                    erro(
                            no,
                            "Chamada de " + nomes.simboloDe(no).get().nome() + " antes de inicializar "
                                    + simbolo.nome());
                }
            }
            case "Se" -> {
                visitar(f.get(0), pendentes);
                List<No> blocos =
                        f.stream().filter(filho -> filho.nome().equals("Bloco")).toList();
                caminhos(blocos, blocos.size() == 2, pendentes);
            }
            case "Seleção" -> {
                visitar(f.get(0), pendentes);
                caminhos(f.subList(1, f.size()), f.get(f.size() - 1).nome().equals("Bloco"), pendentes);
            }
            case "Enquanto", "Repetição contada", "Para" -> {
                visitar(f.get(0), pendentes);
                Set<Simbolo> corpo = new LinkedHashSet<>(pendentes);
                f.stream().skip(1).forEach(filho -> visitar(filho, corpo));
            }
            case "Faça enquanto" -> {
                boolean interrompe = no.contem("idrib") || no.contem("idrinat");
                Set<Simbolo> corpo = interrompe ? new LinkedHashSet<>(pendentes) : pendentes;
                f.forEach(filho -> visitar(filho, corpo));
            }
            case "innik" -> {
                for (Simbolo simbolo : pendentes) {
                    erro(no, "mahignin termina antes de inicializar " + simbolo.nome());
                }
                pendentes.clear();
            }
            default -> {
                if (no.nome().startsWith("Nome ")) {
                    nomes.simboloDe(no)
                            .filter(pendentes::contains)
                            .ifPresent(simbolo -> erro(no, simbolo.nome() + " usado antes de ser inicializado"));
                }
                f.forEach(filho -> visitar(filho, pendentes));
            }
        }
    }

    private void caminhos(List<No> blocos, boolean completo, Set<Simbolo> pendentes) {
        Set<Simbolo> restantes = completo ? new LinkedHashSet<>() : new LinkedHashSet<>(pendentes);
        for (No bloco : blocos) {
            Set<Simbolo> caminho = new LinkedHashSet<>(pendentes);
            visitar(bloco, caminho);
            restantes.addAll(caminho);
        }
        pendentes.retainAll(restantes);
    }

    private void erro(No no, String mensagem) {
        erros.add("Erro semântico em " + no.linha() + ":" + no.coluna() + " - " + mensagem);
    }
}
