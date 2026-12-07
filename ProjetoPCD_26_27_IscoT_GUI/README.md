# ProjetoPCD 2026/27 — IscoT

Message broker de domótica: sensores, decisores e atuadores ligam-se a um servidor central por sockets e trocam eventos organizados por tópicos.

## Como correr (Eclipse)

1. **Servidor:** `iscot.server.Server`. O argumento opcional é o porto (por omissão, `8080`). Com `--nogui` não abre a janela de monitorização.
2. **Clientes:** cada dispositivo tem o seu `main`, com os argumentos `IP PORTO Area`, por exemplo `127.0.0.1 8080 cozinha`.
   - Também se pode usar o ponto de entrada único do enunciado, `iscot.Launcher`, com os argumentos `IP PORTO Area Dispositivo`, por exemplo `127.0.0.1 8080 cozinha Light`.
   - Áreas aceites: `Kitchen`, `WC`, `LivingRoom`, `BedRoom` e `Garden`, ou os nomes em português `cozinha`, `wc`, `sala`, `quarto` e `jardim`.

| Tipo | Classes |
|---|---|
| Sensores | `LightSensor`, `HumiditySensor`, `TemperatureSensor`, `GroundMoistureSensor` |
| Decisores | `LightingDecider`, `VentilationDecider`, `IrrigationDecider`, `TemperatureDecider` |
| Atuadores | `Light`, `Ventilator`, `Irrigation`, `AirConditioner` |

### Cenário de demonstração (cozinha)
Arranca o servidor e depois, todos com `127.0.0.1 8080 cozinha`:
`LightingDecider`, `Light`, `Light` (duas lâmpadas), `LightSensor`.
Baixa o slider da luz para menos de 500 lux: as duas lâmpadas acendem, o histórico de cada uma regista `Lâmpada ligada - HH:MM:SS` e o decisor mostra a confirmação de cada atuador.

Para a regra da ventilação, junta `TemperatureSensor`, `TemperatureDecider`, `AirConditioner`, `HumiditySensor`, `VentilationDecider` e `Ventilator`. Põe a temperatura acima de 25 °C, para o AC arrefecer, e a humidade acima de 70%. O ventilador liga, mas o AC responde **NOK**, porque está a arrefecer.

## Arquitetura

```
Sensor --SensorEvent--> [Tópico SENSOR] --> Decisores da mesma área
Decisor --HighLevelOrderEvent--> [Tópico DECIDER] --> Atuadores da mesma área
Decisor/Atuador --ReceptionConfirmationMessage--> Servidor (countdown do latch)
Servidor --confirmação do atuador--> Decisor que deu a ordem
```

### Servidor (`iscot.server`)
- `Server`: tem o `ServerSocket`. Cria **uma thread `ClientHandler` por cliente**, atribui IDs únicos a dispositivos e eventos, e tem os tópicos.
- `ClientHandler`: faz o registo (`RegistrationEvent`). **Recusa os tipos inválidos**, como o `DWC`. Depois lê os eventos do cliente: publica-os no tópico certo ou trata as confirmações.
- `Topic`: tem uma **fila FIFO própria** e a lista de subscritores. Uma thread distribuidora pega no evento **à cabeça** e entrega-o aos subscritores interessados, ou seja, os da mesma área com a classe de evento subscrita. Depois espera pelas confirmações com o `ModifiedCountDownLatch`, ou até passarem `TEMPO_ESPERA_MS` (5 s). Só então retira o evento e passa ao seguinte. Se a fila estiver vazia, espera.
- `Delivery`: junta o latch de um evento com a contagem de OK e NOK, para registar o "pleno sucesso".

### Coordenação (`iscot.sync`), feita pelo grupo
Não se usa nada de `java.util.concurrent`. Só se usa `synchronized`, `wait()` e `notifyAll()`.
- `ModifiedCountDownLatch`: tem a API do enunciado. O `await(waitPeriod)` faz `wait(restante)` num `while`, recalculando o tempo que falta.
- `EventQueue<E>`: fila FIFO limitada. Tem `put` (espera se estiver cheia), `head` (espera se estiver vazia) e `removeHead`.

### Clientes (`iscot.client`)
- `ServerConnection`: cria os canais por **ordem inversa** à do servidor (o servidor cria primeiro o `ObjectOutputStream`, com `flush`, e o cliente cria primeiro o `ObjectInputStream`), como nas aulas, para evitar um bloqueio no arranque. Também faz o registo, o envio thread-safe e a thread de receção.
- `SensorClient`: código comum aos sensores. Publica uma leitura sempre que o slider muda, e uma no arranque.
- `Decider`: código comum aos decisores. Aplica a regra, envia a ordem **só quando a decisão muda**, confirma o consumo da leitura e mostra as confirmações dos atuadores.
- `Actuator`: código comum aos atuadores. Filtra pela área, executa a ordem, regista-a no histórico com a hora e responde com uma `ReceptionConfirmationMessage` OK ou NOK.

### Regras dos decisores
| Decisor | Regra |
|---|---|
| Iluminação | luz < 500 lux → acender; senão apagar |
| Ventilação | humidade > 70% → ventilar; senão parar. O AC só passa a ventilação se não estiver a aquecer nem a arrefecer, e nesse caso responde NOK |
| Rega | humidade do solo < 30% → regar; senão parar |
| Temperatura | < 18 °C → aquecer; > 25 °C → arrefecer; senão desligar |

## Fases do enunciado
1–3. GUI, hierarquia de eventos e eventos simulados (entrega intermédia).
4. Servidor e ligação dos clientes (`Server`, `ClientHandler`, `ServerConnection`).
5. Troca de eventos por canais de objetos (`ObjectInputStream`/`ObjectOutputStream`).
6. Troca simples entre um sensor, um decisor e um atuador.
7. `ModifiedCountDownLatch` na gestão do consumo de cada tópico.
8. Extra: confirmações `ReceptionConfirmationMessage` OK/NOK, reencaminhadas ao decisor.
