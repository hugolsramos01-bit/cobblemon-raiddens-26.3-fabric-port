# Checklist de testes — Raid Dens no Minecraft 26.3

Use esta lista para registrar a validação do port. Marque uma caixa só depois de executar o cenário e anotar a versão, o resultado e, quando houver, o log ou captura. Teste de GameTest não substitui validação visual no cliente nem teste com mais de um jogador.

## Estado registrado

- **2026-11-30 — candidato público 0.14.4:** servidor dedicado descartável com o JAR SHA-256 `1d870ef9e036aa86973e375490911abd50af5da3c6919a91080d5db0263b430b`: recompensas e estados de fechamento sintéticos foram salvos e recuperados após reinícios limpos; cristais de teste consumiram estados de vitória e derrota. Com a frequência temporariamente aumentada, 33 cristais naturais surgiram em 36 chunks novos do Overworld e 3 em 36 chunks do Nether quando este foi explicitamente habilitado. Nenhum jogador se conectou nesses testes. A geração padrão do Nether continua desabilitada. Os detalhes e limites estão em [port-26.3-review.md](port-26.3-review.md).
- **2026-11-30 — GameTests e cliente dedicado local:** a suíte registrou 35 testes obrigatórios aprovados, incluindo cinco cenários que retornaram sem execução (quatro explicitamente ignorados e a medição opcional de geração desativada); 30 executaram seus cenários. Em execuções anteriores separadas, o cliente automatizado conectou-se ao dedicado de testes, abriu uma bolsa, tentou resgatar recompensa com PC cheio e reconectou com recompensa pendente. O ambiente usa autenticação offline e ponte de teste; não substitui cliente externo nem multiplayer real.

- **2026-11-18 — investigação e estabilização da batalha E2E:** o protocolo continha `-raiddamage` e o handler recebia alvo, sessão e boss corretos; a vida não mudava porque os dispatches estavam parados num `WaitDispatch` do Cobblemon para animações de entrada/ação. O GameTest consumia ticks simulados mais depressa que esse atraso baseado em relógio real. O teste agora espera a fila inicial drenar antes de enviar o turno e permite até 20.000 ticks para as esperas reais. Validação: cenário isolado passou duas vezes (`C:\dev\raiddens-014-integration\fabric\run-gametest-raiddamage-verify\logs\latest.log` e `C:\dev\raiddens-014-integration\fabric\run-gametest-raiddamage-repeat\logs\latest.log`) e suíte completa passou 15/15 (`C:\dev\raiddens-014-integration\fabric\run-gametest-full-stability\logs\latest.log`, 5.713 s). Não foi necessária alteração de produção em `RaidDamageInstruction`; não é um defeito funcional do dano de raid. Ainda não foi repetido em máquinas/ritmos diferentes.

- **2026-11-18 — correção Showdown + batalha real de raid + validação em servidor externo:** 13 GameTests de servidor passaram em `9.893 s` (`C:\dev\logs\raiddens-showdown-battle-final.log`), sem avisos do Showdown. Cobertos: recuperação seletiva de `showdown/sim/index.js` sem apagar `showdown/`, combinações Asymmetric standalone / Genesis Forms / Mega Showdown, batalha real de raid com scripts `raidboss`, `shield`, `cheerattack` e `cheerdefense`, dano compartilhado (`-raiddamage`), invalidação de `conditionCache` após `/reload` com efeito comprovado numa segunda batalha e limpeza de `RaidHelper.ACTIVE_RAIDS`. Os 3 JARs recompilados (`Cobblemon-fabric-1.8.4+26.3.jar` SHA-256 `813ca2c7bf0570c101ffd9cdbe52e1f33312a8fd0d941c65004ac79d0b4f1981`, `asymmetricbattles-fabric-1.4.2+1.8.4+26.3-dev.jar` SHA-256 `e24fe918f4aec9724ecb0b3a749306fa518199ed00313ed24d91042862087501`, `cobblemonraiddens-fabric-0.14.3+1.8.4+26.3-dev.jar` SHA-256 `77a361396523327b0e063a0529a0100f7ae5d76e421d4d3117cdc79b2b6b0798`) foram validados juntos em servidor dedicado externo com e sem Mega Showdown (`C:\dev\logs\external-server-msd-run.log` e `C:\dev\logs\external-server-standalone-run.log`).


