# Normas, antecipação e aprendizado no Gold Miners

Proposta de continuidade preparada em 30/11/2026. Os mecanismos descritos abaixo ainda não integram o motor 0.2.1 da PWA nem a política S2 avaliada no JaCaMo.

## O que a aula acrescenta

A aula de 27/11 apresentou *Anticipatory Thinking in Normative Contexts*, de Jomi F. Hübner, Elena Yan, Luis G. Nardin e Olivier Boissier. A demonstração combina Jason(F) e NPL para simular o efeito de planos sobre o ambiente e sobre as normas. O exemplo inclui proibição de entrar em zona de circulação restrita, condição de ativação e obrigação de passar por um portal antes do destino. A adaptação seleciona alternativas da biblioteca de planos e não requer treinamento. Fonte técnica pública: [Jason(F)](https://github.com/jomifred/future-bdi).

No laboratório acadêmico, S2 usa a mesma política de S1 e verifica obrigações de entrega em NPL. As normas tornam observáveis os desfechos dos compromissos. A política atual não consulta uma simulação de consequências normativas para escolher planos. No aplicativo educativo, nem mesmo essa camada NPL está implementada: existem regras JavaScript, memória e reserva didática.

| Mecanismo | Pergunta | Situação atual |
|---|---|---|
| Regras físicas | A ação é possível no mundo? | Implementado nos dois motores, com regras diferentes |
| Monitoramento normativo | A obrigação terminou cumprida, vencida ou inativa? | Implementado em S2/JaCaMo |
| Antecipação normativa | O plano escolhido tende a violar uma norma? | Continuidade proposta |
| Aprendizado | A experiência modifica a política ou seu modelo? | Continuidade proposta |

## Primeiro experimento: antecipar o prazo

Pergunta: estimar a viabilidade antes de assumir uma reserva reduz descumprimentos sem reduzir excessivamente as entregas?

1. Manter S2 como referência congelada. Registrar versão, percepção local, orçamento e regras comuns.
2. Em uma estratégia S3 separada, estimar ações para alcançar o minério, coletar, voltar e depositar usando somente o mapa conhecido. Informação desconhecida deve permanecer explícita. A estimativa de falhas usa parâmetros conhecidos ou estimados a partir de observações, sem acesso privilegiado ao estado oculto.
3. Comparar aceitar a tarefa, selecionar outro alvo e adiar. Uma regra inicial de viabilidade por distância é uma heurística antecipatória limitada; não equivale, por si só, à arquitetura completa Jason(F).
4. Registrar estimativa, prazo, alternativa escolhida, motivo e desfecho. Falhas, congestionamento e mudanças tornam a previsão falível.
5. Separar dois ensaios: estimativa somente observada e estimativa efetivamente usada na escolha. Isso permite distinguir qualidade de previsão de efeito sobre a política.

Critérios: entregas, valor por ação, violações por compromisso aceito, taxa de aceitação, atrasos, cancelamentos, obrigações ainda ativas, custo de decisão e erro da previsão. Reduzir violações recusando todas as missões não é sucesso. Obrigações inativas não devem ser contadas automaticamente como descumpridas. [Semântica do NPL](https://github.com/moise-lang/npl).

## Antes de aprender, separar os mecanismos

Comparar quatro configurações com a mesma navegação: memória individual; apenas compartilhamento; apenas reserva; compartilhamento com reserva. Em outro ensaio, variar depósitos e valores separadamente. O experimento anterior alterou cada par de mecanismos em conjunto e não identificou seus efeitos isolados.

## Recorte para aprendizado por reforço

Uma hipótese viável é aprender a selecionar alvos ou prioridades, preservando coleta, capacidade e depósito como regras do ambiente. Começar com poucas alternativas permite inspecionar a política e comparar com a escolha por menor custo de rota.

O estado deve derivar apenas de percepção, memória e informação autorizada da equipe. O retorno pode combinar valor entregue, custo de deslocamento e penalização de violações. Os pesos são hipóteses a definir antes do teste, não números já validados. Se houver filtro normativo de ações, registrar também o que fazer quando o conjunto admissível estiver vazio: aguardar, recusar ou pedir revisão, sem esconder o caso.

O ambiente tem observação parcial e outras políticas atuando. Uma tabela Q com estado resumido pode ser um piloto didático, mas esse resumo pode não satisfazer a propriedade de Markov. Começar com os outros agentes fixos reduz a dificuldade de não estacionariedade. Uma política aprendida não deve receber o mapa global usado apenas pelo observador.

Separar mapas/sementes de treino, validação e teste. Registrar várias sementes de treinamento, congelar a política para avaliação, trocar lados e comparar sob o mesmo orçamento. Reportar custo total de treino, custo de decisão, dispersão e diferenças pareadas. O conjunto de teste não pode orientar ajuste de recompensa ou hiperparâmetros.

Controles: regras atuais; heurística por custo de rota; antecipação sem aprendizado; aprendizado sem antecipação; combinação dos dois. Avaliar entregas e conformidade simultaneamente. Não atribuir ao aprendizado um ganho causado apenas por mais informação ou mais processamento. Referência introdutória: [Sutton e Barto, *Reinforcement Learning: An Introduction*, 2. ed.](https://mitpress.ublish.com/book/reinforcement-learning-an-introduction-2).

## Reaproveitamento entre JaCaMo e PWA

Memória individual, explicação de decisão, reprodução por passos e exportação são bons recursos didáticos da PWA. Confirmação institucional da entrega, distinção entre atraso e cancelamento e contratos de mensagens são mecanismos úteis da base acadêmica.

A implementação compartilhada exige um contrato comum: mapa exportado, observações, ações válidas, resolução de conflitos, capacidade, prazo, comunicação e término. Sementes iguais em geradores distintos não garantem cenários iguais. A PWA resolve movimentos simultaneamente e tem três agentes por equipe; a campanha JaCaMo usa quatro e turnos sequenciais. Não comparar seus placares como desempenho de linguagens.

## Limite desta revisão

Esta proposta não altera os resultados publicados de novembro. Não há implementação S3, treinamento, integração PWA–JaCaMo ou evidência de aprendizado humano. O passo imediato para a entrega é explicar essa fronteira e manter a versão avaliada reproduzível.
