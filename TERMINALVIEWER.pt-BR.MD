# Guia de Uso do TerminalViewer

> **English version:** [TERMINALVIEWER.MD](./TERMINALVIEWER.MD)

O **TerminalViewer** é a interface gráfica (Swing) do **terminus3270** usada para inspecionar telas 3270 em tempo real, testar interações manualmente, executar comandos brutos do `s3270` e gerar trechos de código Java prontos para a sua automação.

---

## 1. Como ativar o TerminalViewer

Para abrir o **TerminalViewer**, instancie o `S3270Emulator` passando `EmulatorMode.VIEWER_MODE`. Quando quiser pausar a execução do script Java para interagir com a tela, chame `emulator.pauseScript()`:

```java
import io.github.marcosws.terminus3270.S3270Emulator;
import io.github.marcosws.terminus3270.S3270Session;
import io.github.marcosws.terminus3270.enums.EmulatorMode;
import io.github.marcosws.terminus3270.exceptions.SessionAbortedException;

public class ViewerExample {

    public static void main(String[] args) {
        try (S3270Session session = new S3270Session()) {
            S3270Emulator emulator = new S3270Emulator(session, EmulatorMode.VIEWER_MODE);
            session.connect("host", "23");

            emulator.asciiScreen();

            // Pausa o script até o usuário clicar em "Continue" no TerminalViewer
            emulator.pauseScript();

            // Continua a automação após clicar em "Continue"
            emulator.enter();
        } catch (SessionAbortedException e) {
            System.out.println("Sessão abortada pelo usuário no TerminalViewer.");
        }
    }
}
```

> **Observação:** Em `EmulatorMode.HEADLESS_MODE`, `pauseScript()` apenas registra um aviso no log e continua a execução sem abrir a interface gráfica.

---

## 2. Janela Principal (`Terminus 3270 - Terminal Viewer`)

Ao iniciar em `VIEWER_MODE`, a janela principal é exibida com a barra superior de ações, a área central da tela 3270 e a barra de status no rodapé.

[imagem: (Visão geral da janela principal do TerminalViewer mostrando os botões no topo, a tela 3270 com régua de colunas/linhas ao centro e a barra de status no rodapé)]

### 2.1 Barra superior de botões

- **`Continue`** *(verde)*: fica desabilitado durante a execução normal e é habilitado automaticamente quando `emulator.pauseScript()` pausa o script. Ao clicar, retoma a execução do código Java.
- **`Commands`**: abre a janela flutuante **Terminal Commands** (ao lado esquerdo da janela principal) para enviar e capturar textos ou localizar posições de campos.
- **`Keys`**: abre a janela flutuante **Terminal Keys** (ao lado direito da janela principal) com as teclas de navegação, edição, PF e PA.
- **`Console`**: abre a janela separada **Terminal Console** (com o mesmo tamanho da janela principal), contendo as abas **Log**, **Script** e **Command**.
- **`Abort Session`** *(vermelho)*: exibe uma caixa de diálogo pedindo confirmação para encerrar a sessão e fechar o viewer.

[imagem: (Detalhe da barra superior com os botões "Continue", "Commands", "Keys", "Console" e "Abort Session")]

### 2.2 Tela 3270 com régua e numeração (`ScreenPanel`)

A área central exibe o conteúdo ASCII atual do terminal com fundo preto e fonte monoespaçada:
- **Régua superior de colunas**: facilita identificar em qual coluna cada texto ou campo está posicionado.
- **Numeração de linhas à esquerda** (`01`, `02`, ...): facilita identificar a linha exata (base 1).
- **Seleção de texto com o mouse**: você pode selecionar qualquer trecho diretamente na tela e copiá-lo para os campos da janela **Terminal Commands**.

### 2.3 Barra de status e fechamento da janela (`X`)

- A **StatusBar** no rodapé exibe mensagens de estado (ex.: `"Viewer ready"`, `"Script paused — click Continue"`, resultados de comandos e erros).
- Ao clicar no botão **`Abort Session`** ou no **`X` (fechar)** da janela principal, é exibida a confirmação `"Encerrar a sessão e fechar o viewer?"`:
  - **Sim**: encerra a sessão `s3270`, fecha as janelas auxiliares e interrompe o script pausado lançando `SessionAbortedException`.
  - **Não**: mantém a janela principal e a sessão abertas normalmente.

