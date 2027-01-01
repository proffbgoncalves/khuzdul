package br.edu.iff.khuzdul.ast;

import static br.edu.iff.khuzdul.KhuzdulParser.*;

import br.edu.iff.khuzdul.KhuzdulParserBaseVisitor;
import java.util.ArrayList;
import java.util.List;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.tree.TerminalNode;

public class ASTBuilder extends KhuzdulParserBaseVisitor<No> {
    private No no(String nome, Token origem, List<No> filhos) {
        return new No(nome, origem.getLine(), origem.getCharPositionInLine(), filhos);
    }

    private No folha(String nome, ParserRuleContext ctx) {
        return no(nome, ctx.getStart(), List.of());
    }

    private No grupo(String nome, ParserRuleContext ctx) {
        List<No> filhos = new ArrayList<>();
        for (int i = 0; i < ctx.getChildCount(); i++) {
            No filho = visit(ctx.getChild(i));
            if (filho != null) filhos.add(filho);
        }
        return no(nome, ctx.getStart(), filhos);
    }

    @Override
    public No visitTerminal(TerminalNode terminal) {
        Token t = terminal.getSymbol();
        return switch (t.getType()) {
            case ID -> no("Nome " + t.getText(), t, List.of());
            case INT_LITERAL -> no("Inteiro " + t.getText(), t, List.of());
            case DIGITAL_PIN, ANALOG_PIN, VOID -> no(t.getText(), t, List.of());
            default -> null;
        };
    }

    private No binaria(ParserRuleContext ctx) {
        No esquerda = visit(ctx.getChild(0));
        for (int i = 1; i < ctx.getChildCount(); i += 2) {
            TerminalNode operador = (TerminalNode) ctx.getChild(i);
            No direita = visit(ctx.getChild(i + 1));
            esquerda = no(operador.getText(), operador.getSymbol(), List.of(esquerda, direita));
        }
        return esquerda;
    }

    @Override
    public No visitPrograma(ProgramaContext ctx) {
        return grupo("Programa", ctx);
    }

    @Override
    public No visitBlocoHardware(BlocoHardwareContext ctx) {
        return grupo("Recursos", ctx);
    }

    @Override
    public No visitBlocoSetup(BlocoSetupContext ctx) {
        return grupo("Inicialização", ctx);
    }

    @Override
    public No visitBlocoLoop(BlocoLoopContext ctx) {
        return grupo("Repetição principal", ctx);
    }

    @Override
    public No visitRecurso(RecursoContext ctx) {
        return grupo("Recurso", ctx);
    }

    @Override
    public No visitFuncao(FuncaoContext ctx) {
        return grupo("Rotina", ctx);
    }

    @Override
    public No visitParametro(ParametroContext ctx) {
        return grupo("Parâmetro", ctx);
    }

    @Override
    public No visitDeclaracaoConstante(DeclaracaoConstanteContext ctx) {
        return grupo("Constante", ctx);
    }

    @Override
    public No visitDeclaracaoVariavel(DeclaracaoVariavelContext ctx) {
        return grupo("Variável", ctx);
    }

    @Override
    public No visitBloco(BlocoContext ctx) {
        return grupo("Bloco", ctx);
    }

    @Override
    public No visitComandoIf(ComandoIfContext ctx) {
        return grupo("Se", ctx);
    }

    @Override
    public No visitComandoSwitch(ComandoSwitchContext ctx) {
        return grupo("Seleção", ctx);
    }

    @Override
    public No visitCasoSwitch(CasoSwitchContext ctx) {
        return grupo("Caso", ctx);
    }

    @Override
    public No visitComandoWhile(ComandoWhileContext ctx) {
        return grupo("Enquanto", ctx);
    }

    @Override
    public No visitComandoRepeat(ComandoRepeatContext ctx) {
        return grupo("Repetição contada", ctx);
    }

    @Override
    public No visitComandoDo(ComandoDoContext ctx) {
        return grupo("Faça enquanto", ctx);
    }

    @Override
    public No visitAtribuicao(AtribuicaoContext ctx) {
        return grupo("Atribuição", ctx);
    }

    @Override
    public No visitChamada(ChamadaContext ctx) {
        return grupo("Chamada", ctx);
    }

    @Override
    public No visitListaExpressoes(ListaExpressoesContext ctx) {
        return grupo("Lista", ctx);
    }

