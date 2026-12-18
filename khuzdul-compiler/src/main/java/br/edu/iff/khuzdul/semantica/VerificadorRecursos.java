package br.edu.iff.khuzdul.semantica;

import br.edu.iff.khuzdul.ast.No;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class VerificadorRecursos {
    private static final Set<Integer> PWM = Set.of(2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 44, 45, 46);

    public List<String> verificar(No programa) {
        List<String> erros = new ArrayList<>();
        Map<Integer, String> usados = new HashMap<>();
        for (No recurso : programa.filhos().get(0).filhos()) {
            List<No> f = recurso.filhos();
            String tipo = f.get(0).nome();
            String nome = f.get(1).nome().substring("Nome ".length());
            boolean analogico = f.get(2).nome().equals("zirak_khaishu");
            No numero = f.get(3);
            BigInteger valor = TipoSemantico.numeral(numero.nome().substring("Inteiro ".length()));
            if (tipo.equals("jindîn_khaishu") != analogico) {
                erros.add(erro(f.get(2), tipo + (analogico ? " não usa zirak_khaishu" : " exige zirak_khaishu")));
                continue;
            }
            int limite = analogico ? 15 : 69;
            if (valor.compareTo(BigInteger.valueOf(limite)) > 0) {
                erros.add(erro(numero, "O Mega não tem o " + (analogico ? "canal analógico " : "pino ") + valor));
                continue;
            }
            int pino = analogico ? 54 + valor.intValue() : valor.intValue();
            if (tipo.equals("yamar_shâlakbashd") && !PWM.contains(pino)) {
                erros.add(erro(numero, "O pino " + pino + " não tem PWM no Mega"));
            }
            String anterior = usados.putIfAbsent(pino, nome);
            if (anterior != null) {
                erros.add(erro(numero, "O pino " + pino + " já é usado por " + anterior));
            }
        }
        return erros;
    }

    private String erro(No no, String mensagem) {
        return "Erro semântico em " + no.linha() + ":" + no.coluna() + " - " + mensagem;
    }
}
