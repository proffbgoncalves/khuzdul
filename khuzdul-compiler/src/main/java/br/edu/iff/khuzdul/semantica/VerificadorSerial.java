package br.edu.iff.khuzdul.semantica;

import br.edu.iff.khuzdul.ast.No;
import java.util.ArrayList;
import java.util.List;

public class VerificadorSerial {
    private final List<String> erros = new ArrayList<>();
    private No inicio;

    public List<String> verificar(No programa) {
        for (No parte : programa.filhos()) {
            if (parte.nome().equals("Inicialização")) {
                inicio = parte.filhos().get(0).filhos().stream()
                        .filter(no ->
                                !no.nome().equals("Variável") && !no.nome().equals("Constante"))
                        .findFirst()
                        .filter(no -> no.nome().equals("mahignin_aglâb"))
                        .orElse(null);
            }
        }
        visitar(programa);
        return erros;
    }

    private void visitar(No no) {
        switch (no.nome()) {
            case "mahignin_aglâb" -> {
                if (no != inicio) {
                    erro(no, "mahignin_aglâb deve ser o primeiro comando de mahignin");
                }
            }
            case "ikdis", "ikdis_zadkh", "ikdis_gimon", "imkib" -> {
                if (inicio == null) {
                    erro(no, no.nome() + " exige mahignin_aglâb no início de mahignin");
                }
            }
        }
        no.filhos().forEach(this::visitar);
    }

    private void erro(No no, String mensagem) {
        erros.add("Erro semântico em " + no.linha() + ":" + no.coluna() + " - " + mensagem);
    }
}
