# Gold Miners: coordenação, organização e normas

Projeto de **Marco Aurélio Santos de Souza, Gustavo Cézar Gurgel Threiss e Vilson Moro**, na disciplina de Sistemas Multiagentes, Prof. Jomi F. Hübner, UFSC, 2026.2.

O laboratório reúne uma competição entre duas equipes de quatro agentes Jason em um ambiente CArtAgO. Comparamos coleta independente (S0), compartilhamento de descobertas e reservas (S1) e a mesma política com organização Moise e normas NPL (S2). O tutorial oficial permanece preservado para estudo.

## Resultados observados

A versão de 10/11/2026 executou 120 partidas principais, 36 partidas exploratórias e seis repetições. Na comparação principal, S0 entregou em média **22,57 itens**, e S1, **19,37**. S1 eliminou a sobreposição de alvos, mas entregou menos. A eficácia foi de 100% para ambas diante da meta prévia de 12 itens. S1 e S2 mantiveram a mesma política; as normas registram o desfecho dos compromissos, sem alterar a navegação.

O experimento da ponte acompanha descoberta, transporte HTTP, recebimento, decisão e depósito em cinco casos controlados. O mundo e os agentes são reais dentro do processo JaCaMo local; não há conexão entre plataformas AOP diferentes.

- [Protocolo final](experimentos/protocolo-final.json): parâmetros fixados antes da campanha.
- [Campanhas, eventos e resultados](experimentos/evidencias/final-2026-11-10/).
- [Análise e auditoria](experimentos/evidencias/final-2026-11-10/analise/analysis.json).
- [Figura dos resultados em PNG](experimentos/evidencias/final-2026-11-10/figuras/diferencas-pareadas.png) e [versão vetorial em SVG](experimentos/evidencias/final-2026-11-10/figuras/diferencas-pareadas.svg).
- [Guia do tutorial original](guia/Guia-do-Laboratorio.md): introdução preservada, anterior à versão competitiva.
- [Créditos](NOTICE.md): origem do tutorial, bibliotecas e componentes da equipe.

## Executar

São necessários **Java 21** e **Python 3.10 ou superior**. O Gradle Wrapper obtém as dependências na primeira compilação, que requer internet. Configure `JAVA_HOME` para um JDK 21. No acervo acadêmico original, o lançador reconhece o JDK isolado do laboratório JaCaMo. Nenhuma configuração global é alterada.

Na raiz deste laboratório, execute:

```text
python scripts/competicao.py validar resultados/testes
python scripts/competicao.py gerar resultados/piloto.csv --piloto
python scripts/competicao.py executar resultados/piloto.csv resultados/piloto
```

Use `python3` se esse for o nome do Python no sistema. A validação cobre 32 condições, incluindo conservação, capacidade, depósito, percepção local, circulação e estados Moise/NPL. O piloto executa duas partidas curtas. Para preservar os registros, cada execução de campanha requer uma pasta de saída vazia.

Para repetir os experimentos do relatório:

```text
python scripts/competicao.py executar experimentos/evidencias/final-2026-11-10/principal.csv resultados/principal
python scripts/competicao.py executar experimentos/evidencias/final-2026-11-10/extensao.csv resultados/extensao
python scripts/competicao.py executar experimentos/evidencias/final-2026-11-10/replicacao.csv resultados/replicacao
python scripts/analisar_competicao.py resultados resultados/analise
```

Os três diretórios precisam conter suas campanhas completas antes da análise. O analisador recalcula o placar a partir dos eventos, confere os orçamentos, procura depósitos e reservas duplicados, verifica os estados normativos e compara as sequências de ações repetidas. Os tempos de execução variam entre computadores; os eventos da simulação são a referência de reprodução.

Para testar a ponte:

```text
python scripts/ponte_gold_miners.py resultados/ponte
```

O comando inicia e encerra seus próprios processos JaCaMo. A API de teste usa `127.0.0.1:18871`; outra porta pode ser escolhida com `--port`. São avaliados mensagem válida, ausência de mensagem, correlação repetida, partida incorreta e informação vencida. O experimento usa um mundo controlado com orçamento de dez ações e não compõe o placar da campanha.

