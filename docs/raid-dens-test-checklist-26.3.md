# Checklist de testes — Raid Dens no Minecraft 26.3

Use esta lista para registrar a validação do port. Marque uma caixa só depois de executar o cenário e anotar a versão, o resultado e, quando houver, o log ou captura. Teste de GameTest não substitui validação visual no cliente nem teste com mais de um jogador.

## Estado registrado

- **2026-11-16 — revisão da branch Fabric 26.3:** sete testes obrigatórios de servidor passaram. O teste de cliente carregou modelos, animações e texturas e renderizou itens e mundo. O JAR com a licença MIT iniciou um servidor dedicado isolado com Cobblemon 1.8.4 e encerrou corretamente, sem conexão de jogador. Os cenários de batalha completa e multiplayer abaixo continuam pendentes. Consulte `port-26.3-review.md` para versões e comparação com o original.

- **2026-10-18 — GameTests Fabric:** `:fabric:runGameTest` terminou com sucesso: 5 testes requeridos passaram no total. Quatro cenários abaixo são deste port; o quinto pertence ao conjunto carregado pelo ambiente.
- **Coberto pelos GameTests do port:** registro e colocação do Raid Crystal; shard abaixo do limite não converte; shard carregado converte; persistência serializada do estado global/reset e sync do boss.
- **Ainda não é E2E:** não foi iniciada uma raid real, não ocorreu batalha contra um boss e não foram verificados vitória, derrota, captura ou recompensa.
- **Não validado nesta rodada:** cliente/UI, geração natural em mundo novo, servidor externo e multiplayer.

## P0 — Pode avançar sem outro jogador

### GameTests / servidor integrado

- [x] **Registro e colocação do Raid Crystal:** ID do bloco e block entity; colocação em mundo de teste. — GameTest passou em 2026-10-18.
- [x] **Shard insuficientemente carregado:** não converte e mantém energia/stack. — GameTest passou em 2026-10-18.
- [x] **Shard no limite de energia:** produz Raid Crystal. — GameTest passou em 2026-10-18.
- [x] **Round-trip de dados:** estado de participação limpa, ciclo global, reset por den, estado de raid legado/atual e dados de sync. — GameTest passou em 2026-10-18.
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
