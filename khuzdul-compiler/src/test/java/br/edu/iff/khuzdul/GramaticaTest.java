package br.edu.iff.khuzdul;

import static io.github.wacew.answerr.Gate.Refused.Kind.*;
import static io.github.wacew.answerr.GateAssertions.*;
import static org.junit.jupiter.api.Assertions.*;

import br.edu.iff.khuzdul.ast.ASTBuilder;
import br.edu.iff.khuzdul.ast.No;
import io.github.wacew.answerr.Answer;
import io.github.wacew.answerr.Expr;
import io.github.wacew.answerr.Family;
import io.github.wacew.answerr.Gate;
import io.github.wacew.answerr.Lexeme;
import io.github.wacew.answerr.Precedence;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.antlr.v4.runtime.CharStreams;
import org.junit.jupiter.api.Test;

public class GramaticaTest {

    private static final Precedence PRECEDENCIA = Precedence.lowestFirst()
            .left("fa")
            .left("ra")
            .nonassoc("==", "!=", "<", "<=", ">", ">=")
            .left("+", "-")
            .left("*", "/", "%")
            .prefix("lu", "-");

    private static final Gate<Expr> EXPRESSAO = Gate.of(
                    KhuzdulLexer::new, KhuzdulParser::new, KhuzdulParser::expressao, PRECEDENCIA::lower)
            .lexicalErrors(BaseLexer.ErroLexico.class, BaseLexer.ErroLexico::intervalo);

    private static final Gate<Expr> AST = Gate.of(
                    KhuzdulLexer::new, KhuzdulParser::new, KhuzdulParser::expressao, new ASTBuilder()::visit)
            .map(GramaticaTest::expressao)
            .lexicalErrors(BaseLexer.ErroLexico.class, BaseLexer.ErroLexico::intervalo);

    private static final Gate<String> PROGRAMA = Gate.of(
                    KhuzdulLexer::new, KhuzdulParser::new, KhuzdulParser::programa, new ASTBuilder()::visit)
            .map(GramaticaTest::semPosicoes)
            .lexicalErrors(BaseLexer.ErroLexico.class, BaseLexer.ErroLexico::intervalo)
            .capacity(limites -> limites.ambiguities(0));

    private static Expr expressao(No no) {
        List<No> f = no.filhos();
        return switch (f.size()) {
            case 0 -> new Expr.Atom(no.nome().replaceFirst("^Nome ", ""));
            case 1 -> new Expr.Unary(no.nome(), expressao(f.get(0)));
            default -> new Expr.Binary(no.nome(), expressao(f.get(0)), expressao(f.get(1)));
        };
    }

    private static String semPosicoes(No no) {
        return no.nome() + no.filhos().stream().map(GramaticaTest::semPosicoes).toList();
    }

    private static final Gate<List<Lexeme>> LEXER =
            Gate.lexer(KhuzdulLexer::new).lexicalErrors(BaseLexer.ErroLexico.class, BaseLexer.ErroLexico::intervalo);

    private static final Pattern NUMERAL =
            Pattern.compile("0b[01]+|0x[0-9a-fA-F]+|(0|[1-9][0-9]*)([.][0-9]+)?(e[0-9]+)?");

    private List<Path> arquivos(String pasta) throws IOException {
        try (Stream<Path> caminhos = Files.walk(Path.of("testes", pasta))) {
            List<Path> arquivos = caminhos.filter(caminho -> caminho.toString().endsWith(".kh"))
                    .sorted()
                    .toList();
            assertFalse(arquivos.isEmpty());
            return arquivos;
        }
    }

    @Test
    public void deveSeguirAPrecedencia() {
        assertAdmits(EXPRESSAO, "a + b * c", "(a + (b * c))");
        assertAdmits(EXPRESSAO, "a - b - c", "((a - b) - c)");
        assertAdmits(EXPRESSAO, "lu a ra b fa c", "(((lu a) ra b) fa c)");
        assertRefuses(EXPRESSAO, "a < b < c", TRAILING, 1, 6, "<");
    }

    @Test
    public void deveConcordarComATabelaDePrecedencia() {
        Family expressoes = Family.words("1 ( ) lu - * + < ra fa", 5);
        assertIff(EXPRESSAO, PRECEDENCIA, expressoes);
        assertIff(AST, PRECEDENCIA, expressoes);
    }

