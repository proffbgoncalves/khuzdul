package br.edu.iff.khuzdul.semantica;

public interface TipoSemantico {
    enum Basico implements TipoSemantico {
        LOGICO, REAL, NIVEL, DURACAO, INSTANTE, TEXTO, BYTE_OPCIONAL, VAZIO
    }

    enum Recurso implements TipoSemantico {
        ENTRADA_DIGITAL, ENTRADA_PULLUP, ENTRADA_ANALOGICA, SAIDA_DIGITAL, SAIDA_PWM
    }

    record Inteiro(boolean comSinal, int largura) implements TipoSemantico {}

    record Vetor(TipoSemantico elemento, int tamanho) implements TipoSemantico {}
}