A execução foi conferida em Windows, Java 21, Python 3.14, Gradle 8.10 e JaCaMo 1.3.0. O contêiner e outros sistemas operacionais não foram executados nesta avaliação.

## Ler o código

| Componente | Responsabilidade |
|---|---|
| `src/agt/contest-miner.asl` | Prioridades BDI: entregar, liberar depósito, coletar ou explorar |
| `src/agt/jia/contest_route.java` | Memória privada, escolha de alvo e busca de caminho, sem acesso ao mapa real |
| `src/env/mining/contest/ContestModel.java` | Regras, visibilidade, aleatoriedade indexada e conservação |
| `src/env/mining/contest/ContestWorld.java` | Operações CArtAgO, quadros separados por equipe, reservas e registros |
| `src/env/mining/contest/TeamInstitution.java` | Entidades Moise e interpretação NPL em passos da simulação |
| `src/org/gold-miners.xml` e `delivery.npl` | Papéis, missões e obrigação de entrega |
| `src/agt/bridge-*.asl` e `BridgeArena.java` | Caso funcional da ponte, com confirmação do efeito |
| `src/test/java/mining/contest/ContestChecks.java` | Verificações de regras e estados institucionais |
| `scripts/competicao.py` | Compilação, geração de campanhas e execução controlada |
| `scripts/analisar_competicao.py` | Auditoria e análise descritiva a partir dos eventos |

O artefato controla uma ação por agente em cada rodada. A ordem é embaralhada por semente, com oito turnos sequenciais. S1 e S2 veem observações compartilhadas somente por sua equipe. Os custos de movimentação incluem falhas e espera; as operações de coordenação são contadas à parte.

O Moise é integrado pela API de entidades organizacionais. A versão não usa os artefatos ORA4MAS GroupBoard/SchemeBoard. Em NPL, entrega confirmada, vencimento e perda de validade têm desfechos distintos. Uma entrega tardia pontua no ambiente, mas não apaga uma obrigação descumprida.

## Escopo e limites

Esta é uma adaptação local inspirada no MAPC 2006, sem o protocolo TCP/XML do servidor histórico. A campanha usa três famílias de mapas, 180 rodadas, falha de ação de 5% e omissão de célula vizinha de 3%. As extensões de três depósitos e valores de minério 1 e 3 são aplicadas juntas, em uma campanha separada. Não há alegação de superioridade geral ou teste de significância.

O quadro devolve o conhecimento acumulado da equipe em cada percepção. Seus bytes são tamanho de dados serializados, não tráfego de rede medido. Compartilhamento e reserva foram comparados em conjunto. O cenário da ponte é um teste funcional, com um coletor que espera informação no controle sem mensagem; ele não mede vantagem competitiva nem atraso real de rede.

O desenho não inclui leilões, LLMs, conversão executável BPMN-Moise ou comunicação entre linguagens AOP diferentes. O BPMN e o plano anterior estão preservados como material de estudo e propostas de continuidade.

## Tutorial preservado

```text
python scripts/laboratorio.py validar
python scripts/laboratorio.py executar --modo coletar --cenario 3 --segundos 15
python scripts/verificar_indicadores.py
```

Esses comandos são da base inicial e não executam a competição. Os arquivos numéricos de exemplo anteriores continuam identificados como ilustrativos. Consulte o [registro da preparação](docs/README-antes-da-competicao.md) e a [origem dos arquivos](docs/origem-do-tutorial.json).

As dependências mantêm suas licenças. O `search.jar` do tutorial é obtido pelo lançador com conferência de integridade e não é redistribuído no pacote de fontes. O relatório acadêmico e o enunciado permanecem no acervo da disciplina; este diretório contém o laboratório e suas evidências.

## Continuidade após a aula de normas — 30/11/2026

O [plano de antecipação e aprendizado](docs/normas-e-aprendizado.md) relaciona a campanha ao conteúdo da aula. S2 mantém monitoramento durante a execução; a estratégia S3 e o treinamento permanecem propostas. O [aplicativo educativo independente](https://github.com/MASS-Marco/gold-miners-exploradores) publica seu próprio motor JavaScript e uma comparação reproduzível em terminal. A documentação nova não altera código, políticas ou resultados da campanha de 10/11.
