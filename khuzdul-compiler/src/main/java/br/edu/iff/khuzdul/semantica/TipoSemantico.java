package br.edu.iff.khuzdul.semantica;

import java.math.BigInteger;

public interface TipoSemantico {
    enum Basico implements TipoSemantico {
        LOGICO,
        REAL,
        NIVEL,
        DURACAO,
        INSTANTE,
        TEXTO,
        BYTE_OPCIONAL,
        VAZIO,
        NUMERAL,
        ERRO
    }

    enum Recurso implements TipoSemantico {
        ENTRADA_DIGITAL,
        ENTRADA_PULLUP,
        ENTRADA_ANALOGICA,
        SAIDA_DIGITAL,
        SAIDA_PWM
    }

    record Inteiro(boolean comSinal, int largura) implements TipoSemantico {
        public BigInteger minimo() {
            return comSinal ? BigInteger.TWO.pow(largura - 1).negate() : BigInteger.ZERO;
        }

        public BigInteger maximo() {
            return BigInteger.TWO.pow(comSinal ? largura - 1 : largura).subtract(BigInteger.ONE);
        }

        @Override
        public String toString() {
            return (comSinal ? "khaishu<" : "gimon<") + largura + ">";
        }
    }

    record Vetor(TipoSemantico elemento, int tamanho) implements TipoSemantico {}

    static TipoSemantico ler(String texto) {
        if (texto.startsWith("[")) {
            int separador = texto.lastIndexOf(';');
            BigInteger tamanho = numeral(texto.substring(separador + 1, texto.length() - 1));
            if (tamanho == null || tamanho.signum() <= 0 || tamanho.bitLength() > 15) {
                throw new IllegalArgumentException("tamanho de vetor inválido em " + texto);
            }
            return new Vetor(ler(texto.substring(1, separador)), tamanho.intValue());
        }
        return switch (texto) {
            case "khaishu" -> new Inteiro(true, 32);
            case "gimon" -> new Inteiro(false, 8);
            case "abkât" -> Basico.LOGICO;
            case "azrumab" -> Basico.REAL;
            case "azdâr" -> Basico.NIVEL;
            case "adrân" -> Basico.DURACAO;
            case "adrân<imkib_adrân>" -> Basico.INSTANTE;
            case "mazarb" -> Basico.TEXTO;
            case "gimon_fa_asrâj" -> Basico.BYTE_OPCIONAL;
            case "asrâj" -> Basico.VAZIO;
            case "jindîn" -> Recurso.ENTRADA_DIGITAL;
            case "jindîn_zudrâ" -> Recurso.ENTRADA_PULLUP;
            case "jindîn_khaishu" -> Recurso.ENTRADA_ANALOGICA;
            case "yamar" -> Recurso.SAIDA_DIGITAL;
            case "yamar_shâlakbashd" -> Recurso.SAIDA_PWM;
            default -> {
                int abre = texto.indexOf('<');
                String base = abre < 0 ? texto : texto.substring(0, abre);
                if (!base.equals("khaishu") && !base.equals("gimon")) {
                    throw new IllegalArgumentException("tipo desconhecido " + texto);
                }
                yield new Inteiro(base.equals("khaishu"), largura(texto.substring(abre)));
            }
        };
    }

    static int largura(String texto) {
        BigInteger largura = numeral(texto.substring(1, texto.length() - 1));
        if (largura == null
                || largura.bitLength() > 6
                || (largura.intValue() != 8 && largura.intValue() != 16 && largura.intValue() != 32)) {
            throw new IllegalArgumentException(
                    "largura " + texto.substring(1, texto.length() - 1) + " não permitida; use 8, 16 ou 32");
        }
        return largura.intValue();
    }

    static BigInteger numeral(String texto) {
        try {
            if (texto.startsWith("0x")) return new BigInteger(texto.substring(2), 16);
            if (texto.startsWith("0b")) return new BigInteger(texto.substring(2), 2);
            return new BigInteger(texto);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
