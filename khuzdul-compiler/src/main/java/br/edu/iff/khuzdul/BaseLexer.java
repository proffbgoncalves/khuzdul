package br.edu.iff.khuzdul;

import java.text.Normalizer;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.misc.Interval;

public abstract class BaseLexer extends Lexer {
    protected BaseLexer(CharStream input) {
        super(input);
    }

    public static class ErroLexico extends RuntimeException {
        private final Interval intervalo;

        ErroLexico(int linha, int coluna, String mensagem, Interval intervalo) {
            super("Erro léxico em " + linha + ":" + coluna + " - " + mensagem);
            this.intervalo = intervalo;
        }

        public Interval intervalo() {
            return intervalo;
        }
    }

    private ErroLexico erro(String mensagem) {
        return erro(mensagem, Math.max(_tokenStartCharIndex, _input.index() - 1));
    }

    private ErroLexico erro(String mensagem, int fim) {
        return new ErroLexico(
                _tokenStartLine, _tokenStartCharPositionInLine, mensagem, Interval.of(_tokenStartCharIndex, fim));
    }

    @Override
    public void notifyListeners(LexerNoViableAltException causa) {
        String inicio = _input.getText(Interval.of(_tokenStartCharIndex, _tokenStartCharIndex));
        if (inicio.equals("\"")) throw erro("string inválida ou sem fechamento");
        if (inicio.equals(".") && Character.isDigit(_input.LA(_tokenStartCharIndex + 2 - _input.index()))) {
            throw erroNumerico();
        }
        throw erro("caractere inesperado: " + inicio);
    }

    @Override
    public Token emit() {
        if (getType() == KhuzdulLexer.ID) {
            String original = getText();
            String nome = Normalizer.normalize(original, Normalizer.Form.NFC);
            if (!nome.equals(original)) {
                Token normalizado = new KhuzdulLexer(CharStreams.fromString(nome)).nextToken();
                setText(nome);
                setType(normalizado.getType());
            }
        }
        if (getType() == KhuzdulLexer.INT_LITERAL || getType() == KhuzdulLexer.FLOAT_LITERAL) {
            if (continuaNumeral(_input.LA(1))) throw erroNumerico();
        }
        if (getType() == KhuzdulLexer.SLASH && _input.LA(1) == '*') {
            throw erro("comentário de bloco sem fechamento", _input.index());
        }
        return super.emit();
    }

    private ErroLexico erroNumerico() {
        int offset = 1;
        while (continuaNumeral(_input.LA(offset))) {
            int atual = _input.LA(offset++);
            int proximo = _input.LA(offset);
            if ((atual == 'e' || atual == 'E') && (proximo == '+' || proximo == '-')) offset++;
        }
        int fim = _input.index() + offset - 2;
        String candidato = _input.getText(Interval.of(_tokenStartCharIndex, fim));
        return erro("numeral inválido: " + candidato, fim);
    }

    private boolean continuaNumeral(int c) {
        int categoria = Character.getType(c);
        return Character.isLetterOrDigit(c)
                || c == '_'
                || c == '.'
                || categoria == Character.NON_SPACING_MARK
                || categoria == Character.COMBINING_SPACING_MARK
                || categoria == Character.ENCLOSING_MARK;
    }
}
