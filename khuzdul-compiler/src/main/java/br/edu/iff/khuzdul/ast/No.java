package br.edu.iff.khuzdul.ast;

import java.util.List;

public record No(String nome, int linha, int coluna, List<No> filhos) {
    public No {
        filhos = List.copyOf(filhos);
    }

    public boolean contem(String procurado) {
        return nome.equals(procurado) || filhos.stream().anyMatch(filho -> filho.contem(procurado));
    }

    public void imprimir(String recuo) {
        System.out.println(recuo + nome + " [" + linha + ":" + coluna + "]");
        for (No filho : filhos) {
            filho.imprimir(recuo + "  ");
        }
    }
}