- **2026-11-18 — revalidação das correções locais (execução anterior à estabilização E2E acima):** `asymmetric-battles-26.3-port :fabric:build` passou e `raiddens-014-integration :fabric:jar` passou. Os GameTests adicionais cobrem cache frio de boss, reroll cancelado sem mutação da toca e o recuperador diferenciando snapshots legados, arquivo stock do Cobblemon e arquivo customizado. Um run de 14 testes passou antes da inclusão do caso de cache frio (`C:\dev\raiddens-014-integration\run-gametest-diagnostic2\logs\latest.log`); no run seguinte, 14 de 15 passaram e o cenário E2E de batalha atingiu o limite aguardando a fila de dano (`C:\dev\raiddens-014-integration\run-gametest-checkpoint\logs\latest.log`). A causa e a validação posterior estão na entrada de investigação acima. JARs então avaliados: Asymmetric Battles SHA-256 `10741C75EEEA27643A5BA88B3A15C4BFAA189701025BE04C9B47BE955B19D066`; Raid Dens SHA-256 `38C316F826DD8A6896B47B1887A2981A9E1AA367CDB1076BDED0E1337787E4B0`.

- **2026-11-17 — revisão adicional:** 11 GameTests de servidor passaram, incluindo uso da Wishing Piece, filtro do cache e restauração do orçamento na geração direta do boss. Log: `C:\dev\logs\raiddens-review-reset-test.log`. Os scripts do Showdown foram ignorados na inicialização desse teste e precisam de investigação; a validação do reset agendado e de batalhas reais permanece pendente.

- **2026-11-16 — integração upstream 0.14.3:** `:fabric:build` passou e executou 8 GameTests de servidor, incluindo os componentes padrão da Wishing Piece e o limite de rerolls por den. `:fabric:runClientGameTest` também passou, verificando modelos/ícones de itens e renderização do mundo. Os dados e receitas carregaram sem erro fatal. A inicialização avisa sobre duas entradas nas tabelas de loot de Raidite, cujo conteúdo é igual ao do JAR upstream 0.14.3; o comportamento de drops ainda precisa de um teste próprio. O JAR atual ainda não foi testado em servidor externo ou multiplayer. Consulte `port-26.3-review.md` para detalhes.

- **2026-10-18 — GameTests Fabric:** `:fabric:runGameTest` terminou com sucesso: 5 testes requeridos passaram no total. Quatro cenários abaixo são deste port; o quinto pertence ao conjunto carregado pelo ambiente.
- **Coberto pelos GameTests do port:** registro e colocação do Raid Crystal; shard abaixo do limite não converte; shard carregado converte; persistência serializada do estado global/reset e sync do boss.
- **Ainda não é E2E:** não foi iniciada uma raid real, não ocorreu batalha contra um boss e não foram verificados vitória, derrota, captura ou recompensa.
- **Não validado na rodada de 18/10:** cliente/UI, geração natural em mundo novo, servidor externo e multiplayer. As entradas posteriores registram avanços parciais.

## P0 — Pode avançar sem outro jogador

### GameTests / servidor integrado

