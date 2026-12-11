package br.edu.iff.khuzdul;

import br.edu.iff.khuzdul.ast.ASTBuilder;
import br.edu.iff.khuzdul.ast.No;
import java.io.IOException;
import java.nio.file.Path;
import org.antlr.v4.runtime.*;

public class Main {
    public static void main(String[] args) throws IOException {
        CharStream input;
        if (args.length == 0) {
            try (java.io.InputStream stream = Main.class.getResourceAsStream("/avaliacao_aluno.kh")) {
                if (stream == null) {
                    throw new IOException("Exemplo Khuzdul não encontrado.");
                }
                input = CharStreams.fromStream(stream);
            }
        } else {
            input = CharStreams.fromPath(Path.of(args[0]));
        }

        KhuzdulLexer lexer = new KhuzdulLexer(input);
        ErrosLexicos erros = new ErrosLexicos();
        lexer.addErrorListener(erros);
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        try {
            tokens.fill();
        } catch (BaseLexer.ErroLexico erro) {
            System.err.println(erro.getMessage());
            return;
        }
        for (Token token : tokens.getTokens()) {
            System.out.printf("%d:%d %-18s %s%n", token.getLine(), token.getCharPositionInLine(), lexer.getVocabulary().getSymbolicName(token.getType()), token.getText());
        }
        KhuzdulParser parser = new KhuzdulParser(tokens);
        KhuzdulParser.ProgramaContext programa = parser.programa();
        if (!erros.encontrados && parser.getNumberOfSyntaxErrors() == 0) {
            System.out.println(programa.toStringTree(parser));
            No arvore = new ASTBuilder().visit(programa);
            System.out.println("AST");
            arvore.imprimir("");
        }
    }

    private static class ErrosLexicos extends BaseErrorListener {
        boolean encontrados;

        @Override
        public void syntaxError(Recognizer<?, ?> origem, Object simbolo, int linha,
                int coluna, String mensagem, RecognitionException erro) {
            encontrados = true;
        }
    }
}
