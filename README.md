# Lorito's Future (Android)

Jogo nativo Android de combate espacial futurista construído com **Kotlin**, **Jetpack Compose** e **Material Design 3**, reescrito a partir do projeto web **Lorito's Future**.

## Recursos Portados

- **Tela Título & Central de Comando**: Apresentação com arte espacial em tela cheia, navegação rápida entre Comando, Mundos, Missões, Frota e Hangar, além de atalhos de som e conta.
- **Motor de Combate Espacial (60 FPS)**: Loop completo em `Canvas` (1280×720 virtual escalado para qualquer tela) com joystick tátil, disparo automático ou manual, míssil teleguiado com dano em área, escudo defletor, 5 arquétipos de inimigos, ímã de créditos/núcleos, efeitos de partículas e chefes de fase com Fase 2 e laser varredor.
- **7 Mundos Estelares & 21 Missões**: Setor Azul, Planeta Vermelho, Portal Cósmico, Cidade Neon, Região Glacial, Área Desértica e Área 51, com fundos temáticos e dificuldade progressiva.
- **4 Naves Desbloqueáveis & Hangar**: Interceptora VX-9, Vanguarda Aegis, Espectro Fantasma e Titã Solar com sprites recortados dinamicamente e 4 árvores de evolução (Velocidade de Tiro, Força do Canhão, Blindagem e Recarga do Míssil).
- **Áudio Sintetizado em Tempo Real**: Motor PCM via `AudioTrack` para lasers, explosões, escudos, impactos, chefes e transições de tela.
- **Persistência Local**: Progresso salvo automaticamente no dispositivo via `SharedPreferences` + JSON (`kotlinx.serialization`).

## Limitações Conhecidas

- A validação automática de pagamentos Pix (Mundos 6 e 7), sincronização na nuvem (Firebase Firestore), autenticação Google e painel administrativo dependem da configuração explícita do projeto Firebase no ambiente.