[imagem: (Caixa de diálogo "Abort Session" perguntando "Encerrar a sessão e fechar o viewer?" com as opções Sim e Não)]

---

## 3. Janela `Terminal Commands` (Botão `Commands`)

Clique no botão **`Commands`** na barra superior para abrir o painel de manipulação de campos e textos.

[imagem: (Clicar no botão "Commands" na janela principal para abrir a janela lateral "Terminal Commands")]

### 3.1 Campos disponíveis

| Campo | Finalidade |
|---|---|
| **`Field (Label):`** | Texto do rótulo usado como referência (ex.: `Username:`). |
| **`Field (Value):`** | Texto a ser enviado, texto a localizar no `Get Position`, ou resultado retornado pelos botões de leitura. |
| **`Direction:`** | Posição relativa ao rótulo: `Right Field`, `Left Field`, `Above Field` ou `Below Field`. |
| **`Size:`** | Quantidade de caracteres para leitura (valor padrão: `20`). |
| **`Row:`** e **`Col:`** | Coordenadas 1-based preenchidas automaticamente por `Get Position` / `Get Position After Field` ou informadas manualmente. |

### 3.2 Botões de cópia e seleção

- **`Copy Text Screen (Clipboard)`**: copia todo o texto atual da tela para a área de transferência do sistema e registra um exemplo de `emulator.getScreen()` na aba **Script**.
- **`Copy Selected To Field (Label)`**: copia o texto selecionado na tela principal para o campo `Field (Label):`.
- **`Copy Selected To Field (Value)`**: copia o texto selecionado na tela principal para o campo `Field (Value):`.

[imagem: (Selecionar um rótulo na tela 3270 e clicar em "Copy Selected To Field (Label)" na janela "Terminal Commands")]

### 3.3 Botões de envio de texto

- **`Send Text`**: envia o texto preenchido em `Field (Value):` na posição atual do cursor (`emulator.sendString(...)`).
- **`Send Text By Field (Label)`**: localiza o rótulo informado em `Field (Label):`, posiciona o cursor conforme o `Direction:` selecionado e envia `Field (Value):` (`emulator.sendTextByLabel(...)`).
- **`Send Text By Position`**: fica habilitado quando `Row:` e `Col:` estão preenchidos; move o cursor para `(Row, Col)` e envia `Field (Value):` (`emulator.moveAndSendString(row, col, text)`).

[imagem: (Preencher "Field (Label):", "Field (Value):" e "Direction:" e clicar em "Send Text By Field (Label)")]

### 3.4 Botões de leitura e localização de posição

