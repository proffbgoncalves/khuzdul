package br.edu.iff.khuzdul.semantica;

import br.edu.iff.khuzdul.KhuzdulLexer;
import br.edu.iff.khuzdul.KhuzdulParser;
import br.edu.iff.khuzdul.Main;
import br.edu.iff.khuzdul.ast.ASTBuilder;
import br.edu.iff.khuzdul.ast.No;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class VerificadorTiposTest {

    private No arvore(String igiggin) {
        String fonte = "garakh {}\nmahignin {}\nigiggin {\n" + igiggin + "\n}\n";
        KhuzdulParser parser = new KhuzdulParser(new CommonTokenStream(new KhuzdulLexer(CharStreams.fromString(fonte))));
        No arvore = new ASTBuilder().visit(parser.programa());
        assertEquals(0, parser.getNumberOfSyntaxErrors());
        return arvore;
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

    @Test
    public void deveMarcarIndiceCalculado() {
        No arvore = arvore("[gimon; 3] valores = [1, 2, 3]\ngimon i = 1\ngimon valor = valores[i]");
        ResultadoTipos tipos = new VerificadorTipos().analisar(arvore, new ResolvedorNomes().analisar(arvore));
        assertTrue(tipos.exigeVerificacaoDeLimites(procurar(arvore, "Índice")));
    }

    @Test
    public void deveConferirOsProgramasDeTeste() throws IOException {
        List<Path> arquivos;
        try (Stream<Path> caminhos = Files.walk(Path.of("testes/semantica"))) {
            arquivos = caminhos.filter(caminho -> caminho.toString().endsWith(".kh")).sorted().toList();
        }
        assertFalse(arquivos.isEmpty());
        for (Path arquivo : arquivos) {
            String fonte = Files.readString(arquivo);
            String esperado = fonte.lines().filter(linha -> linha.startsWith("// Esperado e observado: "))
                    .findFirst().orElseThrow().substring("// Esperado e observado: ".length());
            KhuzdulParser parser = new KhuzdulParser(new CommonTokenStream(new KhuzdulLexer(CharStreams.fromString(fonte))));
            List<String> erros = Main.erros(new ASTBuilder().visit(parser.programa()));
            String observado = erros.isEmpty() ? "sem erros semânticos" : String.join(" | ", erros);
            assertEquals(esperado, observado, arquivo.toString());
        }
    }
}
