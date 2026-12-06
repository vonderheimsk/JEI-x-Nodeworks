# JEI x Nodeworks

Addon client-side que integra o **Just Enough Items (JEI)** ao **Nodeworks (NW)**: ao clicar no **+** de uma receita no JEI com o Inventory Terminal aberto, os ingredientes que faltam e que a rede sabe craftar são pedidos ao autocraft do NW, usando a própria janela de quantidade do NW.

## Funcionalidades

- **Confirmar todos:** abre a janela de quantidade do NW para o primeiro ingrediente faltante craftável; Craft/Enter pede ele e todos os próximos com as quantidades que faltam. Shift + Craft/Enter pede só o atual, para revisar um por um. Uma dica embaixo da janela mostra o que cada tecla faz.
- **Quantidade exata:** desconta inventário do jogador, grid, rede, itens prontos na linha fixada e crafts ainda em andamento.
- **Shift+clique:** pede o suficiente para 1 stack do resultado.
- **Prévia no JEI:** slots craftáveis em azul, faltantes sem autocraft em vermelho, botão azul/laranja e tooltip com o que será craftado.
- **Craftáveis bloqueados:** itens com receita mas sem Network Controller ou sem handler aparecem em vermelho com o motivo, e não entram na fila.
- **Fila de espera por CPU:** o NW recusa crafts quando todos os CPUs estão ocupados; o addon guarda o pedido e o reenvia quando um craft do jogador termina.
- **Preenchimento automático:** quando os crafts terminam, o grid é preenchido sozinho com a receita. Cancelável no painel (clique direito) e cancelado se você mexer no grid com outro item.
- **R / U / A no terminal:** os atalhos do JEI funcionam nos itens da rede (com a variante certa), na linha fixada e no painel da fila.
- **Alt + clique no JEI:** com o terminal aberto, Alt + clique num item da lista ou dos bookmarks do JEI abre a janela de craft do NW (Shift: 1 stack).
- **Tooltip da rede:** com o terminal aberto, os itens mostram a quantidade na rede e se são craftáveis.
- **Painel da fila:** à esquerda do terminal, no estilo visual do NW, mostra os próximos itens e os que aguardam CPU; clique direito remove um item da espera.
- **Esc/Cancelar** em qualquer janela cancela a fila inteira, incluindo o que ainda não foi enviado.
- **Falha segura:** se uma versão do NW quebrar a integração, o addon se desliga com um aviso no log, sem crash.

## Configuração

Em **Mods → JEI x Nodeworks → Config** (tela nativa do NeoForge) ou no arquivo `config/jeinw-client.toml`. Tudo vem ligado por padrão:

| Seção | Opção | O que faz |
|---|---|---|
| `transfer` | `autoCraftMissing` | O **+** abre a janela de craft para os faltantes craftáveis. |
| `transfer` | `confirmAllByDefault` | Craft/Enter pede todos; Shift pede só o atual. Desligado: o contrário. |
| `transfer` | `autoFillGrid` | Preenche o grid quando os crafts terminam. |
| `queue` | `waitForFreeCpu` | Guarda pedidos recusados por CPU ocupado e reenvia depois. |
| `queue` | `showQueuePanel` | Mostra o painel da fila. |
| `jei` | `altClickCraft` | Alt + clique na lista/bookmarks do JEI pede craft. |
| `jei` | `networkTooltip` | Estoque e autocraft da rede no tooltip. |

As mudanças valem na hora, sem reiniciar.

## Compatibilidade

| Componente | Versão |
|---|---|
| Minecraft | 26.1.2 |
| NeoForge | 26.1.2.x (desenvolvido com 26.1.2.109) |
| Nodeworks | 0.11.3 até < 0.12 |
| JEI | 29.6.2 ou superior (desenvolvido com 29.6.2.31) |
| Java | 25 |

Só precisa estar instalado no **cliente**. O servidor não precisa do addon.

## Build

Requer JDK 25 (o desenvolvimento usou Eclipse Temurin 25 em `%USERPROFILE%\.jdks`).

```powershell
.\gradlew.bat build
```

O jar sai em `build/libs/jeinw-<versão>.jar`.

## Testes de compatibilidade

Verificam, sem abrir o jogo, se uma versão do Nodeworks ou do JEI quebra a integração (assinaturas, mixins, premissas de comportamento e faixa de versões):

```powershell
.\gradlew.bat test
.\gradlew.bat test "-Pcompat_nodeworks_version=0.12.0"
.\gradlew.bat test "-Pcompat_jei_version=29.7.0.10"
```

Detalhes em [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), seção 12.

## Rodar em desenvolvimento

```powershell
.\gradlew.bat runClient
```

O run de dev carrega NW, JEI, KotlinForForge e GuideME automaticamente.

## Documentação

- [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md): requisitos e decisões.
- [docs/PUBLISHING.md](docs/PUBLISHING.md): checklist e textos para Modrinth/CurseForge.
- [CHANGELOG.md](CHANGELOG.md): mudanças por versão.
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): funcionamento interno, pontos de integração com NW e JEI, segurança, desempenho e manutenção.

## Licença

MIT. Veja [LICENSE](LICENSE).
