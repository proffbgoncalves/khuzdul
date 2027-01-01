package br.edu.iff.khuzdul.semantica;

import br.edu.iff.khuzdul.ast.No;
import java.util.ArrayList;
import java.util.List;

public class VerificadorRecursao {
    public List<String> verificar(No programa, ResultadoNomes nomes) {
        List<String> erros = new ArrayList<>();
        for (No parte : programa.filhos()) {
            if (parte.nome().equals("Rotina")) {
                Simbolo rotina = nomes.simboloDe(parte).get();
                if (chama(parte, rotina, nomes, new ArrayList<>())) {
                    No nome = parte.filhos().get(1);
                    erros.add("Erro semântico em " + nome.linha() + ":" + nome.coluna() + " - Recursão proibida: "
                            + rotina.nome());
                }
            }
        }
        return erros;
    }

    private boolean chama(No no, Simbolo procurada, ResultadoNomes nomes, List<String> visitadas) {
        if (no.nome().equals("Chamada")) {
            Simbolo chamada = nomes.simboloDe(no).get();
            if (chamada.nome().equals(procurada.nome())) {
                return true;
            }
            if (!visitadas.contains(chamada.nome())) {
                visitadas.add(chamada.nome());
                if (chama(chamada.declaracao(), procurada, nomes, visitadas)) {
                    return true;
                }
            }
        }
        for (No filho : no.filhos()) {
            if (chama(filho, procurada, nomes, visitadas)) {
                return true;
            }
        }
        return false;
    }
}
