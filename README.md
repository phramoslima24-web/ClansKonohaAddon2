# NarutoTo_ClanExpansion

Addon **independente** para o mod **NarutoTo** (Minecraft 1.20.1 / Forge 47). Adiciona um sistema completo de clas:
**Uchiha, Uzumaki, Hyuga e Nara**, com bairros em Konoha, NPCs, hierarquia, missoes, reputacao, sucessao, tecnicas, conquistas e eventos.

Nao modifica o JAR original, nao substitui nenhum arquivo do NarutoTo e nao copia o codigo dele.

## Dados do projeto original (resultado da analise)

| Item | Valor |
|---|---|
| Minecraft | 1.20.1 |
| Forge | 47.x (`loaderVersion [47,)`); o addon compila contra 1.20.1-47.3.0 |
| Java | 17 |
| Origem do mod | MCreator (pacote `net.mcreator.narutoto`), usa GeckoLib |
| Clas no original | advancements `narutoto:uchiha_clan`, `uzumaki_clan`, `hyuga_clan`, `nara_clan` |
| Rank ninja | variavel `show_rank` + advancements `narutoto:genin/chunin/jonin` |
| Vila dos NPCs | tags de entidade `forge:konoha_ninja`, `forge:missing_nin`, `forge:bad_ninja`, ... |
| Konoha | structure jigsaw `narutoto:konoha_village` (casas `konoha_village_house1..5`) |
| Tecnicas | pergaminhos (`narutoto:*_scroll`) |

## Como o addon se integra (sem duplicar nada)

* **Sem dependencia de compilacao do NarutoTo.** A integracao e feita em tempo de execucao por registry, tags, advancements e reflexao
  (`NarutoBridge`). Por isso o repositorio **nao precisa** do JAR original e o build no GitHub nao quebra por mapeamentos.
  Se algum campo do original mudar, o addon usa valores padrao em vez de travar.
* **Casas:** os bairros usam os modelos originais `konoha_village_house1..4` (se nao carregarem, ha uma casa simples de reserva).
* **NPCs:** reaproveita as entidades `uchiha_npc_*`, `hyuga_npc`, `konoha_jonin/chunin/genin` etc. com nomes, papel e comportamento do addon.
* **Tecnicas:** cada no da arvore concede o **pergaminho original** do NarutoTo; nenhuma tecnica e recriada.
* **Konoha na geracao:** o addon detecta a structure `narutoto:konoha_village` ao carregar o chunk e constroi os 4 bairros nos 4 cantos,
  sem sobrepor pecas da vila, aos poucos (1 tarefa por tick, so com jogador por perto). Funciona em mundos ja existentes.

## Estrutura

```
NarutoTo_ClanExpansion/
├── .github/workflows/build.yml     # compilacao automatica (Java 17 + Gradle 8.1.1)
├── build.gradle / settings.gradle / gradle.properties
├── README.md
└── src/main
    ├── java/br/narutoto/clanexpansion
    │   ├── ClanExpansionMod.java, ClanConfig.java
    │   ├── clan/      Clan, ClanRank, ClanService, Promotion, Succession, Techniques, Achievements
    │   ├── data/      NarutoBridge, PlayerProfile, District, ClanSavedData (salvo com o mundo)
    │   ├── world/     VillageDetector, DistrictGenerator
    │   ├── npc/       NpcManager, NpcEvents, ClanRelations, Dialogue, Role, goals/ (IA)
    │   ├── mission/   MissionTemplate, MissionManager, SpecialMissions, KillTracker, MissionEvents
    │   ├── event/     ClanEvents (eventos aleatorios + tick central)
    │   └── command/   ClanCommands
    └── resources     META-INF/mods.toml, pack.mcmeta
```

## Dependencias

* Minecraft 1.20.1, Forge 1.20.1-47.3.0 (ForgeGradle 6.0, mapeamentos oficiais), Java 17, Gradle 8.1.1.
* Em execucao: **NarutoTo 0.4.1 ou superior** (obrigatorio, declarado em `mods.toml`) e, por consequencia, as dependencias do NarutoTo (GeckoLib).

## Compilar pelo GitHub Actions

1. Crie um repositorio no GitHub (ex.: `NarutoTo_ClanExpansion`).
2. Envie **todo o conteudo desta pasta** (inclusive `.github/`) para a branch `main`:
   `git init && git add . && git commit -m "ClanExpansion" && git branch -M main && git remote add origin <URL> && git push -u origin main`
   (ou arraste os arquivos pela interface web; mantenha a pasta `.github/workflows/build.yml`).
3. Abra a aba **Actions**. O workflow *Build NarutoTo_ClanExpansion* roda sozinho a cada push (ou clique em **Run workflow**).
4. Ao terminar (verde), abra a execucao e, em **Artifacts**, baixe **NarutoTo_ClanExpansion** (um ZIP contendo o `.jar`).
   Extraia o ZIP: o arquivo `NarutoTo_ClanExpansion-1.0.0.jar` e o addon.
