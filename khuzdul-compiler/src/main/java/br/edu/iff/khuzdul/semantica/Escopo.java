package br.edu.iff.khuzdul.semantica;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.Map;

public class Escopo {
    private final Escopo pai;
    private final Map<String, Simbolo> locais = new LinkedHashMap<>();

    public Escopo(Escopo pai) {
        this.pai = pai;
    }

    public boolean declarar(Simbolo simbolo) {
        String nome = Normalizer.normalize(simbolo.nome(), Normalizer.Form.NFC);
        if (locais.containsKey(nome)) {
            return false;
        }
        locais.put(nome, simbolo);
        return true;
    }

    public Simbolo resolver(String nome) {
        String chave = Normalizer.normalize(nome, Normalizer.Form.NFC);
        Simbolo simbolo = locais.get(chave);
        if (simbolo == null && pai != null) {
            return pai.resolver(chave);
        }
        return simbolo;
    }
}
