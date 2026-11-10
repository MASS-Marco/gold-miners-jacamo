# Créditos e origem

Base obtida em 09/10/2026 do [tutorial oficial Gold Miners do JaCaMo](https://jacamo-lang.github.io/jacamo/tutorials/gold-miners/readme.html).

O tutorial atribui sua preparação inicial a **João Leite**, com base na implementação de **Rafael Bordini, Jomi Hübner e Maicon Zatelli**. Esses créditos foram preservados nos arquivos. `miner-coleta.asl` é a solução oficial `solutions/miner1.asl`, não uma estratégia nova produzida para este trabalho.

O repositório JaCaMo informa LGPL versão 3. O texto consultado está em `licenses/JaCaMo-LGPL-3.0.txt`, acompanhado do texto GPL 3 ao qual a LGPL se refere. O Gradle Wrapper preserva os avisos próprios dos seus arquivos. As dependências mantêm suas respectivas licenças.

`lib/search.jar` foi preservado sem alteração a partir do ZIP do tutorial; sua origem e integridade constam do manifesto. O manifesto interno do JAR não informa uma licença específica. Esse componente não foi relicenciado pela preparação local.

Preparação acadêmica: Marco Aurélio Santos de Souza. Foram acrescentados lançador, verificações, documentação, correções delimitadas e modelos de análise. As modificações estão descritas em `docs/alteracoes-do-tutorial.md`. A base oficial e os resultados próprios devem permanecer distinguíveis em futuras entregas.

## Versão competitiva de 10/11/2026

Projeto de Marco Aurélio Santos de Souza, Gustavo Cézar Gurgel Threiss e Vilson Moro. O pacote `mining.contest`, os agentes `contest-miner` e `bridge-*`, a navegação `jia.contest_route`, as especificações em `src/org` e os scripts de competição, análise e ponte implementam o recorte da equipe. O tutorial anterior continua preservado; seu código não foi apresentado como criação da equipe.

A versão competitiva usa as bibliotecas oficiais Jason, CArtAgO, Moise, NPL e JaCaMo-REST. A integração organizacional usa a API de entidades Moise; a avaliação normativa usa o interpretador NPL. `LocalRest` adapta a inicialização e o encerramento do JaCaMo-REST 0.7 para os testes locais, sem copiar ou redistribuir seu código-fonte.
