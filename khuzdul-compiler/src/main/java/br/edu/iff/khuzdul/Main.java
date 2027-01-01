package br.edu.iff.khuzdul;

import br.edu.iff.khuzdul.ast.ASTBuilder;
import br.edu.iff.khuzdul.ast.No;
import br.edu.iff.khuzdul.semantica.ResolvedorNomes;
import br.edu.iff.khuzdul.semantica.ResultadoNomes;
import br.edu.iff.khuzdul.semantica.ResultadoTipos;
import br.edu.iff.khuzdul.semantica.Simbolo;
import br.edu.iff.khuzdul.semantica.VerificadorInicializacao;
import br.edu.iff.khuzdul.semantica.VerificadorLacos;
import br.edu.iff.khuzdul.semantica.VerificadorRecursao;
import br.edu.iff.khuzdul.semantica.VerificadorRecursos;
import br.edu.iff.khuzdul.semantica.VerificadorRetorno;
import br.edu.iff.khuzdul.semantica.VerificadorSerial;
import br.edu.iff.khuzdul.semantica.VerificadorTipos;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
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
            System.out.printf(
                    "%d:%d %-18s %s%n",
                    token.getLine(),
                    token.getCharPositionInLine(),
                    lexer.getVocabulary().getSymbolicName(token.getType()),
                    token.getText());
        }
        KhuzdulParser parser = new KhuzdulParser(tokens);
        KhuzdulParser.ProgramaContext programa = parser.programa();
        if (!erros.encontrados && parser.getNumberOfSyntaxErrors() == 0) {
            System.out.println(programa.toStringTree(parser));
            No arvore = new ASTBuilder().visit(programa);
            System.out.println("AST");
            arvore.imprimir("");
            analisar(arvore);
        }
    }

    public static List<String> erros(No arvore) {
        List<String> erros = new ArrayList<>();
        ResultadoNomes nomes = new ResolvedorNomes().analisar(arvore);
        for (ResultadoNomes.Problema problema : nomes.problemas()) {
            erros.add(erro(problema.no(), problema.mensagem()));
        }
        if (nomes.semErrosDeNomes()) {
            ResultadoTipos tipos = new VerificadorTipos().analisar(arvore, nomes);
            for (ResultadoTipos.Problema problema : tipos.problemas()) {
                erros.add(erro(problema.no(), problema.mensagem()));
            }
            erros.addAll(new VerificadorRecursao().verificar(arvore, nomes));
            erros.addAll(new VerificadorInicializacao().verificar(arvore, nomes));
        }
        erros.addAll(new VerificadorRetorno().verificar(arvore));
        erros.addAll(new VerificadorSerial().verificar(arvore));
        erros.addAll(new VerificadorLacos().verificar(arvore));
        erros.addAll(new VerificadorRecursos().verificar(arvore));
        return erros;
    }

    private static void analisar(No arvore) {
        List<String> erros = erros(arvore);
        if (!erros.isEmpty()) {
            erros.forEach(System.err::println);
            return;
        }
        System.out.println("Tabela de símbolos");
        for (Simbolo simbolo : new ResolvedorNomes().analisar(arvore).tabela()) {
            System.out.printf(
                    "%d:%d %-16s %-12s %s%s%n",
                    simbolo.declaracao().linha(),
                    simbolo.declaracao().coluna(),
                    simbolo.nome(),
                    simbolo.categoria(),
                    simbolo.tipo(),
                    simbolo.chamavel() ? " " + simbolo.parametros() : "");
        }
    }

    private static String erro(No no, String mensagem) {
        return "Erro semântico em " + no.linha() + ":" + no.coluna() + " - " + mensagem;
    }

    private static class ErrosLexicos extends BaseErrorListener {
        boolean encontrados;

        @Override
        public void syntaxError(
                Recognizer<?, ?> origem,
                Object simbolo,
                int linha,
                int coluna,
                String mensagem,
                RecognitionException erro) {
            encontrados = true;
        }
    }
}
