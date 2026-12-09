# NarutoTo_ClanExpansion

Addon Forge separado para NarutoTo 0.4.1, Minecraft 1.20.1.

## O que esta versão implementa

- Mod independente (`clanexpansion`), com dependência obrigatória de `narutoto` 0.4.1 ou superior.
- Detecção da afiliação do jogador através dos avanços oficiais do NarutoTo (`uchiha_clan`, `uzumaki_clan`, `hyuga_clan`, `nara_clan`).
- Detecção do avanço `narutoto:jonin` para restringir a missão especial.
- Perfil persistente no NBT do jogador: hierarquia, reputações, fama, progresso e estados das missões.
- Comandos `/clan status`, `/clan missao`, `/clan missao aceitar`, `/clan missao recusar`, `/clan promover` e `/clan lider`.
- Comando de revolta `/missao lider:Revolta_contra_a_vila`.
- Contagem de mortes para NPCs Uchiha/Hyuga conhecidos e NPCs Konoha identificados pelo ID do registro.
- Dados do addon copiados ao jogador após morte/respawn.

## Limitações conhecidas desta entrega

Este é um **primeiro núcleo funcional**, não a implementação completa de todos os sistemas pedidos. A análise dos arquivos mostrou modelos/entidades Uchiha e Hyuga, mas não identificou NPCs registrados de Nara e Uzumaki. Esta versão ainda não adiciona os NPCs ausentes, bairros/estruturas, população, IA social, seguidores, eventos mundiais, árvore de habilidades, conquistas próprias, votação/sucessão por NPCs ou hostilidade persistente de todas as populações. A contagem de 30 membros só funciona para os IDs de NPC Uchiha e Hyuga já encontrados no pacote 0.4.1. A revolta só conta entidades cujo ID começa por `narutoto:konoha_`.

Os sistemas de missões normais, recompensas, progressão de NPCs e estruturas não são simulados: não há API pública do NarutoTo documentada no material recebido para registrar missões/estruturas de forma segura. O addon não modifica nem substitui o JAR original.

## Compatibilidade analisada

- Minecraft 1.20.1.
- Java 17.
- NarutoTo 0.4.1, `modId=narutoto`.
- O `mods.toml` do JAR declara `loaderVersion="[47,)"`, mas não informa o patch exato do Forge.
- O projeto usa Forge `1.20.1-47.2.0` como baseline de build. Se o servidor exigir outro Forge 47.x, ajuste a dependência `minecraft` no `build.gradle` e `forge_version` em `processResources`.

O código integra-se ao NarutoTo via IDs de avanços e registros, sem importar classes internas do mod original. Assim, evita acoplamento a classes geradas pelo MCreator.

## Compilar pelo GitHub Actions

1. Crie um repositório GitHub vazio.
2. Envie todos os arquivos desta pasta para a raiz do repositório.
3. Abra **Actions** e habilite workflows, se solicitado.
4. Execute o workflow **Build NarutoTo ClanExpansion** (ou faça push na branch `main`).
5. Abra a execução concluída e baixe o artifact `NarutoTo_ClanExpansion`.
6. Coloque o `.jar` baixado em `mods/` junto com o NarutoTo original e suas dependências.

Não coloque o JAR do NarutoTo dentro do projeto nem altere o JAR original.

## Comandos

- `/clan status` — exibe clã, rank e reputações.
- `/clan contrato` — inicia um contrato básico para derrotar 5 criaturas hostis; registra missões concluídas e reputação.
- `/clan missao` — solicita a missão especial; exige avanço `narutoto:jonin`.
- `/clan missao aceitar` / `/clan missao recusar` — responde à proposta pendente.
- `/clan promover` — promove conforme quantidade de missões registradas no perfil.
- `/clan lider` — assume liderança após Subchefe 3 e 30 missões registradas.
- `/missao lider:Revolta_contra_a_vila` — inicia a revolta se o jogador for líder.

Nota: o contrato básico é acionado por comando, sem NPC de quadro de missões. As promoções podem ser alcançadas repetindo contratos, até os limites de hierarquia definidos.