- [x] **Registro e colocação do Raid Crystal:** ID do bloco e block entity; colocação em mundo de teste. — GameTest passou em 2026-10-18.
- [x] **Shard insuficientemente carregado:** não converte e mantém energia/stack. — GameTest passou em 2026-10-18.
- [x] **Shard no limite de energia:** produz Raid Crystal. — GameTest passou em 2026-10-18.
- [x] **Round-trip de dados:** estado de participação limpa, ciclo global, reset por den, estado de raid legado/atual e dados de sync. — GameTest passou em 2026-10-18.
- [x] **Wishing Piece — defaults e orçamento:** componentes abrangem Tier 1–7; o block entity aceita orçamento esgotado e orçamento restante. — GameTest passou em 2026-11-16. Isso não substitui usar o item em um den real.
- [x] **Carregamento das receitas:** receitas da Wishing Piece usam o codec de ingrediente da versão 26.3 e são aceitas no carregamento de datapacks/GameTests. — GameTest passou em 2026-11-16.
- [x] **Uso da Wishing Piece em sobrevivência:** GameTest coloca cristal, usa uma peça, confirma consumo de uma unidade e do limite, e verifica que uma segunda tentativa com limite esgotado não consome outra. — Passou em 2026-11-16.
- [x] **Restauração do limite na geração:** GameTest chama a geração de boss com `wishUsed=false` e confirma que o limite volta ao valor configurado. — Passou em 2026-11-17. O agendamento do reset natural ainda precisa ser validado em jogo.
- [x] **Scripts de batalha do Showdown:** corrigido em `ShowdownLoader` e `StatusEffectsReloadListener`; GameTest de 2026-11-18 comprovou inicialização dos 4 scripts (`raidboss`, `shield`, `cheerattack`, `cheerdefense`), aplicação de escudo (`|-status|...|shield`) e dano compartilhado (`-raiddamage`), invalidação de `conditionCache` após `/reload` com efeito em batalha subsequente e limpeza da sessão (`C:\dev\logs\raiddens-showdown-battle-final.log`).
- [x] **Cache de bosses:** GameTest alterna filtros de aventura e raid comum no mesmo tier e verifica a categoria retornada, incluindo lista vazia de tipos. — Passou em 2026-11-16.
- [ ] **Wishing Piece em jogo:** fabricar cada faixa, confirmar tooltip/faixa de tier, rerrolar den elegível, consumir uma peça por sucesso, respeitar o limite e verificar se o reset natural restaura o orçamento.
- [ ] **Recompensa e OT:** ganhar raid com recompensa Pokémon, capturar com Poké Ball e confirmar que o OT é o jogador que recebeu a recompensa.
- [ ] **`/crd forceclear`:** executar durante raid ativa e confirmar encerramento, saída dos participantes, limpeza da instância e estado correto do cristal.
- [ ] **Abrir um mundo novo:** servidor inicia e registra dimensões, blocos, itens, receitas, loot tables, estruturas e dados de boss sem erro fatal.
- [ ] **Geração natural do den:** explorar chunks novos; confirmar que surge nos biomas previstos, que a estrutura não substitui blocos indevidos e que o cristal fica acessível.
- [ ] **Interação solo com cristal natural e colocado:** conferir mensagens, custo/condições, criação da região, boss, teleporte e retorno ao encerrar.
- [ ] **Início de raid solo com Pokémon válido:** desafio aceito, batalha criada uma única vez e estado do den muda corretamente.
- [ ] **Validação de entrada:** sem Pokémon elegível, Pokémon inválido/indisponível, den ocupado ou pedido duplicado deve falhar sem consumir recursos nem deixar raid presa.
- [ ] **Vitória contra boss:** batalha termina, estado de conclusão é salvo, progresso/advancement correto e fluxo de recompensa é acionado.
- [ ] **Derrota e encerramento sem vitória:** estado, teleporte/saída, limpeza de entidades e possibilidade de reset ficam consistentes.
- [ ] **Recompensas por tier:** conferir tabela e quantidades de cada tier, inventário cheio e que reprocessar o resultado não duplica prêmio.
- [ ] **Captura ou recusa do Pokémon**, se habilitada para a configuração usada: sucesso, falha, cancelamento e inventário cheio.
- [ ] **Reset após salvar e reiniciar o servidor:** confirmar cooldown/ciclo e estado por den em disco, não apenas serialização em memória.
- [ ] **Recuperação de falha:** fechar servidor durante raid e reabrir; não deixar boss, região, batalha ou participantes órfãos.
- [ ] **Compatibilidade de batalha:** executar ao menos uma raid sem Mega Showdown e, quando instalado, outra com Mega Showdown; registrar separadamente.

### Cliente solo

- [ ] Abrir e fechar telas de pedido, raid e recompensa com mouse e teclado; verificar botões, textos, escala e ausência de crash.
- [ ] Confirmar HUD/vida/escudo do boss atualiza durante a luta e desaparece no fim ou ao sair da região.
- [ ] Confirmar feedback de áudio/efeitos e renderização do cristal e do boss sem erro de render.
- [ ] Conectar com cliente e servidor usando exatamente o mesmo conjunto de mods; conferir sincronização inicial e após reload de recursos.

## P1 — Precisa de duas pessoas

Deixar pendente até ser possível abrir o mundo para outro jogador; os casos abaixo não podem ser provados por um GameTest solo simples.