- **`Get Text`**: lê `Size:` caracteres a partir de `Field (Label):` na direção selecionada em `Direction:` (`getTextFromField`, `getTextBeforeField`, `getTextAboveField` ou `getTextBelowField`) e exibe o resultado em `Field (Value):`.
- **`Get Position`**: localiza o texto informado em `Field (Value):` na tela, preenche `Row:`, `Col:` e `Size:` com o início exato do texto (`emulator.getPositionStartField(...)`) e gera o snippet na aba **Script**.
- **`Get Position After Field`**: localiza o rótulo em `Field (Label):`, preenche `Row:` e `Col:` com a posição de digitação logo após o label (`emulator.getPositionField(...)`) e habilita os botões por posição.
- **`Get Text From Position`**: fica habilitado quando `Row:` e `Col:` estão preenchidos; lê `Size:` caracteres na posição `(Row, Col)` (`emulator.getText(new CursorPosition(row, col), size)`) e coloca o valor em `Field (Value):`.
- **`Clear Field`s`**: limpa `Field (Label):`, `Field (Value):`, `Row:`, `Col:` e redefine `Size:` para `20`.

[imagem: (Clicar em "Get Position After Field" para preencher "Row:" e "Col:" automaticamente e habilitar "Send Text By Position" e "Get Text From Position")]

---

## 4. Janela `Terminal Keys` (Botão `Keys`)

Clique no botão **`Keys`** na barra superior para abrir o teclado virtual de controle 3270.

[imagem: (Clicar no botão "Keys" na janela principal para abrir a janela lateral "Terminal Keys")]

Os botões estão organizados em quatro grupos:
- **Navigation**: `Enter`, `Tab`, `Home`, `Backspace` e grade direcional **`Up`**, **`Down`**, **`Left`**, **`Right`**.
- **Edit**: `Clear`, `Reset`, `Delete Field`, `Erase EOF`, `Erase Input`.
- **PF Keys**: `PF1` até `PF24` (`emulator.pressPF(PFKey.PFn)`).
- **PA Keys**: `PA1`, `PA2`, `PA3` (`emulator.pressPA(PAKey.PAn)`).

Ao clicar em qualquer tecla:
1. O comando correspondente é enviado imediatamente à sessão `s3270`.
2. A tela principal é atualizada com a resposta do terminal.
3. A ação é registrada na aba **Log** e a chamada Java correspondente é adicionada na aba **Script**.

[imagem: (Clicar em uma tecla como "Enter", "Up" ou "PF3" na janela "Terminal Keys" e observar a atualização da tela principal)]

---

## 5. Janela `Terminal Console` (Botão `Console`)

Clique no botão **`Console`** na barra superior para abrir uma janela separada (com o mesmo tamanho da janela principal) contendo as abas **Log**, **Script** e **Command**. Se você fechar essa janela pelo `X`, o histórico continua sendo gravado e pode ser visualizado novamente ao clicar em **`Console`**.

[imagem: (Clicar no botão "Console" na barra superior para abrir a janela separada "Terminal Console")]

### 5.1 Aba `Log`

Registra cronologicamente todas as ações disparadas no viewer (teclas enviadas, leituras, envios de texto, comandos brutos, retomada e erros).
- No topo da aba, clique em **`Copy Log to Clipboard`** para copiar todo o log para a área de transferência.

[imagem: (Aba "Log" dentro de "Terminal Console" exibindo o botão "Copy Log to Clipboard" no topo e os registros com horário)]

### 5.2 Aba `Script`

Gera automaticamente código Java correspondente às interações realizadas nas janelas **Commands**, **Keys** e na aba **Command** (com destaque de sintaxe para métodos do `S3270Emulator` e enums `PFKey`, `PAKey`, `WaitType` e `EmulatorMode`).
- No topo da aba, clique em **`Copy Script to Clipboard`** para copiar todo o script gerado e colar diretamente no seu projeto Java.

[imagem: (Aba "Script" dentro de "Terminal Console" exibindo o botão "Copy Script to Clipboard" no topo e o código Java gerado com destaque de sintaxe)]

### 5.3 Aba `Command`

Permite testar comandos brutos do protocolo `s3270` diretamente pela interface usando `emulator.sendCommand(command)`:
1. Digite o comando no campo de texto superior (ex.: `Query(ConnectionState)`, `Ascii()`, `MoveCursor(5,10)`).
2. Clique no botão **`Send Command`** (ou pressione **Enter** no campo de texto).
3. O retorno completo do `s3270` é exibido na área de texto abaixo, e a chamada `emulator.sendCommand("...");` é registrada na aba **Script**.

[imagem: (Aba "Command" dentro de "Terminal Console" com um comando digitado no campo de texto, clique no botão "Send Command" e o resultado exibido na área de texto)]

---

## 6. Fluxo recomendado para criar scripts com o TerminalViewer

1. Execute seu script Java em `EmulatorMode.VIEWER_MODE` com `emulator.pauseScript()` no ponto em que deseja mapear a tela.
2. Abra **`Commands`**, **`Keys`** e **`Console`** conforme a necessidade.
3. Navegue e interaja com a tela 3270 (selecionando labels, testando `Get Text`, `Send Text By Field (Label)`, teclas `PF`/`PA`/direcionais ou comandos na aba `Command`).
4. Na janela **Terminal Console**, acesse a aba **`Script`** e clique em **`Copy Script to Clipboard`**.
5. Cole os comandos gerados no seu código Java e clique em **`Continue`** na janela principal (ou em **`Abort Session`** caso queira interromper a execução).
