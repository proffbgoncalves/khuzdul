package br.edu.iff.khuzdul.semantica;

import static io.github.wacew.answerr.GateAssertions.assertAdmits;
import static io.github.wacew.answerr.GateAssertions.assertIff;
import static org.junit.jupiter.api.Assertions.*;

import br.edu.iff.khuzdul.BaseLexer;
import br.edu.iff.khuzdul.KhuzdulLexer;
import br.edu.iff.khuzdul.KhuzdulParser;
import br.edu.iff.khuzdul.Main;
import br.edu.iff.khuzdul.ast.ASTBuilder;
import br.edu.iff.khuzdul.ast.No;
import io.github.wacew.answerr.Answer;
import io.github.wacew.answerr.Family;
import io.github.wacew.answerr.Gate;
import io.github.wacew.answerr.Meaning;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

public class VerificadorTiposTest {

    private static final Gate<No> PROGRAMA = Gate.of(
                    KhuzdulLexer::new, KhuzdulParser::new, KhuzdulParser::programa, new ASTBuilder()::visit)
            .lexicalErrors(BaseLexer.ErroLexico.class, BaseLexer.ErroLexico::intervalo);

    private static final Gate<Boolean> ACEITO =
            PROGRAMA.map(arvore -> Main.erros(arvore).isEmpty());

    private static final Map<String, String> TIPOS =
            Map.of("1", "numeral", "g", "gimon", "k", "khaishu", "z", "azrumab", "b", "abkât", "n", "azdâr");

    private No arvore(String igiggin) {
        String fonte = "garakh {}\nmahignin {}\nigiggin {\n" + igiggin + "\n}\n";
        return assertAdmits(PROGRAMA, fonte).run();
    }

    private No procurar(No no, String nome) {
        if (no.nome().equals(nome)) {
            return no;
        }
        for (No filho : no.filhos()) {
            No encontrado = procurar(filho, nome);
            if (encontrado != null) {
                return encontrado;
            }
        }
        return null;
    }

    private TipoSemantico tipo(String igiggin, String nome) {
        No arvore = arvore(igiggin);
        ResultadoNomes nomes = new ResolvedorNomes().analisar(arvore);
        ResultadoTipos tipos = new VerificadorTipos().analisar(arvore, nomes);
        assertTrue(tipos.semErrosNestaEtapa());
        return tipos.tipoDe(procurar(arvore, nome)).get();
    }

    private ResultadoTipos tipos(String igiggin) {
        No arvore = arvore(igiggin);
        return new VerificadorTipos().analisar(arvore, new ResolvedorNomes().analisar(arvore));
    }

    @Test
    public void deveRetornarTipoDeLiteralFloat() {
        assertEquals(TipoSemantico.Basico.REAL, tipo("azrumab valor = 2.0", "2.0"));
    }

    @Test
    public void deveRetornarTipoDeLiteralLogico() {
        assertEquals(TipoSemantico.Basico.LOGICO, tipo("abkât valor = baktul", "baktul"));
    }

    @Test
    public void deveRetornarTipoDeLiteralNivel() {
        assertEquals(TipoSemantico.Basico.NIVEL, tipo("azdâr valor = zudrâ", "zudrâ"));
    }

    @Test
    public void deveRetornarTipoDeLiteralTexto() {
        assertEquals(TipoSemantico.Basico.TEXTO, tipo("therdul mazarb valor = \"Teste\"", "\"Teste\""));
    }

    @Test
    public void numeralDeveAssumirOTipoDaVariavel() {
        assertEquals(new TipoSemantico.Inteiro(false, 16), tipo("gimon<16> valor = 1000", "1000"));
    }

    @Test
    public void deveRetornarTipoDeUmaSomaDeInteiros() {
        assertEquals(new TipoSemantico.Inteiro(false, 8), tipo("gimon valor = 1\ngimon soma = valor + 2", "+"));
    }

    @Test
    public void deveRetornarTipoDeUmaSomaDeFloats() {
        assertEquals(TipoSemantico.Basico.REAL, tipo("azrumab valor = 1.0\nazrumab soma = valor + 2.0", "+"));
    }

    @Test
    public void deveRetornarErroNaSomaDeInteiroEFloat() {
        assertFalse(tipos("gimon valor = 1\nazrumab soma = 2.0 + valor").semErrosNestaEtapa());
    }

    @Test
    public void deveRetornarErroComNumeralForaDaFaixa() {
        assertFalse(tipos("gimon valor = 256").semErrosNestaEtapa());
    }

    private Meaning<Boolean> regra(Predicate<String[]> regra) {
        return fonte ->
                Optional.of(regra.test(fonte.lines().skip(3).findFirst().get().split(" ")));
    }

