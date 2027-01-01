# Khuzdul

Projeto da disciplina de Compiladores para a linguagem Khuzdul, com destino ao
Arduino Mega 2560.

## Execução

Requer JDK 26 ou superior e Maven.

```sh
cd khuzdul-compiler
mvn clean compile exec:java
```

Sem argumentos, o compilador analisa `src/main/resources/avaliacao_aluno.kh`.
Para escolher outro arquivo:

```sh
mvn clean compile exec:java -Dexec.args=testes/semantica/validos/rotinas.kh
```

A saída mostra os tokens, a árvore do parser, a árvore sintática abstrata e a
tabela de símbolos. Se houver erro, mostra a mensagem com linha e coluna.

## Testes

```sh
mvn clean test
```

Os programas ficam em `testes`, separados por etapa, com o resultado esperado e
observado em um comentário.

## Licença

Copyright (c) 2026 Alanys da Silva Dutra e Gustavo Costa Alves Freire

Distribuído sob a [EUPL-1.2](LICENSE). O texto também existe
[em português](https://eur-lex.europa.eu/legal-content/PT/TXT/?uri=CELEX:32017D0863),
com o mesmo valor.
