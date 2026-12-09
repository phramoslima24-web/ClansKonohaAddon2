# NarutoTo_ClanExpansion — 0.3.0

Addon independente para **NarutoTo 0.4.1**, Minecraft **1.20.1**, Forge **47.x** e Java **17**. O JAR original não é alterado.

## Integração confirmada nos arquivos de referência

- O mod original declara `modId=narutoto`, versão `0.4.1`, Minecraft `1.20.1` e loader Forge `[47,)`.
- Os arquivos fornecidos contêm os avanços `uchiha_clan`, `uzumaki_clan`, `hyuga_clan`, `nara_clan` e `jonin`.
- Entidades registradas existentes: `uchiha_npc_1`, `uchiha_npc_2`, `uchiha_npc_3`, `hyuga_npc`, `konoha_genin`, `konoha_chunin`, `konoha_jonin` e `konoha_anbu`.
- Não foram encontrados registros de entidades Nara ou Uzumaki no pacote 0.4.1. Para esses dois clãs, esta versão usa aldeões vanilla identificados por dados persistentes e nomes do clã.
- As fontes incluem pools e estruturas da vila de Konoha. O addon detecta a estrutura registrada `narutoto:konoha_village` quando um jogador entra na área da estrutura.

## Funcionalidades desta versão

### Bairros

- Detecta a estrutura de Konoha existente; não substitui nem edita o JAR original.
- Constrói quatro pequenos distritos em posições diferentes ao redor do centro da estrutura, um para cada clã.
- Reutiliza os templates originais `narutoto:konoha_village_house1` a `house3` quando o espaço está livre; se o template não puder ser colocado, usa uma casa simples de reserva. Cada bairro também recebe pátio de treinamento, membros e guardas.
- Só substitui ar e vegetação nos pontos de construção. Não substitui blocos sólidos existentes.
- A geração é executada uma vez por mundo e registrada em `SavedData`.
- Os distritos só são criados quando o jogador entra na área da estrutura de Konoha; não são gerados em qualquer ponto aleatório do mundo.

### População e comportamento

- Uchiha e Hyuga usam entidades já registradas pelo NarutoTo.
- Nara e Uzumaki usam aldeões vanilla nomeados, com tags persistentes de clã, papel e hierarquia.
- Cada bairro recebe líder, subchefe, guarda, moradores e um golem sentinela.
- Membros próximos podem seguir o jogador quando a reputação é positiva; membros Uchiha/Hyuga podem receber alvo hostil quando o jogador é traidor. Sentinelas defendem o bairro.
- `/clan convocar` manda membros próximos do clã seguirem o jogador.
- A população de um clã se recompõe durante a missão de extermínio para permitir alcançar o objetivo 30/30 sem manter dezenas de NPCs carregados ao mesmo tempo.
- A morte do líder NPC aciona sucessão para outro membro; se não houver outro, é criado um sucessor.

### Progressão, reputação e missões

- Clã detectado pelos avanços originais e perfil persistido no jogador.
- Rank ninja independente do rank do clã.
- Hierarquia: Recruta, Subchefe, Subchefe 2, Subchefe 3 e Líder.
- Reputação separada com clã, Konoha e fama mundial.
- `/clan contrato`: contrato de cinco criaturas hostis/nukenins.
- `/clan missao`: proposta especial após avanço Jounin; `/clan missao aceitar` ou `/clan missao recusar`.
- O extermínio exige 30 membros identificados do próprio clã; ao concluir, o jogador fica marcado como traidor e a reputação é alterada.
- `/missao lider:Revolta_contra_a_vila`: líder inicia revolta e precisa derrotar 40 entidades registradas com ID `narutoto:konoha_*`.
- `/clan promover`, `/clan lider` e `/clan desafiar` controlam progressão e liderança.
- `/clan status` mostra rank, missões e reputações.

### Técnicas

A árvore possui quatro desbloqueios por clã, com requisitos de missões:

- Uchiha: Sharingan, Katon, Genjutsu e Mangekyo.
- Uzumaki: Correntes, Fuinjutsu, Vitalidade e Chakra.
- Hyuga: Byakugan, Punho Gentil, Rotação e Hakke.
- Nara: Kagemane, Kage Nui, Armadilha e Estratégia.

