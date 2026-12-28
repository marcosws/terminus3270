# Terminus 3270

> **English version:** [English](./README.md)

[![GitHub Release](https://img.shields.io/github/v/release/marcosws/terminus3270)](https://github.com/marcosws/terminus3270/releases)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.marcosws/terminus3270)](https://central.sonatype.com/artifact/io.github.marcosws/terminus3270)
[![License](https://img.shields.io/github/license/marcosws/terminus3270)](LICENSE)
![Java](https://img.shields.io/badge/Java-11%2B-ED8B00?logo=openjdk&logoColor=white)
![Last Commit](https://img.shields.io/github/last-commit/marcosws/terminus3270)
[![CI](https://img.shields.io/github/actions/workflow/status/marcosws/terminus3270/ci.yml?branch=master)](https://github.com/marcosws/terminus3270/actions)
[![Coverage](https://raw.githubusercontent.com/marcosws/terminus3270/master/.github/badges/jacoco.svg)](https://github.com/marcosws/terminus3270/actions)
[![Branches](https://raw.githubusercontent.com/marcosws/terminus3270/master/.github/badges/branches.svg)](https://github.com/marcosws/terminus3270/actions)


Biblioteca Java para automação e interação com terminais IBM 3270 via `s3270` (`x3270`), utilizando comandos de alto nível para simplificar testes e integrações com mainframes e sistemas legados.

## Visão Geral

**terminus3270** fornece uma API Java orientada a objetos para controlar sessões de terminal 3270, encapsulando operações comuns como leitura de tela, detecção de campos por rótulo (label), envio de texto, navegação do cursor, teclas especiais, espera por eventos do terminal e um visualizador interativo opcional em Swing.

As duas classes principais são:
- **`S3270Session`** — gerencia o processo `s3270` subjacente, fluxos de E/S, timeouts de comandos e logging.
- **`S3270Emulator`** — oferece a API de automação de alto nível sobre `S3270Session` e opcionalmente abre o Terminal Viewer interativo.

## Versão

- **1.1.1**

## Dependência Maven

```xml
<dependency>
    <groupId>io.github.marcosws</groupId>
    <artifactId>terminus3270</artifactId>
    <version>1.1.1</version>
</dependency>
```

## Principais Recursos

- Capturar a tela do terminal em formato ASCII (`asciiScreen()`, `getScreen()`)
- Localizar rótulos e posições de campos (`getPositionField()`, `getPositionStartField()`)
- Enviar texto por rótulo, por rótulo com deslocamento (row/col offset), por coordenadas exatas ou na posição atual do cursor
- Navegar com o cursor (`up()`, `down()`, `left()`, `right()`, `tab()`, `home()`, `moveCursor()`)
- Pressionar teclas 3270 (`enter()`, `PF1`–`PF24`, `PA1`–`PA3`, `clear()`, `reset()`, `deleteField()`, `eraseEOF()`, `eraseInput()`, `backspace()`)
- Enviar comandos brutos do `s3270` diretamente (`sendCommand()`)
- Aguardar estados do terminal (`WaitType`) ou textos específicos na tela (`waitForText()`)
- Extrair textos a partir de posições ou em relação a rótulos (depois, antes, acima ou abaixo)
- Inspecionar telas e gravar scripts interativamente no modo `EmulatorMode.VIEWER_MODE`
- Integrar qualquer framework de log por meio da interface agnóstica `TerminusLogger`

## Exemplo de Uso

```java
import io.github.marcosws.terminus3270.S3270Emulator;
import io.github.marcosws.terminus3270.S3270Session;
import io.github.marcosws.terminus3270.exceptions.S3270EmulatorException;
import io.github.marcosws.terminus3270.exceptions.S3270SessionException;

public class Main {

    public static void main(String[] args) {
        try (S3270Session session = new S3270Session()) {
            S3270Emulator emulator = new S3270Emulator(session);

            session.connect("host", "23"); // Opção: emulator.getSession().connect("host", "23");

            // Envia texto para um campo identificado pelo rótulo
            emulator.sendTextByLabel("Username:", "admin");

            // Pressiona Enter
            emulator.enter();

            // Aguarda até que o texto apareça na tela (timeout em ms)
            emulator.waitForText("Welcome", 5000);
            System.out.println("Login realizado com sucesso!");

            session.disconnect();  // option: emulator.getSession().disconnect();
            session.close();       // option: emulator.getSession().close();
        } catch (S3270SessionException | S3270EmulatorException e) {
            System.err.println("Erro ao interagir com o terminal 3270: " + e.getMessage());
        }
    }
}
```

## Logging Extensível (`TerminusLogger`)

O `terminus3270` não possui dependência obrigatória de nenhum framework de log. Por padrão, `S3270Session` utiliza `NoOpTerminusLogger` (sem saída de logs). Para integrar SLF4J, Log4j2, `java.util.logging` ou um logger próprio, implemente `TerminusLogger` e passe a instância para `S3270Session`:

```java
import io.github.marcosws.terminus3270.S3270Emulator;
import io.github.marcosws.terminus3270.S3270Session;
import io.github.marcosws.terminus3270.logger.TerminusLogger;

TerminusLogger logger = new MyTerminusLogger(); // implementação customizada de TerminusLogger
S3270Session session = new S3270Session(logger);
S3270Emulator emulator = new S3270Emulator(session);
```

Você também pode personalizar o executável/argumentos do `s3270` e variáveis de ambiente:

```java
S3270Session session = new S3270Session(
    List.of("/usr/bin/s3270", "-model", "3279-2"),
    Map.of("TERM", "xterm"),
    logger
);
```

## Terminal Viewer (`VIEWER_MODE`)

> **Guia completo:** Veja [Terminal Viewer](./TERMINALVIEWER.pt-BR.MD) para instruções detalhadas sobre cada janela, botão e aba.

Abra o visualizador interativo em Swing passando `EmulatorMode.VIEWER_MODE` para `S3270Emulator`:

```java
S3270Session session = new S3270Session();
S3270Emulator emulator = new S3270Emulator(session, EmulatorMode.VIEWER_MODE);
session.connect("host", "23");

// ... passos da automação

// Pausa a execução do script até o usuário clicar em "Continue" no Terminal Viewer.
// Funciona apenas em EmulatorMode.VIEWER_MODE (em HEADLESS_MODE registra um aviso e continua).
emulator.pauseScript();
```

![Terminus 3270](./images/terminus3270_main_full.png "Terminus 3270")

O Terminal Viewer inclui:
- **Painel de Tela com Régua de Linhas e Colunas** — exibe a tela do terminal com numeração de linhas base 1 e régua de colunas para localizar coordenadas rapidamente.
- **Janela `Terminal Commands`** — painel interativo para `Send Text` (Right/Left/Above/Below Field), `Send Text Only`, `Send Text By Position`, `Get Position` (início do texto), `Get Position After` (posição de entrada após o rótulo), `Get Text`, `Get Text By Position` e utilitários de cópia/seleção.
- **Janela `Terminal Keys`** — botões clicáveis para **Navigation** (`Enter`, `Tab`, `Home`, `Backspace`, `Up`, `Down`, `Left`, `Right`), **Edit** (`Clear`, `Reset`, `Delete Field`, `Erase EOF`, `Erase Input`), **PF Keys** (`PF1`–`PF24`) e **PA Keys** (`PA1`–`PA3`).
- **Janela `Terminal Console` (Abas `Log`, `Script` e `Command`)** — aberta em uma janela separada pelo botão **Console** (com o mesmo tamanho da janela principal) para registrar ações executadas, gerar código Java `emulator.*` com destaque de sintaxe e executar comandos brutos do `s3270` via `sendCommand(command)`.
- **Continue & Abort Session** — retoma `pauseScript()` ou aborta a execução (encerrando a sessão e o viewer e lançando `SessionAbortedException`).

---

## Referência da API `S3270Emulator`

### Construtores, Sessão e Controle do Viewer

| Método | Descrição |
|---|---|
| `S3270Emulator(S3270Session session)` | Cria um emulador em `EmulatorMode.HEADLESS_MODE` usando a sessão informada. |
| `S3270Emulator(S3270Session session, EmulatorMode emulatorMode)` | Cria um emulador usando o modo especificado e abre o Terminal Viewer quando `VIEWER_MODE` é selecionado. |
| `getSession()` | Retorna a instância atual de `S3270Session`. |
| `getEmulatorMode()` | Retorna o `EmulatorMode` ativo (`HEADLESS_MODE` ou `VIEWER_MODE`). |
| `pauseScript()` | Pausa a execução do script em `VIEWER_MODE` até o usuário clicar em **Continue** (lança `SessionAbortedException` se abortado). |
| `isAborted()` | Retorna `true` se o usuário solicitou **Abort Session** no Terminal Viewer. |
| `getScreenContent()` | Retorna o conteúdo atual da tela como um objeto `ScreenContent`. |
| `onClose()` | Callback de listener acionado quando a sessão fecha, encerrando o viewer. |

### Leitura de Tela e Detecção de Campos

| Método | Descrição |
|---|---|
| `asciiScreen()` | Envia `Ascii()`, tentando novamente até 10 vezes (intervalo de 150 ms) até haver conteúdo não vazio, e retorna a resposta bruta do `s3270`. |
| `getScreen()` | Envia `Ascii()` sem retentativas, remove prefixos `data:` e linhas de controle finais e retorna um objeto `ScreenContent`. |
| `getPositionField(String screen, String field)` | Localiza um rótulo na tela e retorna a posição de entrada base 1 *após* o rótulo como `Optional<CursorPosition>`. |
| `getPositionField(ScreenContent screen, String field)` | Sobrecarga de `getPositionField` que aceita um objeto `ScreenContent`. |
| `getPositionStartField(String screen, String field)` | Localiza um texto na tela e retorna a posição base 1 onde o texto *começa* como `Optional<CursorPosition>`. |
| `getPositionStartField(ScreenContent screen, String field)` | Sobrecarga de `getPositionStartField` que aceita um objeto `ScreenContent`. |
| `getText(CursorPosition position, int sizeText)` | Extrai até `sizeText` caracteres a partir da `CursorPosition` base 1 informada (retorna `""` se estiver fora dos limites ou inválida). |
| `getText(int row, int col, int sizeTest)` | Sobrecarga de `getText` que aceita `row` e `col` inteiros base 1. |
| `getTextFromField(String field, int sizeText)` | Localiza um campo pelo rótulo e extrai texto imediatamente após o rótulo. |
| `getTextBeforeField(String field, int sizeText)` | Extrai texto localizado imediatamente antes de um campo identificado pelo rótulo. |
| `getTextBelowField(String field, int sizeText, int offsetRow)` | Extrai texto localizado `offsetRow` linhas abaixo de um campo identificado pelo rótulo. |
| `getTextAboveField(String field, int sizeText, int offsetRow)` | Extrai texto localizado `offsetRow` linhas acima de um campo identificado pelo rótulo. |

### Envio de Texto e Navegação do Cursor

| Método | Descrição |
|---|---|
| `sendTextByLabel(String label, String text)` | Localiza um campo pelo rótulo, move o cursor para a posição após o rótulo e envia o texto. |
| `sendTextByLabel(String label, String text, int offsetRow, int offsetCol)` | Localiza um campo pelo rótulo, aplica os deslocamentos de linha/coluna, move o cursor e envia o texto. |
| `moveAndSendString(int row, int col, String text)` | Move o cursor para a posição base 1 especificada e envia o texto. |
| `moveCursor(int row, int col)` | Envia `MoveCursor(row,col)` para mover o cursor para a linha e coluna informadas. |
| `moveCursor(CursorPosition position)` | Envia `MoveCursor(row,col)` usando as coordenadas de um objeto `CursorPosition`. |
| `sendString(String text)` | Envia texto na posição atual do cursor via `String("...")`. |
| `up()` | Move o cursor uma linha acima via `Up()`. |
| `down()` | Move o cursor uma linha abaixo via `Down()`. |
| `left()` | Move o cursor uma coluna à esquerda via `Left()`. |
| `right()` | Move o cursor uma coluna à direita via `Right()`. |
| `tab()` | Move o cursor para o próximo campo editável via `Tab()`. |
| `home()` | Move o cursor para a posição inicial da tela via `Home()`. |

### Teclado, Operações de Campo e Comandos Brutos

| Método | Descrição |
|---|---|
| `enter()` | Envia `Enter`. |
| `pressPF(PFKey pfKey)` | Pressiona a tecla PF representada por `PFKey` (`PF1`–`PF24`) via `PF(n)`. |
| `pressPA(PAKey paKey)` | Pressiona a tecla PA representada por `PAKey` (`PA1`–`PA3`) via `PA(n)`. |
| `deleteField()` | Apaga o conteúdo do campo onde o cursor está posicionado via `DeleteField`. |
| `eraseEOF()` | Apaga caracteres da posição do cursor até o fim da linha/campo via `EraseEOF`. |
| `eraseInput()` | Apaga os campos de entrada desprotegidos via `EraseInput`. |
| `reset()` | Envia `Reset`. |
| `clear()` | Envia `Clear()` para limpar a tela do terminal. |
| `backspace()` | Envia `Backspace()`. |
| `sendCommand(String command)` | Envia um comando bruto do `s3270` diretamente pela sessão e atualiza o viewer. |

### Espera e Temporização

| Método | Descrição |
|---|---|
| `waitFor(WaitType waitType)` | Aguarda o evento `WaitType` especificado (`UNLOCK`, `INPUT_FIELD`, `OUTPUT`, `T3270_MODE`, `NVT_MODE`, `DISCONNECT`) com timeout padrão de 30 segundos. |
| `waitFor(WaitType waitType, int seconds)` | Aguarda o evento `WaitType` especificado por até `seconds` segundos. |
| `waitFor(WaitType waitType, long seconds)` | Sobrecarga que aceita o timeout em `long` segundos. |
| `waitSeconds(int seconds)` | Aguarda o número de segundos informado via `Wait(seconds,Seconds)`. |
| `waitSeconds(long seconds)` | Sobrecarga que aceita a duração em `long` segundos. |
| `waitForText(String text, int timeoutMillis)` | Verifica a tela repetidamente até `text` aparecer ou `timeoutMillis` expirar (lança `S3270EmulatorException` em caso de timeout). |
| `sleep(int millis)` | Pausa a thread atual por `millis` milissegundos e restaura o estado de interrupção se interrompida. |

---

## Referência da API `S3270Session`

| Método | Descrição |
|---|---|
| `S3270Session()` | Cria uma sessão usando o comando padrão `s3270` e `NoOpTerminusLogger`. |
| `S3270Session(TerminusLogger logger)` | Cria uma sessão usando o comando padrão `s3270` e um `TerminusLogger` customizado. |
| `S3270Session(List<String> command, Map<String, String> environment)` | Cria uma sessão com comando/argumentos do `s3270` e variáveis de ambiente personalizados. |
| `S3270Session(List<String> command, Map<String, String> environment, TerminusLogger logger)` | Cria uma sessão com comando/argumentos, variáveis de ambiente e logger personalizados. |
| `connect(String host, String port)` | Inicia o processo `s3270` e conecta em `host:port`. |
| `disconnect()` | Envia `Disconnect` para encerrar a conexão com o host mantendo a sessão configurável. |
| `quit()` | Envia `Quit` para o `s3270` e fecha os recursos da sessão. |
| `close()` | Fecha os fluxos de E/S, encerra o processo `s3270`, notifica os listeners de fechamento e encerra o executor (`AutoCloseable`). |
| `isConnected()` | Consulta `ConnectionState` e retorna `true` quando `connected-3270` é retornado. |
| `checkSession()` | Verifica se o processo e os fluxos de E/S estão inicializados; caso contrário, lança `S3270SessionException`. |
| `sendCommand(String command)` | Envia um comando de forma síncrona e aguarda `ok` ou `error`. |
| `sendCommand(String command, int timeoutMillis)` | Envia um comando com timeout em milissegundos; fecha a sessão e lança `S3270SessionException` em caso de timeout. |
| `getLogger()` | Retorna o `TerminusLogger` configurado. |
| `addCloseListener(IControlListener listener)` | Registra um listener notificado quando `close()` termina. |

## Tratamento de Exceções

- **`S3270SessionException`** — lançada em erros ao iniciar o processo `s3270`, sessão não inicializada, erros de comando ou timeouts.
- **`S3270EmulatorException`** — lançada em falhas de automação de alto nível, como rótulos não encontrados ou timeout em `waitForText`.
- **`SessionAbortedException`** (estende `S3270EmulatorException`) — lançada quando o usuário clica em **Abort Session** (ou fecha a janela principal confirmando o encerramento) no Terminal Viewer.

```java
try {
    emulator.waitForText("Login successful", 3000);
} catch (SessionAbortedException e) {
    // Usuário abortou a sessão pelo Terminal Viewer
} catch (S3270EmulatorException e) {
    // Campo não encontrado ou timeout em waitForText
}
```

## Dependência Externa: s3270

`terminus3270` utiliza o [s3270](https://github.com/pmattes/x3270), um emulador de terminal IBM 3270 voltado a scripts do projeto x3270.

O executável `s3270` **não é empacotado nem distribuído** com o `terminus3270`. Os usuários são responsáveis por obter, instalar e configurar uma versão compatível para o seu sistema operacional.

- **Projeto:** https://github.com/pmattes/x3270
- **Documentação:** https://x3270.miraheze.org/wiki/Main_Page
- **Informações de licença:** https://github.com/pmattes/x3270/blob/main/LICENSE.md

`terminus3270` é um projeto independente e de código aberto. Ele não é afiliado, endossado nem patrocinado pelo projeto x3270 ou por seus desenvolvedores.

Todos os direitos sobre o `s3270` e o projeto x3270 pertencem aos respectivos detentores de direitos autorais. Consulte o projeto original para verificar os termos de licença e instruções de instalação.

## Testes

A suíte de testes utiliza **JUnit 5** e **Mockito**, além de um simulador auxiliar (`ConfigFakeS3270`) para testes de integração offline.

Execute a suíte de testes com o Maven:

```bash
mvn test
```

## Estrutura do Projeto

- `src/main/java/io/github/marcosws/terminus3270/` — Classes principais (`S3270Emulator`, `S3270Session`)
  - `components/` — Modelos de dados (`CursorPosition`, `ScreenContent`)
  - `enums/` — Enums (`EmulatorMode`, `PFKey`, `PAKey`, `WaitType`)
  - `exceptions/` — Exceções (`S3270EmulatorException`, `S3270SessionException`, `SessionAbortedException`)
  - `interfaces/` — Interfaces de listener e tela (`IControlListener`, `IScreenContent`)
  - `logger/` — Contratos agnósticos de log (`TerminusLogger`, `NoOpTerminusLogger`)
  - `utils/` — Utilitários de moldura de tela e régua de colunas (`Utils`)
  - `viewer/` — Terminal Viewer em Swing (`TerminalViewer`, `ManagerViewerContent` e `viewer/ui/*`)
- `src/test/java/io/github/marcosws/terminus3270/` — Testes unitários e de integração

## Requisitos

- Java 11+
- (Opcional) `s3270` instalado para integração real com mainframe/host

## Autor

Marcos Willian de Souza

## Projetos de Exemplo

Veja estes projetos para exemplos de uso do `terminus3270`:

- [terminus3270-automation-simple](https://github.com/marcosws/terminus3270-automation-simple)
- [terminus3270-logging-examples](https://github.com/marcosws/terminus3270-logging-examples)