    private boolean cabe(String[] linha) {
        int largura = Integer.parseInt(linha[0].replaceAll("[^0-9]", ""));
        long valor = Long.parseLong(linha[3]);
        if (linha[0].startsWith("gimon")) {
            return valor >= 0 && valor < 1L << largura;
        }
        return valor >= -(1L << largura - 1) && valor < 1L << largura - 1;
    }

    private boolean operacaoValida(String[] linha) {
        String esquerda = TIPOS.get(linha[3]);
        String operador = linha[4];
        String direita = TIPOS.get(linha[5]);
        List<String> inteiros = List.of("gimon", "khaishu", "numeral");
        boolean inteiro = inteiros.contains(esquerda) && inteiros.contains(direita);
        if (inteiro && esquerda.equals("numeral")) {
            esquerda = direita;
        } else if (inteiro && direita.equals("numeral")) {
            direita = esquerda;
        }
        if (!esquerda.equals(direita)) {
            return false;
        }
        boolean numero = inteiro || esquerda.equals("azrumab");
        return switch (operador) {
            case "+", "-", "*", "/" -> numero && resultado(linha[0], esquerda);
            case "%" -> inteiro && resultado(linha[0], esquerda);
            case "<", "<=", ">", ">=" -> numero && linha[0].equals("abkât");
            case "ra", "fa" -> esquerda.equals("abkât") && linha[0].equals("abkât");
            default -> linha[0].equals("abkât");
        };
    }

    private boolean resultado(String destino, String tipo) {
        return destino.equals(tipo)
                || tipo.equals("numeral") && List.of("gimon", "khaishu").contains(destino);
    }

    @Test
    public void deveConcordarComAFaixaDosInteiros() {
        Family declaracoes = Family.product(
                List.of("gimon<8>", "gimon<16>", "gimon<32>", "khaishu<8>", "khaishu<16>", "khaishu<32>"),
                List.of("valor ="),
                List.of(
                        "-2147483649",
                        "-2147483648",
                        "-32769",
                        "-32768",
                        "-129",
                        "-128",
                        "-1",
                        "0",
                        "127",
                        "128",
                        "255",
                        "256",
                        "32767",
                        "32768",
                        "65535",
                        "65536",
                        "2147483647",
                        "2147483648",
                        "4294967295",
                        "4294967296"));
        assertIff(
                ACEITO,
                regra(this::cabe),
                declaracoes.map(linha -> "garakh {}\nmahignin {}\nigiggin {\n" + linha + "\n}"));
    }

    @Test
    public void deveConcordarComATabelaDeOperadores() {
        List<String> operandos = List.of("1", "g", "k", "z", "b", "n");
        Family operacoes = Family.product(
                List.of("gimon", "khaishu", "azrumab", "abkât", "azdâr"),
                List.of("resultado ="),
                operandos,
                List.of("+", "-", "*", "/", "%", "==", "!=", "<", "<=", ">", ">=", "ra", "fa"),
                operandos);
        String inicio = "garakh {} gimon g = 1; khaishu k = 1; azrumab z = 1.0; abkât b = baktul; azdâr n = bazir\n"
                + "mahignin {}\nigiggin {\n";
        assertIff(ACEITO, regra(this::operacaoValida), operacoes.map(linha -> inicio + linha + "\n}"));
    }

    @Test
    public void deveMarcarIndiceCalculado() {
        No arvore = arvore("[gimon; 3] valores = [1, 2, 3]\ngimon i = 1\ngimon valor = valores[i]");
        ResultadoTipos tipos = new VerificadorTipos().analisar(arvore, new ResolvedorNomes().analisar(arvore));
        assertTrue(tipos.exigeVerificacaoDeLimites(procurar(arvore, "Índice")));
    }

    private List<Path> arquivos(String pasta) throws IOException {
        try (Stream<Path> caminhos = Files.list(Path.of("testes/semantica", pasta))) {
            List<Path> arquivos = caminhos.sorted().toList();
            assertFalse(arquivos.isEmpty());
            return arquivos;
        }
    }

    @Test
    public void deveAceitarOsProgramasValidos() throws IOException {
        for (Path arquivo : arquivos("validos")) {
            No arvore = PROGRAMA.certify(Files.readString(arquivo), Answer.of(arquivo))
                    .run();
            assertEquals(List.of(), Main.erros(arvore), arquivo.toString());
        }
    }

    @Test
    public void deveRecusarOsProgramasInvalidos() throws IOException {
        for (Path arquivo : arquivos("invalidos")) {
            No arvore = PROGRAMA.certify(Files.readString(arquivo), Answer.of(arquivo))
                    .run();
            assertFalse(Main.erros(arvore).isEmpty(), arquivo.toString());
        }
    }

    @Test
    public void deveInformarLinhaColunaEMensagem() {
        assertEquals(
                List.of("Erro semântico em 4:14 - 256 não cabe em gimon<8> (0 a 255)"),
                Main.erros(arvore("gimon valor = 256")));
    }
}