5. **Importante ao atualizar:** apague do repositorio os arquivos antigos antes de enviar a versao nova
   (`git rm -r .` e depois copie esta pasta), e remova o `.jar` antigo da pasta `mods/`. O build agora falha com mensagem
   clara se sobrar mais de um `@Mod` ou `mods.toml` (era a causa do erro `mods.toml missing metadata for modid clanexpansion`).
6. Se o build falhar, abra o passo "Compilar" e copie o erro: e a forma mais rapida de eu corrigir.

## Instalar

1. Instale Minecraft 1.20.1 + Forge 47.x.
2. Coloque na pasta `mods/`: `narutoto-0_4_1-forge.jar` (original), GeckoLib (exigido pelo NarutoTo) e `NarutoTo_ClanExpansion-1.0.0.jar`.
3. Em servidor dedicado, instale nos dois lados (servidor e clientes).
4. Entre no mundo. Perto de uma Konoha, os bairros sao construidos aos poucos e os NPCs aparecem. (Admin: `/clan admin gerar`).

## Como jogar

* Seu cla e detectado pelo advancement do NarutoTo. Conversar (clique direito) com o **Lider** do bairro abre um menu clicavel no chat.
* `/clan status`, `/clan missoes`, `/clan entregar`, `/clan promocao`, `/clan tecnicas`, `/clan treinar`, `/clan conquistas`
* Lideranca: `/clan candidatar` (eleicao ou reconhecimento), `/clan desafiar` (duelo com o lider NPC), `/clan assumir` (cargo vago), `/clan abdicar`
* **Extermínio do proprio cla (Jounin):** `/clan missão` -> aceitar/recusar. 30 membros; ao concluir o cla fica hostil para sempre, Konoha ama voce.
* **Revolta (lider):** `/missão lider:Revolta contra a vila` -> derrote 40 ninjas de Konoha. `/clan lider convocar|dispensar|defesa|paz`.
* Admin (op nivel 2): `/clan admin setclan|setrank|pontos|rep|resetar|gerar|evento|bairros`.

## Regras principais

* **Hierarquia:** Recruta, Subchefe, Subchefe 2, Subchefe 3, Lider; promocoes por missoes + reputacao + rank ninja.
* **Reputacao independente:** Konoha, cla e fama mundial. Atacar membros do cla reduz a reputacao; chegar a -500 torna o cla hostil.
* **Sucessao:** so existe um lider por cla. Lider NPC morto -> cargo vago por 2 minutos (jogador pode assumir), depois um Subchefe 3 NPC assume.
* **Populacao limitada:** por bairro 1 lider, 3 subchefes, guardas e membros configuraveis; maximo de vilas com bairros configuravel.
* **Salvamento:** perfis, lideres, bairros e guerras ficam no `SavedData` do mundo (`data/narutoto_clanexpansion.dat`).
* **Configuracao:** `config/narutoto_clanexpansion-common.toml`.

## Limitacoes honestas

* **Nao compilado localmente** (voce pediu compilar no GitHub). O codigo passou numa checagem de sintaxe, mas so o primeiro build mostrara erros de API, se houver.
* **Nara e Uzumaki nao tem modelos proprios** no NarutoTo: usam os modelos de ninja de Konoha com nomes/papeis proprios. Modelos novos exigiriam arte (GeckoLib).
* **Interface em chat** (botoes clicaveis), nao telas customizadas: evita exigir codigo/arte de cliente.
* **Tecnicas = pergaminhos originais.** Despertar do Sharingan/Byakugan continua sendo do NarutoTo; o addon exige isso para os nos avancados do Uchiha.
* Bairros gerados em tempo de execucao (nao por datapack) para nao substituir arquivos do NarutoTo; sao construidos gradualmente quando ha jogador por perto.
* Os NPCs originais `uchiha_npc_*`/`hyuga_npc` que ja nascem na vila tambem contam como membros do cla (hostilidade e extermínio).


## Atualização: invasões e desafios de liderança

* Jutsus/ataques de um jogador não causam dano aos NPCs do próprio clã.
* Cada invasor marcado nos eventos de invasão, ataque nukenin e pedido de ajuda concede ao jogador que o derrotar +50 de fama mundial e +100 de reputação/confiança do clã.
* Ao terminar invasão ou ataque nukenin, o bairro é reconstruído pelo gerador do addon (estruturas padronizadas do bairro). Isso restaura a construção do addon, não snapshots de alterações personalizadas feitas por jogadores.
* `/clan desafiar` leva o desafiante e o líder NPC para uma arena isolada, com piso e paredes de bedrock. Vitória transfere a liderança e retorna o jogador; derrota mata o jogador, mantém o líder e retorna após o respawn.
* A arena é criada em coordenadas remotas da mesma dimensão; não é uma dimensão separada.
