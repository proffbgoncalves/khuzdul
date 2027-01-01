package br.edu.iff.khuzdul.semantica;

import br.edu.iff.khuzdul.ast.No;
import java.util.ArrayList;
import java.util.List;

public class VerificadorRetorno {
    public List<String> verificar(No programa) {
        List<String> erros = new ArrayList<>();
        for (No parte : programa.filhos()) {
            List<No> f = parte.filhos();
            if (parte.nome().equals("Rotina") && !f.get(0).nome().equals("asrâj") && !retorna(f.get(f.size() - 1))) {
                No nome = f.get(1);
                erros.add("Erro semântico em " + nome.linha() + ":" + nome.coluna()
                        + " - A função " + nome.nome().substring("Nome ".length())
                        + " deve retornar um valor em todos os caminhos");
            }
        }
        return erros;
    }

    private boolean retorna(No no) {
        List<No> f = no.filhos();
        return switch (no.nome()) {
            case "innik" -> true;
            case "Bloco", "Caso" -> f.stream().anyMatch(this::retorna);
            case "Se" -> {
                List<No> blocos =
                        f.stream().filter(filho -> filho.nome().equals("Bloco")).toList();
                yield blocos.size() == 2 && blocos.stream().allMatch(this::retorna);
            }
            case "Seleção" ->
                f.get(f.size() - 1).nome().equals("Bloco") && f.stream().skip(1).allMatch(this::retorna);
            case "Faça enquanto" -> retorna(f.get(0)) && !no.contem("idrib") && !no.contem("idrinat");
            case "Enquanto" -> f.get(0).nome().equals("baktul") && !no.contem("idrib");
            default -> false;
        };
    }
}
