# Experimentos e evidências

`protocolo-final.json` descreve a campanha executada em 10/11/2026. Os parâmetros foram fixados após o piloto e antes das partidas principais. `protocolo.json` preserva a proposta inicial de outubro como histórico.

`evidencias/verificacao-inicial.json` registra a verificação funcional realmente executada, com data e hashes. `evidencias/sessao-inicial.json` registra a sessão de estudo de 15 segundos. Os marcadores de integração estão em texto, sem saídas auxiliares de servidores de inspeção.

`execucoes` recebe cada rodada de estudo e validação. Essa pasta é ignorada no Git, pois pode crescer rapidamente. Evidências selecionadas para o relatório devem manter configuração, versão e vínculo com os registros completos.

## Campanha final de 10/11/2026

Em `evidencias/final-2026-11-10` estão 120 partidas principais, 36 partidas exploratórias, seis repetições e cinco casos da ponte. Os diretórios `principal`, `extensao` e `replicacao` contêm `matches.jsonl`, `events.jsonl`, a configuração CSV e o manifesto de validação. `analise/analysis.json` e `analise/teams.csv` são produzidos pelo analisador; não são exemplos inventados.

A análise confere ações, placares, itens, reservas e estados normativos a partir dos eventos. As seis repetições preservaram suas sequências completas de ações. Os 30 pares da comparação S1/S2 também preservaram o comportamento nas mesmas posições. O relatório apresenta estatística descritiva, com 30 pares mapa-semente por confronto principal e nove por confronto exploratório.

S0 entregou 22,57 itens por partida e S1, 19,37 na comparação principal. S1 eliminou a sobreposição de alvos. Na extensão conjunta de três depósitos e valores de minério 1 e 3, a diferença favoreceu S1 em 5,11 unidades de valor. O desenho não isola qual desses dois fatores provocou a mudança.

Em S2 foram registrados 1.857 compromissos: 1.185 cumpridos, 66 não cumpridos no prazo, 577 inativos e 29 ainda ativos no encerramento. As 66 entregas tardias pontuaram no ambiente, sem apagar o descumprimento. Os cinco casos da ponte estão em `ponte/`; os 32 testes do núcleo estão em `testes/`.

Para repetir a análise, consulte os comandos do README principal. Os resultados de tempo dependem da máquina e incluem o registro de eventos; não são um benchmark isolado das bibliotecas.

`exemplo-indicadores.json` e `evidencias/exemplo-indicadores-calculado.json` usam números **ilustrativos**, inventados para explicar eficiência, eficácia e efetividade simulada. A execução do cálculo é real; os números de entregas não foram observados no simulador. `scripts/verificar_indicadores.py` confere as fórmulas e rejeita entradas inválidas.