    @Override
    public No visitDeclaracaoGlobal(DeclaracaoGlobalContext ctx) {
        if (ctx.declaracaoConstante() != null) return visit(ctx.declaracaoConstante());
        return grupo("Variável", ctx);
    }

    @Override
    public No visitTipo(TipoContext ctx) {
        return folha(ctx.getText(), ctx);
    }

    @Override
    public No visitTipoRecurso(TipoRecursoContext ctx) {
        return folha(ctx.getText(), ctx);
    }

    @Override
    public No visitTipoInteiro(TipoInteiroContext ctx) {
        return folha(ctx.getText(), ctx);
    }

    @Override
    public No visitLargura(LarguraContext ctx) {
        return folha(ctx.getText(), ctx);
    }

    @Override
    public No visitLiteral(LiteralContext ctx) {
        return folha(ctx.getText(), ctx);
    }

    @Override
    public No visitReferencia(ReferenciaContext ctx) {
        if (ctx.expressao() == null) return visit(ctx.ID());
        return grupo("Índice", ctx);
    }

    @Override
    public No visitComando(ComandoContext ctx) {
        if (ctx.ACTION() != null) return grupo("Ação", ctx);
        if (ctx.SERIAL_BEGIN() != null || ctx.RETURN() != null || ctx.BREAK() != null || ctx.CONTINUE() != null) {
            return grupo(ctx.getStart().getText(), ctx);
        }
        return visit(ctx.getChild(0));
    }

    @Override
    public No visitAcao(AcaoContext ctx) {
        if (ctx.chamada() != null) return visit(ctx.chamada());
        return grupo(ctx.getStart().getText(), ctx);
    }

    @Override
    public No visitComandoFor(ComandoForContext ctx) {
        List<No> filhos = new ArrayList<>();
        filhos.add(parteFor("Início", ctx.inicioFor(), ctx.SEMI(0)));
        filhos.add(parteFor("Condição", ctx.expressao(), ctx.SEMI(1)));
        filhos.add(parteFor("Passo", ctx.passoFor(), ctx.RPAREN()));
        filhos.add(visit(ctx.bloco()));
        return no("Para", ctx.getStart(), filhos);
    }

    private No parteFor(String nome, ParserRuleContext parte, TerminalNode fim) {
        if (parte == null) return no(nome, fim.getSymbol(), List.of());
        return no(nome, parte.getStart(), List.of(visit(parte)));
    }

    @Override
    public No visitInicioFor(InicioForContext ctx) {
        if (ctx.passoFor() != null) return visit(ctx.passoFor());
        return grupo("Variável", ctx);
    }

    @Override
    public No visitPassoFor(PassoForContext ctx) {
        if (ctx.atribuicao() != null) return visit(ctx.atribuicao());
        return grupo("Ação", ctx);
    }

    @Override
    public No visitExpressaoOu(ExpressaoOuContext ctx) {
        return binaria(ctx);
    }

    @Override
    public No visitExpressaoE(ExpressaoEContext ctx) {
        return binaria(ctx);
    }

    @Override
    public No visitExpressaoRelacional(ExpressaoRelacionalContext ctx) {
        return binaria(ctx);
    }

    @Override
    public No visitExpressaoAditiva(ExpressaoAditivaContext ctx) {
        return binaria(ctx);
    }

    @Override
    public No visitExpressaoMultiplicativa(ExpressaoMultiplicativaContext ctx) {
        return binaria(ctx);
    }

    @Override
    public No visitExpressaoUnaria(ExpressaoUnariaContext ctx) {
        if (ctx.expressaoPrimaria() != null) return visit(ctx.expressaoPrimaria());
        return grupo(ctx.getStart().getText(), ctx);
    }

    @Override
    public No visitExpressaoPrimaria(ExpressaoPrimariaContext ctx) {
        if (ctx.getChildCount() == 1 && !(ctx.getChild(0) instanceof TerminalNode)) {
            return visit(ctx.getChild(0));
        }
        if (ctx.getStart().getType() == LPAREN) return visit(ctx.expressao());
        if (ctx.LBRACK() != null) return visit(ctx.listaExpressoes());
        if (ctx.FLOAT() != null || ctx.tipoInteiro() != null)
            return grupo("Conversão " + ctx.getChild(0).getText(), ctx);
        return grupo(ctx.getStart().getText(), ctx);
    }

    @Override
    public No visitOperacaoBits(OperacaoBitsContext ctx) {
        return grupo(ctx.getStart().getText(), ctx);
    }
}
