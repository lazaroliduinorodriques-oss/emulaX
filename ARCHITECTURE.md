# EmulaX — Arquitetura (Fase 1)

## Camadas (MVVM + Clean simplificado)
```
app/src/main/
├─ assets/                 game_profiles.json · gta5_hud.json   (padrões embutidos)
└─ java/com/emulax/app/
   ├─ domain/              Models.kt        (GameProfile, PerfTier, HudLayoutFile, Binding, Game…)
   ├─ data/                JsonStore (remoto→cache→asset), Repositories, GameIdentifier/Scanner, HardwareProbe
   ├─ engine/              LaunchPlanner → LaunchPlan → EmulationEngine (StubEngine | Box64Engine)
   ├─ input/               InputSink (fronteira HUD → container), AxisToKeys
   ├─ hud/                 HudState, HudComponents (stick/botão/câmera/glass), VirtualHud (overlay + edição)
   └─ ui/                  theme · launcher · detail · play  (Compose + ViewModel)
```

## Fluxo "adicionar jogo → jogar"
1. Usuário escolhe a pasta (SAF). `GameScanner` procura `.exe` e `GameIdentifier` casa com `executables`/`folderHints` do `game_profiles.json`.
2. `HardwareProbe` classifica o aparelho (LOW/MID/HIGH, Qualcomm ou não).
3. `LaunchPlanner` escolhe o tier do perfil + driver (turnip em Adreno, fallback nos demais) e junta WINE/BOX64/DXVK em um mapa de variáveis → `LaunchPlan`.
4. `EmulationEngine.start(plan)` devolve um `Flow<EngineEvent>`. O motor real (`Box64Engine`, esqueleto) monta o `ProcessBuilder` com o `env` do plano; a UI nunca conhece variáveis de ambiente.
5. O `VirtualHud` é desenhado sobre a superfície do jogo e entrega eventos ao `InputSink` (a implementar: XTest/evdev virtual/gamepad XInput no container).

## JSON local ou remoto
`JsonStore.load`: cache remoto validado → asset embutido. `refresh` baixa de `REMOTE_BASE` (raw.githubusercontent.com) e só grava se o JSON decodificar. Ajuste `REMOTE_BASE` para seu repositório. Ajustes do usuário no HUD ficam separados (`filesDir/hud_overrides/<gameId>.json`), então atualizar o layout remoto não apaga a personalização.

## Pendências conhecidas
- Rootfs/Box64/Wine/driver e o XServer não estão incluídos; `StubEngine` simula o boot.
- `InputSink` real; capas via `coverUrl`; Room no lugar de SharedPreferences; benchmark real no `HardwareProbe`.
- Variáveis de Box64/DXVK e teclas do GTA V são pontos de partida: valide por build do Box64 e por versão do jogo.
- Projeto não foi compilado neste ambiente (sem rede): pode haver pequenos ajustes de import/versões.