    @Test
    public void deveCombinarOsOperadoresBinarios() {
        List<String> operadores = List.of("fa", "ra", "==", "!=", "<", "<=", ">", ">=", "+", "-", "*", "/", "%");
        Family expressoes = Family.product(List.of("a"), operadores, List.of("b"), operadores, List.of("c"));
        assertIff(EXPRESSAO, PRECEDENCIA, expressoes);
        assertIff(AST, PRECEDENCIA, expressoes);
    }

    @Test
    public void quebraDeLinhaDeveValerComoPontoEVirgula() {
        List<String> comandos = List.of(
                "gimon a = b",
                "a = b",
                "a = b[0]",
                "a[0] = -b",
                "[gimon; 1] v = [1]",
                "imhil f(b)",
                "imhil ikdis b",
                "innik",
                "innik b",
                "idrib",
                "imihhil {} ina b",
                "a = imkib");
        for (String primeiro : comandos) {
            for (String segundo : comandos) {
                String inicio = "garakh {}\nmahignin {}\nigiggin {\n" + primeiro;
                String esperado =
                        assertAdmits(PROGRAMA, inicio + "; " + segundo + "; }").run();
                assertValue(PROGRAMA, inicio + "\n" + segundo + "\n}", esperado);
            }
        }
    }

    @Test
    public void palavrasReservadasDevemAceitarAcentoDecomposto() {
        for (String palavra : List.of("nî", "abkât", "azdâr", "zudrâ", "jindîn_zudrâ", "mahignin_aglâb")) {
            int tipo = new KhuzdulLexer(CharStreams.fromString(palavra))
                    .nextToken()
                    .getType();
            assertNotEquals(KhuzdulLexer.ID, tipo);
            assertTokens(LEXER, Normalizer.normalize(palavra, Normalizer.Form.NFD), token(tipo, palavra));
        }
    }

    @Test
    public void deveAceitarOsProgramasValidos() throws IOException {
        for (String pasta : List.of("lexico/validos", "sintaxe/validos", "semantica")) {
            for (Path arquivo : arquivos(pasta)) {
                PROGRAMA.certify(Files.readString(arquivo), Answer.of(arquivo));
            }
        }
    }

    @Test
    public void deveReconhecerSomenteNumeraisValidos() {
        Family finais = Family.words(List.of("0", "1", "7", "a", "b", "e", "x", ".", "_"), "", 4);
        Family numerais = finais.map(fim -> "0" + fim).concat(finais.map(fim -> "1" + fim));
        assertLanguage(LEXER, texto -> NUMERAL.matcher(texto).matches(), numerais);
    }

    @Test
    public void deveSepararOsTokens() {
        assertTokens(
                LEXER,
                "0xFE-0b10",
                token(KhuzdulLexer.INT_LITERAL, "0xFE"),
                token(KhuzdulLexer.MINUS, "-"),
                token(KhuzdulLexer.INT_LITERAL, "0b10"));
        assertTokens(
                LEXER,
                "n = 2.5e-2",
                token(KhuzdulLexer.ID, "n"),
                token(KhuzdulLexer.ASSIGN, "="),
                token(KhuzdulLexer.FLOAT_LITERAL, "2.5e-2"));
        assertTokens(LEXER, "\"///*\" // fim", token(KhuzdulLexer.STRING_LITERAL, "\"///*\""));
    }

    @Test
    public void deveRecusarOsErrosLexicos() throws IOException {
        for (Path arquivo : arquivos("lexico/invalidos")) {
            assertRefuses(PROGRAMA, Files.readString(arquivo), LEXICAL, Answer.of(arquivo));
        }
        assertRefuses(LEXER, "n = 007", LEXICAL, 1, 4, "007");
        assertRefuses(EXPRESSAO, "a + 0b102 * b", LEXICAL, 1, 4, "0b102");
        assertRefuses(AST, "2contador + 1", LEXICAL, 1, 0, "2contador");
        assertRefuses(LEXER, "/* sem fim", LEXICAL, 1, 0, "/*");
        assertRefuses(LEXER, "n = 1\n@", LEXICAL, 2, 0);
    }

    @Test
    public void deveRecusarOsErrosSintaticos() throws IOException {
        for (Path arquivo : arquivos("sintaxe/invalidos")) {
            assertRefuses(PROGRAMA, Files.readString(arquivo), SYNTAX, Answer.of(arquivo));
        }
        assertRefuses(EXPRESSAO, "1 + * 3", SYNTAX, 1, 4, "*");
    }
}