Comandos: `/clan tecnica`, `/clan tecnica desbloquear <nome>` e `/clan tecnica usar <nome>`.

**Nota técnica:** como o pacote de referência não expõe uma API pública estável para acionar todas as procedures de jutsu do MCreator, as técnicas novas deste addon usam efeitos vanilla como implementação funcional inicial. Elas não são apresentadas como os jutsus originais animados do NarutoTo e não substituem as técnicas já existentes.

### Eventos e conquistas

- Eventos periódicos: invasão de nukenins (4 pillagers marcados), torneio de treinamento e reunião dos representantes.
- Dez avanços próprios do addon; os marcos principais são concedidos por código.
- Os eventos usam um intervalo de mundo para evitar disparos constantes.

## Comandos

| Comando | Função |
|---|---|
| `/clan ajuda` | Lista comandos |
| `/clan status` | Perfil, hierarquia, reputações e progresso |
| `/clan contrato` | Inicia contrato de combate |
| `/clan missao` | Recebe proposta especial, se Jounin |
| `/clan missao aceitar` | Aceita a proposta |
| `/clan missao recusar` | Recusa sem penalidade |
| `/clan promover` | Avança a hierarquia conforme missões |
| `/clan lider` | Assume a liderança após requisitos |
| `/clan desafiar` | Desafio de liderança como Subchefe 3 |
| `/clan convocar` | Convoca membros próximos |
| `/clan tecnica` | Lista árvore de técnicas |
| `/clan tecnica desbloquear <nome>` | Desbloqueia técnica conforme progresso |
| `/clan tecnica usar <nome>` | Usa técnica desbloqueada |
| `/missao lider:Revolta_contra_a_vila` | Inicia revolta como líder |

## Limitações conhecidas — leitura importante

Esta é uma expansão funcional ampla, mas não equivale a um sistema de RPG completo com diálogos e integração interna com cada procedure do MCreator:

1. Os bairros são construídos proceduralmente em volta da estrutura Konoha quando ela é detectada, não adicionados diretamente aos pools Jigsaw originais. As casas reaproveitam os templates já carregados do NarutoTo quando disponíveis. Isso evita sobrescrever os arquivos do NarutoTo.
2. Nara e Uzumaki são aldeões vanilla nomeados; os arquivos 0.4.1 não fornecem entidades/modelos próprios desses clãs.
3. O comportamento social é baseado em navegação, alvos e reputação. Não há diálogos ramificados, linguagem natural, nem sistema completo de relações entre todos os NPCs.
4. As técnicas novas usam efeitos vanilla; a ativação das animações e procedures originais requereria integração com APIs internas do NarutoTo que não estão expostas como API pública.
5. A revolta só contabiliza entidades com IDs de Konoha confirmados (`narutoto:konoha_*`). Outros NPCs sem identificação de facção não são contados para evitar falsos positivos.
6. Os eventos implementados são invasão, torneio e reunião; não há uma guerra persistente entre todos os clãs ou uma simulação de vila completa.
7. A sucessão automática cobre os líderes NPC criados pelo addon. A liderança do jogador é persistida separadamente.

## Compilação pelo GitHub Actions

1. Extraia o ZIP.
2. Crie um repositório GitHub e envie o conteúdo da pasta `NarutoTo_ClanExpansion` para a raiz do repositório (incluindo `.github`).
3. Abra **Actions** e aguarde `Build NarutoTo ClanExpansion`.
4. Quando terminar com sucesso, abra a execução e baixe o Artifact `NarutoTo_ClanExpansion`.
5. Coloque o `.jar` em `mods` junto com `narutoto-0.4.1-forge-1.20.1.jar` e as dependências exigidas pelo mod original.

## Dependências

- Minecraft 1.20.1
- Forge 47.x (workflow compila contra 47.2.0)
- Java 17
- NarutoTo 0.4.1 (dependência obrigatória)
- Dependências do próprio NarutoTo conforme a instalação do usuário (por exemplo GeckoLib/Photon/Pehkui/PlayerAnimator quando exigidas pela configuração do mod).

O projeto não inclui nem redistribui o JAR original. Nenhuma compilação local foi executada nesta entrega; o workflow do GitHub Actions é o caminho de verificação de build.
