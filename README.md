# MessageNet — Chat Distribuído Java (PPD)

Versão Java do **Chat_PPD** (Python), fiel à arquitetura híbrida **P2P + Servidor + MOM**.

---

## Tecnologias Utilizadas

| Componente | Python (original) | Java (esta versão) |
|---|---|---|
| **Comunicação Distribuída** | Pyro5 (Remote Objects) | **Java RMI** (Remote Method Invocation) |
| **Message Broker / Fila Offline** | pika + RabbitMQ | **amqp-client + RabbitMQ** |
| **Interface Gráfica** | customtkinter | **Java Swing** |
| **Persistência Local** | JSON (stdlib) | JSON manual (sem libs externas) |

> O Java RMI é o equivalente **nativo** do Pyro5 — ambos permitem chamar métodos de objetos remotos como se fossem locais. O RabbitMQ é o mesmo broker, apenas a biblioteca cliente muda (`pika` → `amqp-client`).

---

## Arquitetura e Fluxo

```mermaid
graph TD
    A[Cliente A] -->|1. getStatus| B(Servidor RMI - porta 1099)
    B -->|Retorna stub RMI se Online| A

    A -->|2a. Envio Direto P2P via RMI| C[Cliente B]
    style C fill:#2dd4bf,stroke:#333,stroke-width:2px

    A -->|2b. Envio Offline via RMI| B
    B -->|3. Publica na Fila B| D[(RabbitMQ)]
    style D fill:#f59e0b,stroke:#333,stroke-width:2px
```

### Cenário A: Ambos Online (P2P direto)
1. Cliente A chama `server.getStatus("B")` → recebe o **stub RMI** do Cliente B
2. Cliente A chama **diretamente** `stubB.receiveMessage(...)` (sem passar pelo servidor)
3. Cliente B recebe instantaneamente

### Cenário B: Destinatário Offline
1. Cliente A detecta que B está offline (ou `getStatus` retorna `false`)
2. Chama `server.sendOfflineMessage(...)` via RMI
3. O servidor publica na **fila durável** do RabbitMQ com o nome do destinatário
4. Quando B logar, o servidor consome a fila e entrega as mensagens

---

## Estrutura do Projeto

```
Chat_PPD_Java/
│
├── server/
│   ├── IMessageServer.java   ← Interface RMI (equiv. @Pyro5.api.expose)
│   ├── IClientNode.java      ← Interface RMI do cliente (P2P)
│   ├── MessageServer.java    ← Implementação servidor (equiv. server.py)
│   └── ServerMain.java       ← Main do servidor
│
├── client/
│   ├── ChatNetworkClient.java ← Lógica de rede (equiv. network_client.py)
│   ├── ChatApp.java           ← Interface gráfica (equiv. UI.py)
│   ├── LoginWindow.java       ← Tela de login
│   └── Main.java              ← Ponto de entrada
│
├── lib/                       ← JARs (gerados por download_deps.bat)
│
├── download_deps.bat          ← Baixa as dependências
├── compile.bat                ← Compila o projeto
├── run_server.bat             ← Inicia o servidor
└── run_client.bat             ← Inicia o cliente (abra múltiplos!)
```

---

## Como Executar

### Passo 1: Baixar Dependências
```powershell
.\download_deps.bat
```

### Passo 2: Compilar
```powershell
.\compile.bat
```

### Passo 3: Iniciar o RabbitMQ (Docker)
```powershell
docker start rabbitmq
```
*(Crie o contêiner se necessário: `docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management`)*

### Passo 4: Iniciar o Servidor
```powershell
.\run_server.bat
```
O servidor imprimirá o IP e a porta RMI.

### Passo 5: Iniciar os Clientes
```powershell
.\run_client.bat
```
Abra múltiplas instâncias — cada uma em janela separada.

---

## Requisitos Atendidos

| Req. PDF | Descrição | Implementação |
|---|---|---|
| 1 | Nome de contato, lista na UI | ✅ Sidebar atualizada em tempo real |
| 2 | Toggle Online/Offline | ✅ Botão na topbar → chama `login()`/`logout()` no RMI |
| 3 | Entrega instantânea online | ✅ P2P via stub RMI direto ao cliente |
| 4 | Servidor remoto via **RMI**/RPC | ✅ Java RMI — porta 1099 |
| 5 | Fila de MOM por cliente | ✅ RabbitMQ — fila durável por usuário |
| 6 | Envio para fila se offline | ✅ `sendOfflineMessage()` publica no RabbitMQ |
| 7 | Criar fila ao entrar | ✅ `registerClient()` declara fila no RabbitMQ |
| 8 | Inclusão/exclusão de contatos | ✅ Botões + e Remover na sidebar |
