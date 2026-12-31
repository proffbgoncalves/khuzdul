package br.edu.iff.khuzdul.semantica;

import br.edu.iff.khuzdul.ast.No;
import java.util.ArrayList;
import java.util.List;

public class VerificadorLacos {
    public List<String> verificar(No programa) {
        List<String> erros = new ArrayList<>();
        visitar(programa, false, erros);
        return erros;
    }

    private void visitar(No no, boolean dentroDeLaco, List<String> erros) {
        switch (no.nome()) {
            case "Enquanto", "Para", "Faça enquanto", "Repetição contada" -> dentroDeLaco = true;
            case "idrib", "idrinat" -> {
                if (!dentroDeLaco) {
                    erros.add("Erro semântico em " + no.linha() + ":" + no.coluna()
                            + " - " + no.nome() + " fora de um laço");
                }
            }
        }
        for (No filho : no.filhos()) {
            visitar(filho, dentroDeLaco, erros);
        }
    }
}
