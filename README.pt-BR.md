# Alice: Madness Returns – Bug Fixer

[English](README.md) | **Português**

Programa **portátil** em Java que corrige os bugs mais conhecidos da versão PC (Steam) de **Alice: Madness Returns**: guarda-chuva que não abre, Hysteria que não ativa com Enter, controles que perdem comandos, atraso do mouse, FPS travado e resolução.

Feito por **Nildo**.

> Não é um trainer e não mexe na memória do jogo: o programa só edita os arquivos de configuração e faz backup de tudo antes.

![Aba Bug fixes](docs/images/bug_fixes.png)

---

## Funcionalidades

### Aba "Bug fixes"
| Correção | O que faz |
|---|---|
| **Guarda-chuva (Block)** | O modelo `Key_Block` do jogo vem sem `true / OnRelease false`, então o guarda-chuva nunca abre depois que o jogo reconstrói os controles. O programa corrige o comando. |
| **Controles** | Restaura os comandos completos de ataque, pulo, interagir, mira, Vorpal Blade, Teapot Cannon e menu (ESC) em `[Engine.KeyCommands]`. |
| **Hysteria** | Em muitos PCs o **Enter** nunca chega ao jogo durante a gameplay. O programa move a Hysteria para outra tecla (padrão **V**) em todos os lugares onde ela é definida: `AliceInput.ini`, `AliceControlLayout.ini`, `DefaultInput.ini`, `DefaultControlLayout.ini` e o perfil. Ela passa a usar o espaço "Switch target (right)" dos controles. Opcional: a tecla do guarda-chuva também ativa a Hysteria quando ela está pronta. |
| **Menu / Interagir** | Se ESC (menu) ou C (interagir / Gato de Cheshire) ficaram sem tecla no perfil, são reatribuídos. |

### Aba "Controls / Key bindings"
- Mostra as 33 ações do jogo com tecla primária e secundária para cada perfil.
- **Game defaults** volta às teclas padrão (com a Hysteria no V).
- Clique numa célula e aperte a tecla, o botão do mouse ou a roda.
- Teclas repetidas ficam destacadas.
- **Apply to this profile** ou **Apply to all profiles** gravam no `GameConfig_PC.CFG`.

![Aba Controls / Key bindings](docs/images/controls.png)

### Aba "Cursor · FPS · Resolution"
- **Cursor / Mouse:** desliga a suavização do mouse (o atraso da câmera), iguala a velocidade dos eixos X e Y e ajusta a sensibilidade.
- **Frame rate:** limite de 30 a 360 FPS ou sem limite, desliga o VSync do jogo e remove um frame de atraso de renderização (`OneFrameThreadLag`).
- **Resolution:** resolução e tela cheia/janela, gravadas no `AliceEngine.ini` e em todos os perfis.

![Aba Cursor · FPS · Resolution](docs/images/cursor_fps_resolution.png)

> [!WARNING]
> **Capítulo 5 – canhão de pinball da Dollhouse:** com o frame rate acima de 60 FPS você pode ficar preso no canhão de pinball. Coloque o limite em **60 FPS** na aba "Cursor · FPS · Resolution" antes desse trecho e aumente de novo depois.

### Segurança
- Backup automático dos arquivos originais em `Documentos\My Games\Alice Madness Returns\AliceGame\_AliceBugFixBackup`.
- O botão **Restore originals** desfaz tudo.
- Opção de travar os `.ini` como somente leitura, para o jogo não desfazer as correções.
- O programa avisa se o jogo estiver aberto. Feche o jogo antes de aplicar.

---

## Como usar

1. Baixe o `AliceBugFix_Portable.zip` na aba **Releases** e extraia.
2. Feche o jogo.
3. Abra o `AliceBugFix.exe`.
4. Escolha as correções e clique em **Apply fixes** (ou use as outras abas).
5. Abra o jogo e carregue o seu perfil.

**Sobre a Hysteria:** ela só ativa com a Alice quase morta, quando aparece o ícone da Hysteria e toca um som. O texto do ícone sempre diz "Enter" porque é fixo na interface do jogo; use a tecla que você escolheu.

---

## Arquivos que o programa edita

| Arquivo | Local |
|---|---|
| `AliceInput.ini`, `AliceEngine.ini`, `AliceControlLayout.ini` | `Documentos\My Games\Alice Madness Returns\AliceGame\Config` |
| `GameConfig_PC.CFG` (um por perfil) | `Documentos\My Games\Alice Madness Returns\AliceGame\CheckPoint\<perfil>` |
| `DefaultInput.ini`, `DefaultControlLayout.ini` | `...\steamapps\common\Alice Madness Returns\AliceGame\Config` (encontrada pela Steam; a data original do arquivo é mantida) |

---

## Compilar

Requisito: **JDK 21**. Os scripts usam o caminho `C:\Program Files\Java\jdk-21.0.12.1\bin`; ajuste a linha `set "JDK=..."` se o seu for outro.

| Script | Resultado |
|---|---|
| `build.bat` | Gera `AliceBugFix.jar` |
| `run.bat` | Abre o `.jar` |

A versão `.exe` portátil (com Java embutido) fica só na aba **Releases**.

---

## Estrutura do projeto

```
AliceBugFix/
├─ docs/images/                  capturas de tela do README
├─ src/nildo/alicefix/
│  ├─ App.java                   janela principal e aba "Bug fixes"
│  ├─ ControlsPanel.java         editor de teclas
│  ├─ KeyCapture.java            captura de tecla / mouse
│  ├─ DisplayPanel.java          aba Cursor · FPS · Resolution
│  ├─ Fixes.java                 todas as correções, backup e restore
│  ├─ IniFile.java               editor de .ini que preserva o arquivo original
│  ├─ ProfileConfig.java         leitura/escrita do GameConfig_PC.CFG
│  ├─ UBuf.java                  leitura/escrita binária (strings do Unreal Engine 3)
│  ├─ Glyphs.java                ícones desenhados em Java2D
│  └─ res/icon_*.png             ícones da janela
├─ build.bat · run.bat
└─ README.md · README.pt-BR.md
```

---

## Aviso

Projeto de fã, sem ligação com a EA ou a Spicy Horse. Use por sua conta e risco; o backup automático permite voltar ao estado original a qualquer momento.
