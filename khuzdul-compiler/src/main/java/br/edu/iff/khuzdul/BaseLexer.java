package br.edu.iff.khuzdul;

import java.text.Normalizer;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.misc.Interval;

public abstract class BaseLexer extends Lexer {
    protected BaseLexer(CharStream input) {
        super(input);
    }

    public static class ErroLexico extends RuntimeException {
        ErroLexico(int linha, int coluna, String mensagem) {
            super("Erro léxico em " + linha + ":" + coluna + " - " + mensagem);
        }
    }

    private ErroLexico erro(String mensagem) {
        return new ErroLexico(_tokenStartLine, _tokenStartCharPositionInLine, mensagem);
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
                // A forma NFC também pode ser uma palavra reservada.
                Token normalizado = new KhuzdulLexer(CharStreams.fromString(nome)).nextToken();
                setText(nome);
                setType(normalizado.getType());
            }
        }
        if (getType() == KhuzdulLexer.INT_LITERAL || getType() == KhuzdulLexer.FLOAT_LITERAL) {
            if (continuaNumeral(_input.LA(1))) throw erroNumerico();
        }
        // Um comentário fechado já teria sido consumido pela regra BLOCK_COMMENT.
        if (getType() == KhuzdulLexer.SLASH && _input.LA(1) == '*') {
            throw erro("comentário de bloco sem fechamento");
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
        String candidato = _input.getText(Interval.of(_tokenStartCharIndex, _input.index() + offset - 2));
        return erro("numeral inválido: " + candidato);
    }

    private boolean continuaNumeral(int c) {
        int categoria = Character.getType(c);
        return Character.isLetterOrDigit(c) || c == '_' || c == '.'
                || categoria == Character.NON_SPACING_MARK
                || categoria == Character.COMBINING_SPACING_MARK
                || categoria == Character.ENCLOSING_MARK;
    }
}
