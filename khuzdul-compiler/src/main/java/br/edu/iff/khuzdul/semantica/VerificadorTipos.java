package br.edu.iff.khuzdul.semantica;

import br.edu.iff.khuzdul.ast.No;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class VerificadorTipos {

    private static final TipoSemantico.Inteiro BYTE = new TipoSemantico.Inteiro(false, 8);

    public ResultadoTipos analisar(No programa, ResultadoNomes nomes) {
        Objects.requireNonNull(programa);
        Objects.requireNonNull(nomes);

        if (!nomes.semErrosDeNomes()) {
            throw new IllegalArgumentException("Corrija os erros de nomes antes de verificar tipos.");
        }

        return new Sessao(nomes).analisar(programa);
    }

    private static final class Sessao {

        private final ResultadoNomes nomes;
        private final Map<No, TipoSemantico> tipos = new IdentityHashMap<>();
        private final List<ResultadoTipos.Problema> problemas = new ArrayList<>();
        private final Set<No> limites = Collections.newSetFromMap(new IdentityHashMap<>());

        Sessao(ResultadoNomes nomes) {
            this.nomes = nomes;
        }

        private ResultadoTipos analisar(No programa) {
            for (No parte : programa.filhos()) {
                switch (parte.nome()) {
                    case "Recursos" -> parte.filhos().forEach(this::verificarRecurso);
                    case "Variável", "Constante" -> this.verificarDeclaracao(parte);
                    case "Rotina" -> this.verificarRotina(parte);
                    default -> this.verificarComando(parte.filhos().get(0), Optional.empty());
                }
            }
            return new ResultadoTipos(this.tipos, this.problemas, this.limites);
        }

        private TipoSemantico tipoDe(No expressao) {
            String nome = expressao.nome();
            List<No> f = expressao.filhos();

            TipoSemantico tipo;
            if (nome.startsWith("Nome ")) {
                tipo = this.nome(expressao);
            } else if (nome.startsWith("Conversão ")) {
                tipo = this.conversao(expressao);
            } else {
                tipo = switch (nome) {
                    case "Chamada" -> this.chamada(expressao, true);
                    case "Índice" -> this.indice(expressao);
                    case "Lista" -> new TipoSemantico.Vetor(this.tipoDe(f.get(0)), f.size());
                    case "imkib" -> TipoSemantico.Basico.BYTE_OPCIONAL;
                    case "imkib_adrân" -> TipoSemantico.Basico.INSTANTE;
                    case "imkib_azdâr" ->
                        this.leitura(
                                expressao,
                                TipoSemantico.Basico.NIVEL,
                                TipoSemantico.Recurso.ENTRADA_DIGITAL,
                                TipoSemantico.Recurso.ENTRADA_PULLUP);
                    case "imkib_khaishu" ->
                        this.leitura(
                                expressao,
                                new TipoSemantico.Inteiro(false, 16),
                                TipoSemantico.Recurso.ENTRADA_ANALOGICA);
                    case "adrân" -> this.duracao(expressao);
                    case "ra_lakham", "fa_lakham", "fa_lu_ra_lakham", "lu_lakham", "ubnus_lakham", "uhgur_lakham" ->
                        this.bits(expressao);
                    case "lu" -> this.unaria(expressao);
                    case "-" -> f.size() == 1 ? this.unaria(expressao) : this.binaria(expressao);
                    case "+", "*", "/", "%", "==", "!=", "<", "<=", ">", ">=", "ra", "fa" -> this.binaria(expressao);
                    default -> this.literal(expressao);
                };
            }

            this.tipos.put(expressao, tipo);

            return tipo;
        }

        private TipoSemantico literal(No literal) {
            String texto = literal.nome();

            if (texto.equals("baktul") || texto.equals("hahdul")) {
                return TipoSemantico.Basico.LOGICO;
            }
            if (texto.equals("zudrâ") || texto.equals("bazir")) {
                return TipoSemantico.Basico.NIVEL;
            }
            if (texto.startsWith("\"")) {
                return TipoSemantico.Basico.TEXTO;
            }
            if (TipoSemantico.numeral(texto) != null) {
                return TipoSemantico.Basico.NUMERAL;
            }
            try {
                if (Float.isInfinite(Float.parseFloat(texto))) {
                    return this.erro(literal, texto + " não cabe em azrumab");
                }
                return TipoSemantico.Basico.REAL;
            } catch (NumberFormatException e) {
                return this.erro(literal, "Categoria de literal desconhecida: " + texto);
            }
        }

        private TipoSemantico nome(No nome) {
            Simbolo simbolo = this.simbolo(nome);

            if (simbolo.tipo() == TipoSemantico.Basico.ERRO || simbolo.tipo() == TipoSemantico.Basico.VAZIO) {
                return this.erro(nome, "Símbolo sem tipo de valor válido: " + simbolo.nome());
            }

            return simbolo.tipo();
        }

        private boolean inteiro(TipoSemantico tipo) {
            return tipo instanceof TipoSemantico.Inteiro || tipo == TipoSemantico.Basico.NUMERAL;
        }

        private boolean numerico(TipoSemantico tipo) {
            return this.inteiro(tipo) || tipo == TipoSemantico.Basico.REAL;
        }

        private TipoSemantico unaria(No unaria) {
            TipoSemantico operando = this.tipoDe(unaria.filhos().get(0));

            if (operando == TipoSemantico.Basico.ERRO) {
                return TipoSemantico.Basico.ERRO;
            }

            if (unaria.nome().equals("-") && this.numerico(operando)) {
                return operando;
            }

            if (unaria.nome().equals("lu") && operando == TipoSemantico.Basico.LOGICO) {
                return TipoSemantico.Basico.LOGICO;
            }

            return this.erro(unaria, "Operador " + unaria.nome() + " incompatível com " + operando);
        }

        private TipoSemantico unificar(No binaria, TipoSemantico esquerda, TipoSemantico direita) {
            if (esquerda.equals(direita) && this.numerico(esquerda)) {
                return esquerda;
            }

            if (esquerda == TipoSemantico.Basico.NUMERAL && direita instanceof TipoSemantico.Inteiro tipo) {
                return this.cabe(binaria.filhos().get(0), tipo) ? tipo : TipoSemantico.Basico.ERRO;
            }

            if (direita == TipoSemantico.Basico.NUMERAL && esquerda instanceof TipoSemantico.Inteiro tipo) {
                return this.cabe(binaria.filhos().get(1), tipo) ? tipo : TipoSemantico.Basico.ERRO;
            }

            return null;
        }

        private TipoSemantico binaria(No binaria) {
            TipoSemantico esquerda = this.tipoDe(binaria.filhos().get(0));

            TipoSemantico direita = this.tipoDe(binaria.filhos().get(1));

            if (esquerda == TipoSemantico.Basico.ERRO || direita == TipoSemantico.Basico.ERRO) {
                return TipoSemantico.Basico.ERRO;
            }

            String operador = binaria.nome();

            if (List.of("ra", "fa").contains(operador)) {
                if (esquerda == TipoSemantico.Basico.LOGICO && direita == TipoSemantico.Basico.LOGICO) {
                    return TipoSemantico.Basico.LOGICO;
                }
                return this.erro(binaria, "Operador " + operador + " incompatível com " + esquerda + " e " + direita);
            }

            TipoSemantico comum = this.unificar(binaria, esquerda, direita);

            if (comum == TipoSemantico.Basico.ERRO) {
                return TipoSemantico.Basico.ERRO;
            }

            if (List.of("/", "%").contains(operador)
                    && comum != null
                    && this.zero(binaria.filhos().get(1))) {
                return this.erro(binaria, "Divisão por zero");
            }

            if (List.of("+", "-", "*", "/").contains(operador) && comum != null) {
                return comum;
            }

            if (operador.equals("%") && comum != null && this.inteiro(comum)) {
                return comum;
            }

            if (List.of("<", "<=", ">", ">=").contains(operador) && comum != null) {
                return TipoSemantico.Basico.LOGICO;
            }

            if (List.of("==", "!=").contains(operador)) {
                if (comum != null) {
                    return TipoSemantico.Basico.LOGICO;
                }

                if (esquerda.equals(direita) && this.basicoComparavel(esquerda)) {
                    return TipoSemantico.Basico.LOGICO;
                }
            }

            return this.erro(binaria, "Operador " + operador + " incompatível com " + esquerda + " e " + direita);
        }

        private boolean zero(No expressao) {
            if (expressao.nome().equals("-") && expressao.filhos().size() == 1) {
                return this.zero(expressao.filhos().get(0));
            }

            BigInteger inteiro = TipoSemantico.numeral(expressao.nome());

            if (inteiro != null) {
                return inteiro.signum() == 0;
            }

            return this.tipos.get(expressao) == TipoSemantico.Basico.REAL
                    && expressao.filhos().isEmpty()
                    && !expressao.nome().startsWith("Nome ")
                    && Float.parseFloat(expressao.nome()) == 0;
        }

        private boolean basicoComparavel(TipoSemantico tipo) {
            return tipo == TipoSemantico.Basico.LOGICO
                    || tipo == TipoSemantico.Basico.NIVEL
                    || tipo == TipoSemantico.Basico.DURACAO
                    || tipo == TipoSemantico.Basico.INSTANTE;
        }

        private TipoSemantico conversao(No conversao) {
            No valor = conversao.filhos().get(conversao.filhos().size() - 1);

            TipoSemantico origem = this.tipoDe(valor);

            TipoSemantico destino;
            try {
                destino = TipoSemantico.ler(conversao.nome().substring("Conversão ".length()));
            } catch (IllegalArgumentException e) {
                return this.erro(conversao, "Tipo inválido: " + e.getMessage());
            }

            if (origem == TipoSemantico.Basico.ERRO) {
                return TipoSemantico.Basico.ERRO;
            }

            if (!this.numerico(origem)) {
                return this.erro(valor, "Conversão para " + destino + " exige número, recebeu " + origem);
            }

            return destino;
        }

        private TipoSemantico bits(No operacao) {
            List<No> f = operacao.filhos();

            TipoSemantico.Inteiro tipo;
            try {
                tipo = new TipoSemantico.Inteiro(
                        false, TipoSemantico.largura(f.get(0).nome()));
            } catch (IllegalArgumentException e) {
                return this.erro(f.get(0), "Tipo inválido: " + e.getMessage());
            }

            boolean valido = true;

            for (No operando : f.subList(1, f.size())) {
                TipoSemantico recebido = this.tipoDe(operando);

                if (recebido != TipoSemantico.Basico.ERRO && !this.inteiro(recebido)) {
                    this.erro(operando, "Operação " + operacao.nome() + " exige inteiro, recebeu " + recebido);
                    valido = false;
                }
            }

            return valido ? tipo : TipoSemantico.Basico.ERRO;
        }

        private TipoSemantico leitura(No leitura, TipoSemantico resultado, TipoSemantico.Recurso... aceitos) {
            return this.recurso(leitura.filhos().get(0), leitura.nome(), aceitos)
                    ? resultado
                    : TipoSemantico.Basico.ERRO;
        }

        private TipoSemantico duracao(No duracao) {
            BigInteger divisor =
                    TipoSemantico.numeral(duracao.filhos().get(1).nome().substring("Inteiro ".length()));

            if (divisor.signum() == 0) {
                return this.erro(duracao, "A duração adrân não pode ter divisor zero");
            }

            return TipoSemantico.Basico.DURACAO;
        }

        private TipoSemantico indice(No indice) {
            TipoSemantico base = this.tipoDe(indice.filhos().get(0));

            TipoSemantico posicao = this.tipoDe(indice.filhos().get(1));

            if (posicao != TipoSemantico.Basico.ERRO && !this.inteiro(posicao)) {
                this.erro(indice.filhos().get(1), "O índice deve ser inteiro, recebeu " + posicao);
            }

            if (base == TipoSemantico.Basico.ERRO) {
                return TipoSemantico.Basico.ERRO;
            }

            if (!(base instanceof TipoSemantico.Vetor vetor)) {
                return this.erro(indice, "Indexação exige vetor, recebeu " + base);
            }

            if (!this.inteiro(posicao)) {
                return TipoSemantico.Basico.ERRO;
            }

            Optional<BigInteger> conhecido = this.valorLiteral(indice.filhos().get(1));

            if (conhecido.isPresent()) {
                BigInteger n = conhecido.get();

                if (n.signum() < 0 || n.compareTo(BigInteger.valueOf(vetor.tamanho())) >= 0) {
                    return this.erro(indice, "Índice " + n + " fora do intervalo 0 a " + (vetor.tamanho() - 1));
                }
            } else {
                this.limites.add(indice);
            }

            return vetor.elemento();
        }

        private Optional<BigInteger> valorLiteral(No expressao) {
            BigInteger valor = TipoSemantico.numeral(expressao.nome());

            if (valor != null && expressao.filhos().isEmpty()) {
                return Optional.of(valor);
            }

            if (expressao.nome().equals("-") && expressao.filhos().size() == 1) {
                return this.valorLiteral(expressao.filhos().get(0)).map(BigInteger::negate);
            }

            return Optional.empty();
        }

        private boolean cabe(No valor, TipoSemantico.Inteiro tipo) {
            Optional<BigInteger> conhecido = this.valorLiteral(valor);

            if (conhecido.isPresent()) {
                BigInteger n = conhecido.get();

                if (n.compareTo(tipo.minimo()) < 0 || n.compareTo(tipo.maximo()) > 0) {
                    this.erro(valor, n + " não cabe em " + tipo + " (" + tipo.minimo() + " a " + tipo.maximo() + ")");
                    return false;
                }
            }

            this.tipos.put(valor, tipo);

            return true;
        }

        private TipoSemantico erro(No no, String mensagem) {
            this.problemas.add(new ResultadoTipos.Problema(no, mensagem));

            return TipoSemantico.Basico.ERRO;
        }

        private Simbolo simbolo(No no) {
            return this.nomes
                    .simboloDe(no)
                    .orElseThrow(() ->
                            new IllegalStateException("Ocorrência sem vínculo: use a mesma AST da resolução de nomes"));
        }

        private void verificarRecurso(No recurso) {
            List<No> f = recurso.filhos();

            Simbolo simbolo = this.simbolo(recurso);

            boolean saida = simbolo.tipo() == TipoSemantico.Recurso.SAIDA_DIGITAL
                    || simbolo.tipo() == TipoSemantico.Recurso.SAIDA_PWM;

            if (f.size() > 4 && !saida) {
                this.erro(f.get(4), "A entrada " + simbolo.nome() + " não recebe valor inicial");
            } else if (f.size() > 4) {
                TipoSemantico esperado =
                        simbolo.tipo() == TipoSemantico.Recurso.SAIDA_PWM ? BYTE : TipoSemantico.Basico.NIVEL;
                this.compativel(esperado, f.get(4));
            } else if (saida) {
                this.erro(f.get(1), "A saída " + simbolo.nome() + " precisa de valor inicial");
            }
        }

        private boolean recurso(No nome, String operacao, TipoSemantico.Recurso... aceitos) {
            TipoSemantico tipo = this.tipoDe(nome);

            if (tipo == TipoSemantico.Basico.ERRO) {
                return false;
            }

            if (List.of(aceitos).contains(tipo)) {
                return true;
            }

            this.erro(nome, "Operação " + operacao + " exige recurso " + List.of(aceitos) + ", recebeu " + tipo);

            return false;
        }

        private void verificarDeclaracao(No declaracao) {
            List<No> f = declaracao.filhos();

            Simbolo simbolo = this.simbolo(declaracao);

            if (f.size() > 2) {
                this.compativel(simbolo.tipo(), f.get(2));
            } else if (simbolo.tipo() != TipoSemantico.Basico.INSTANTE) {
                this.erro(
                        f.get(1), "Somente adrân<imkib_adrân> global pode ficar sem inicializador: " + simbolo.nome());
            }
        }

        private void verificarComando(No comando, Optional<Simbolo> rotina) {
            List<No> f = comando.filhos();

            switch (comando.nome()) {
                case "Bloco", "Início", "Passo" -> {
                    for (No linha : f) {
                        this.verificarComando(linha, rotina);
                    }
                }

                case "Variável", "Constante" -> this.verificarDeclaracao(comando);

                case "Atribuição" -> this.verificarAtribuicao(comando);

                case "Ação" -> this.verificarAcao(f.get(0));

                case "innik" -> this.verificarRetorno(comando, rotina);

                case "idrib", "idrinat", "mahignin_aglâb" -> {}

                case "Se" -> {
                    if (f.get(1).nome().startsWith("Nome ")) {
                        TipoSemantico tipo = this.tipoDe(f.get(0));

                        if (tipo != TipoSemantico.Basico.ERRO && tipo != TipoSemantico.Basico.BYTE_OPCIONAL) {
                            this.erro(f.get(0), "A forma com du exige gimon_fa_asrâj, recebeu " + tipo);
                        }
                    } else {
                        this.exigirBooleano(f.get(0));
                    }

                    for (No filho : f) {
                        if (filho.nome().equals("Bloco")) {
                            this.verificarComando(filho, rotina);
                        }
                    }
                }

                case "Seleção" -> this.verificarSelecao(comando, rotina);

                case "Enquanto" -> {
                    this.exigirBooleano(f.get(0));
                    this.verificarComando(f.get(1), rotina);
                }

                case "Faça enquanto" -> {
                    this.verificarComando(f.get(0), rotina);
                    this.exigirBooleano(f.get(1));
                }

                case "Repetição contada" -> {
                    TipoSemantico tipo = this.tipoDe(f.get(0));

                    if (tipo != TipoSemantico.Basico.ERRO && !this.inteiro(tipo)) {
                        this.erro(f.get(0), "A contagem de iggin deve ser inteira, recebeu " + tipo);
                    }

                    this.verificarComando(f.get(1), rotina);
                }

                case "Para" -> {
                    this.verificarComando(f.get(0), rotina);

                    if (!f.get(1).filhos().isEmpty()) {
                        this.exigirBooleano(f.get(1).filhos().get(0));
                    }

                    this.verificarComando(f.get(2), rotina);
                    this.verificarComando(f.get(3), rotina);
                }

                default -> this.erro(comando, "Comando ainda não implementado: " + comando.nome());
            }
        }

        private void verificarAcao(No acao) {
            List<No> f = acao.filhos();

            switch (acao.nome()) {
                case "Chamada" -> this.chamada(acao, false);

                case "ikdis", "ikdis_zadkh" -> {
                    TipoSemantico tipo = this.tipoDe(f.get(0));

                    if (tipo instanceof TipoSemantico.Vetor
                            || tipo instanceof TipoSemantico.Recurso
                            || tipo == TipoSemantico.Basico.BYTE_OPCIONAL) {
                        this.erro(f.get(0), "Valor não imprimível: " + tipo);
                    }
                }

                case "ikdis_gimon" -> this.compativel(BYTE, f.get(0));

                case "itdin" -> this.compativel(TipoSemantico.Basico.DURACAO, f.get(0));

                case "ikdis_azdâr" -> {
                    this.compativel(TipoSemantico.Basico.NIVEL, f.get(0));
                    this.recurso(f.get(1), acao.nome(), TipoSemantico.Recurso.SAIDA_DIGITAL);
                }

                case "ikdis_shâlakbashd" -> {
                    this.recurso(f.get(0), acao.nome(), TipoSemantico.Recurso.SAIDA_PWM);
                    this.compativel(BYTE, f.get(1));
                }

                default -> this.erro(acao, "Ação ainda não implementada: " + acao.nome());
            }
        }

        private void verificarSelecao(No selecao, Optional<Simbolo> rotina) {
            List<No> f = selecao.filhos();

            TipoSemantico seletor = this.tipoDe(f.get(0));

            boolean valido = this.inteiro(seletor)
                    || seletor == TipoSemantico.Basico.LOGICO
                    || seletor == TipoSemantico.Basico.NIVEL;

            if (seletor != TipoSemantico.Basico.ERRO && !valido) {
                this.erro(f.get(0), "ibjib aceita inteiro, abkât ou azdâr, recebeu " + seletor);
            }

            Set<String> vistos = new HashSet<>();

            for (No filho : f.subList(1, f.size())) {
                if (!filho.nome().equals("Caso")) {
                    this.verificarComando(filho, rotina);
                    continue;
                }

                No valor = filho.filhos().get(0);

                String chave =
                        this.valorLiteral(valor).map(BigInteger::toString).orElse(valor.nome());

                if (!vistos.add(chave)) {
                    this.erro(valor, "Caso duplicado: " + valor.nome());
                } else if (seletor instanceof TipoSemantico.Inteiro tipo) {
                    this.compativel(tipo, valor);
                } else if (valido) {
                    TipoSemantico tipoCaso = this.tipoDe(valor);

                    boolean numerais = seletor == TipoSemantico.Basico.NUMERAL && this.inteiro(tipoCaso);

                    if (tipoCaso != TipoSemantico.Basico.ERRO && !tipoCaso.equals(seletor) && !numerais) {
                        this.erro(valor, "Caso " + tipoCaso + " incompatível com seletor " + seletor);
                    }
                }

                this.verificarComando(filho.filhos().get(1), rotina);
            }
        }

        private void verificarAtribuicao(No atribuicao) {
            No alvo = atribuicao.filhos().get(0);

            TipoSemantico esperado = this.tipoDe(alvo);

            Simbolo simbolo =
                    this.simbolo(alvo.nome().equals("Índice") ? alvo.filhos().get(0) : alvo);

            if (!simbolo.gravavel()) {
                this.erro(atribuicao, "Destino não permite escrita: " + simbolo.nome());
                return;
            }

            this.compativel(esperado, atribuicao.filhos().get(1));
        }

        private boolean compativel(TipoSemantico esperado, No valor) {
            if (valor.nome().equals("Lista") && esperado instanceof TipoSemantico.Vetor vetor) {
                this.tipos.put(valor, esperado);

                boolean valido = valor.filhos().size() == vetor.tamanho();

                if (!valido) {
                    this.erro(
                            valor,
                            "O vetor exige " + vetor.tamanho() + " elementos, recebeu "
                                    + valor.filhos().size());
                }

                for (No elemento : valor.filhos()) {
                    valido = this.compativel(vetor.elemento(), elemento) && valido;
                }

                return valido;
            }

            TipoSemantico recebido = this.tipoDe(valor);

            if (esperado == TipoSemantico.Basico.ERRO || recebido == TipoSemantico.Basico.ERRO) {
                return false;
            }

            if (esperado.equals(recebido)) {
                return true;
            }

            if (recebido == TipoSemantico.Basico.NUMERAL && esperado instanceof TipoSemantico.Inteiro tipo) {
                return this.cabe(valor, tipo);
            }

            this.erro(valor, "Tipos incompatíveis: esperado " + esperado + ", recebido " + recebido);

            return false;
        }

        private void exigirBooleano(No condicao) {
            TipoSemantico tipo = this.tipoDe(condicao);

            if (tipo != TipoSemantico.Basico.ERRO && tipo != TipoSemantico.Basico.LOGICO) {
                this.erro(condicao, "Condição deve ser LOGICO, recebeu " + tipo);
            }
        }

        private TipoSemantico chamada(No chamada, boolean exigeValor) {
            Simbolo assinatura = this.simbolo(chamada);

            List<No> argumentos =
                    chamada.filhos().size() > 1 ? chamada.filhos().get(1).filhos() : List.of();

            List<TipoSemantico> esperados = assinatura.parametros();

            boolean invalida = argumentos.size() != esperados.size();

            if (invalida) {
                this.erro(
                        chamada,
                        "Chamada de " + assinatura.nome() + " espera " + esperados.size() + " argumento(s), recebeu "
                                + argumentos.size());
            }

            for (int i = 0; i < argumentos.size(); i++) {
                if (i >= esperados.size()) {
                    this.tipoDe(argumentos.get(i));
                } else if (!this.compativel(esperados.get(i), argumentos.get(i))) {
                    invalida = true;
                }
            }

            if (exigeValor && assinatura.tipo() == TipoSemantico.Basico.VAZIO) {
                return this.erro(chamada, "Procedimento " + assinatura.nome() + " não produz valor.");
            }

            return invalida ? TipoSemantico.Basico.ERRO : assinatura.tipo();
        }

        private void verificarRetorno(No retorno, Optional<Simbolo> rotina) {
            No valor = retorno.filhos().isEmpty() ? null : retorno.filhos().get(0);

            if (rotina.isEmpty() || rotina.get().categoria() != Simbolo.Categoria.FUNCAO) {
                if (valor != null) {
                    this.erro(retorno, "innik com valor só é permitido em função");
                }
                return;
            }

            if (valor == null) {
                this.erro(
                        retorno,
                        "A função " + rotina.get().nome() + " deve retornar "
                                + rotina.get().tipo());
                return;
            }

            this.compativel(rotina.get().tipo(), valor);
        }

        private void verificarRotina(No declaracao) {
            Simbolo rotina = this.simbolo(declaracao);

            this.verificarComando(declaracao.filhos().get(declaracao.filhos().size() - 1), Optional.of(rotina));
        }
    }
}