- [ ] Jogador A inicia a raid; jogador B vê o den no estado certo e consegue entrar pelo fluxo esperado.
- [ ] Jogador B tenta entrar antes/depois do início, em den ocupado e fora da região; confirmar respostas e limites.
- [ ] Ambos veem a mesma batalha, HP/escudo, turno, efeitos e fim da raid; nenhuma interface fica desatualizada.
- [ ] Cada participante elegível recebe sua recompensa uma vez; entrar/sair ou reconectar não duplica prêmio.
- [ ] B desconecta antes do início, durante a luta e no instante da vitória; A consegue concluir e o estado salva corretamente.
- [ ] A desconecta durante a luta; verificar política de encerramento/recuperação e que o den não fica bloqueado.
- [ ] Dois jogadores enviam pedido quase simultaneamente; só uma raid começa e os recursos não são consumidos duas vezes.
- [ ] Um participante tenta usar comando/admin sem permissão; o servidor rejeita sem alterar raid alheia.

## P2 — Distribuição e servidor dedicado

- **Progresso até 30/11/2026:** um servidor Fabric isolado, fora do Gradle, iniciou com Cobblemon 1.8.4, Asymmetric Battles 1.5.1, Raid Dens 0.14.4 e RCT API. O JAR mais recente testado na inicialização desse servidor é o `5b80f6557b7985be39a83cbe42740a34de3e101de9639be8dd060ce776e4000c`; os cenários de persistência e geração acima usaram o JAR anterior, `1d870ef9e036aa86973e375490911abd50af5da3c6919a91080d5db0263b430b`. Nenhum cliente real se conectou. Um cliente automatizado usou uma bolsa e interagiu com recompensas em um dedicado local do ambiente de testes, com autenticação offline. Detalhes em [port-26.3-review.md](port-26.3-review.md).

- [ ] Instalar o JAR e dependências numa instância Fabric limpa, fora do Gradle; iniciar cliente e servidor dedicado.
- [ ] Entrar no servidor dedicado com cliente limpo e comparar as versões/dependências exigidas.
- [ ] Criar mundo novo no servidor dedicado e deixar chunks com den gerar naturalmente.
- [ ] Reiniciar servidor com jogadores fora e dentro de uma raid; validar persistência, reset e logs.
- [ ] Validar configuração de operadores, permissões, mensagens de erro e comportamento com mods opcionais ausentes.

## Registro de cada execução

Copie este bloco para cada rodada importante:

```text
Data/hora:
Commit/JAR:
Minecraft / Fabric / Cobblemon:
Mods adicionais:
Mundo novo ou existente / seed:
Jogadores:
Cenário(s) da checklist:
Resultado esperado:
Resultado observado:
Log, captura ou caminho do relatório:
```
# Client/server raid challenge regression — 2026-12-06

An opt-in Fabric client GameTest connects to a disposable offline dedicated
server over loopback, opens a generated Zubat den, and sends the actual raid
challenge packet. With the Cobblemon defend-owner memory fix built locally,
the battle opened, stayed running for 100 client ticks, and the owned Pokémon's
visible-entities memory was registered. All three crystal/key interaction
scenarios also passed. Command: `:fabric:runClientGameTest
-PverifyCrystalInteraction`. The initial run against the previous Cobblemon
development JAR crashed in `DefendOwnerSensor` due to an unregistered memory.
This does not demonstrate a raid victory, rewards, or multiplayer, and the
fix was not part of public.4 at the time of this test.

# Optional Jade compatibility — 2026-12-08

Candidate dev.5 splits the providers. A client/dedicated-server GameTest with
Jade 26.3.5+fabric loaded successfully, opened generated dens with and without
key requirements, and started a real raid battle. Without Jade, all 48
required server GameTests and the same client interaction test passed. The
Jade tooltip's visual appearance and data contents were not checked in-game.

A client development run with Raid Dens dev.4 and Jade 26.3.5+fabric failed
at startup while Jade registered `RaidDensJadePlugin`: its server data provider
also implements a client component provider, which this Jade API rejects.
Jade is not in the public.5 modpack. This test demonstrates a compatibility
failure for that combination, not a crash of the published pack by itself.
Split the server and client providers and retest with and without Jade before
claiming that optional integration works.

