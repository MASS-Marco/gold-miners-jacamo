# Plano de evolução

Equipe confirmada em 10/11/2026: Marco Aurélio Santos de Souza, Gustavo Cézar Gurgel Threiss e Vilson Moro. A preparação original foi individual.

## Situação após a implementação de 10/11/2026

P1 a P4 foram implementados e avaliados em 120 partidas principais. P5 usa Moise pela API de entidades organizacionais e o interpretador NPL, sem os artefatos ORA4MAS. O comportamento de S1 e S2 foi mantido igual, com monitoramento separado dos compromissos. A liberação por indisponibilidade observada e por prazo está implementada; P6 não inclui conversão BPMN-Moise nem uma campanha dedicada de falha permanente de agente. P7 foi avaliado em 36 partidas com valores 1/3 e três depósitos. P8 permanece fora do escopo.

O recorte inicial da ponte foi concluído com JaCaMo-REST e cinco casos locais, incluindo controle sem mensagem, duplicata, outra partida e informação vencida. A PWA JavaScript, JADE e MASPy continuam separados. A integração entre plataformas não foi implementada.

As [evidências](../experimentos/evidencias/final-2026-11-10/) e o [protocolo final](../experimentos/protocolo-final.json) registram os resultados e seus limites. Próximas investigações: separar compartilhamento de reservas, variar o prazo de manutenção do alvo e isolar os efeitos de valores de minério e número de depósitos.

## Plano original e critérios de desenvolvimento

A tabela e as propostas seguintes preservam o desenho anterior à implementação; a situação atual está no resumo acima.

| Etapa | Critério para considerar pronta |
|---|---|
| P0 Preparação concluída | Compilar; verificar regras; executar coleta e depósito; preservar fontes e evidências. |
| P1 Competição local | Duas equipes de quatro agentes, placar separado, início e fim de partida, passos e conflitos definidos. |
| P2 Informação e invariantes | Remover acesso global da política; validar percepção por equipe, conservação, capacidade, ocupação e contagem única de entrega. |
| P3 S0 e S1 | Executar políticas independente e coordenada no mesmo ambiente, com reservas atômicas e regras de liberação. |
| P4 Campanha inicial | Controlar sementes e ordem das ações; trocar lados; registrar dados de todas as partidas. |
| P5 S2 | Representar papéis e missões com Moise/ORA4MAS e acompanhar normas em NPL; manter os critérios de alocação de S1 para avaliar o conjunto organizacional e normativo. |
| P6 Adendo | Implementar um caso de recuperação, conservar a identidade do recurso e confirmar conclusão por evento do ambiente. Comparar políticas equivalentes. |
| P7 Extensões do enunciado | Experimentar minerais de valores diferentes e múltiplos depósitos em configurações comuns às equipes. |
| P8 Bônus | Avaliar mistura de AOP ou LLM somente com núcleo estável e tempo disponível. |

## Decisões de desenho que devem preceder a campanha

1. Definir quais diferenças do cenário 2006 serão reproduzidas e registrar cada simplificação.
2. Definir a ordem de resolução de movimentos, disputas e depósitos por passo; não favorecer sempre o mesmo identificador.
3. Manter no máximo um portador por recurso e uma identidade nova quando surgir um recurso na mesma célula.
4. Determinar como o ambiente conhece a equipe responsável pela entrega e rejeita eventos duplicados.
5. Tornar explícita a informação permitida aos agentes e aos artefatos de equipe.
6. Preparar uma possibilidade de interoperabilidade, solicitada por Marco em 16/10/2026, e discutir com Jomi o recorte e os critérios acadêmicos. Não há exigência docente confirmada. O programa atual usa competição local, sem adaptador XML/TCP histórico.

## Interoperabilidade - proposta da aula de 16/10/2026

A [Ponte de Agentes](https://ponte-de-agentes-marco.tendervale5.chatgpt.site/aula) apresenta o mecanismo e um roteiro público para a turma. A [PWA educativa](https://gold-miners-exploradores.tendervale5.chatgpt.site/?nivel=laboratorio) usa JavaScript; este projeto executa Jason/JaCaMo. As duas implementações ainda não se comunicam.

Primeiro recorte proposto: transmitir uma descoberta de ouro de um agente para outro ambiente, registrar a recepção e verificar sua influência numa decisão. Uma PWA que apenas exibe o evento é um observador inicial; a cooperação entre agentes exige que um receptor interprete e use a informação.

- Definir contrato versionado: partida, identificador do evento, origem/eixos das coordenadas, passo, remetente, conteúdo e resultado esperado.
- Selecionar a dupla de implementações e criar adaptadores; JaCaMo/MASPy, JaCaMo/JADE e JaCaMo/PWA são alternativas, não integrações existentes.
- Separar informação, pedido de ação e conclusão. HTTP 200 e presença de crença não comprovam a execução física da coleta.
- Comparar cenários com e sem intercâmbio sob regras, percepções e políticas equivalentes; uma semente igual não garante mapas iguais em motores diferentes.
- Medir perdas, duplicatas, atraso, uso da informação e entregas. Correlacionar envio, recepção e efeito nos registros.

Critério mínimo: duas implementações independentes trocam uma mensagem segundo o contrato e o receptor demonstra a interpretação esperada. Essa extensão não está implementada e não altera os critérios já definidos para a competição local. A seleção de modelos para produção fica fora deste experimento acadêmico.

## Relação com trabalhos anteriores

O Contract Net e os leilões oferecem alternativas futuras de alocação, mas a reserva simples vem primeiro. BPMN documenta o processo; Moise explicita compromissos. O artefato do ambiente confirma o resultado físico. Os modelos em `docs/modelos` são propostas de análise; não são componentes executados pelo lançador.

## Recorte da proposta preliminar de 10/11/2026

O primeiro experimento da Ponte será delimitado a JaCaMo-REST: informar uma descoberta, observar a recepção e a decisão do coletor e confirmar o efeito no ambiente. O contrato identificará remetente, partida, conteúdo e prazo; os agentes terão somente a informação permitida na mesma partida. Outra plataforma dependerá de adaptador e teste posterior.

Uma norma acompanhará a obrigação de concluir a entrega após a aceitação da tarefa, enquanto ela permanecer válida. O ambiente fornecerá a evidência de cumprimento. NPL distinguirá o prazo vencido da perda das condições de manutenção; planos e artefatos implementarão a recuperação ou redistribuição. O experimento ainda será desenvolvido.

## Revisão de 30/11/2026

A continuidade está detalhada em [Normas, antecipação e aprendizado](normas-e-aprendizado.md): separar fatores da coordenação, estimar consequências antes de assumir tarefas e só depois avaliar aprendizado com treino e teste distintos. São propostas; a política S2 avaliada permanece inalterada.
