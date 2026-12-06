# PassaNorte 🌿

Aplicativo mobile de turismo amazônico para Manaus: um **passaporte digital do explorador** com rotas oficiais, carimbos em pontos turísticos, guia de IA e perfil de turismo sustentável.

## 📱 Funcionalidades

| Tela | Descrição |
|---|---|
| **Login / Cadastro** | Autenticação (Google, CPF brasileiro) e criação de novo passaporte |
| **Home** | Busca de pontos turísticos, categorias, eventos ao vivo e sugestões |
| **Detalhe do Ponto** | Informações do ponto turístico, horários, preço e carimbo digital (check-in por proximidade, < 100 m) |
| **Minhas Rotas** | Rotas oficiais com progresso (ex.: 3/4 pontos visitados, 1.4 km de caminhada) |
| **Guia IA** | Assistente especialista amazônico que monta o dia perfeito em Manaus (roteiros, orçamento, transporte) |
| **Perfil** | Passaporte do explorador, carimbos coletados, brindes resgatados e preferências |
| **Check-in** | Carimbo digital instantâneo ao chegar no ponto |
| **Conclusão de Rota** | Resumo da rota concluída, pontos ganhos e carimbos novos |

## 🛠️ Stack

- **Kotlin** + **Jetpack Compose** (Material 3, edge-to-edge)
- **Navigation Compose** para o fluxo de navegação
- **Gradle** com version catalog (`gradle/libs.versions.toml`)
- SDK mínimo 24 / target e compile SDK 37

## 📂 Estrutura

```
app/src/main/java/br/edu/uea/passanorte/
├── MainActivity.kt          # NavHost e definição de rotas (object Routes)
├── ui/
│   ├── components/          # PassaNorteBottomBar, PillTextField
│   ├── screens/             # Login, Cadastro, Home, DetalhePonto,
│   │                        # MinhasRotas, GuiaIa, Perfil, Checkin, ConclusaoRota
│   └── theme/               # Color, Type, Theme (paleta verde/mint amazônica)
```

As rotas de navegação estão centralizadas em `Routes` (`MainActivity.kt`), com destinos: `login`, `cadastro`, `home`, `detalhe/{spotId}`, `minhas_rotas`, `guia_ia`, `perfil`, `conclusao_rota/{routeId}` e `checkin/{spotId}`.

## 🔗 Integração com o backend

O app consome a stack passanorte-backend pela edge Kong: **Retrofit + OkHttp + kotlinx-serialization** (`data/`), sessão JWT persistida em **DataStore** (`data/TokenStore.kt`) com refresh serializado no `SessionInterceptor` (rotação única por família; replay revoga tudo no backend). ViewModels em `ui/viewmodels/` alimentam cada tela via `StateFlow`.

| Tela | Endpoints |
|---|---|
| Login / Cadastro | `POST /api/v1/tourists`, `POST /api/v1/session` (+ refresh/logout) |
| Home | `GET /tourist-spots` (busca, categoria, lat/lng), `/categories`, `/events`, `GET /me/balance`, `/visits`, `/enrollments` |
| Detalhe do Ponto | `GET /tourist-spots/{id}` (horários, eventos, raio de check-in) + `GET /visits/{spotId}` |
| Check-in | `POST /visits` com GPS real (`GpsLocator`, LocationManager); rejeição de geofence tratada inline |
| Minhas Rotas | `GET /routes` × `GET /enrollments` (progresso + inscrição) |
| Conclusão de Rota | `GET /routes/{id}` + `/enrollments/{id}` + `/me/balance` (créditos de guaranás) |
| Perfil | `GET/PATCH /me`, `GET/PUT /me/interests`, logout `DELETE /session` |
| Guia IA | `POST /conversations`, `POST /conversations/{id}/messages` (RAG síncrono) |

### Configuração da edge

- Base URL default: `https://localhost:8443` com o cert dev (CN=localhost). No emulador, use `adb reverse tcp:8443 tcp:8443` para mapear o localhost do emulador ao do host (ou `-PapiBaseUrl=https://10.0.2.2:8443` + cert com SAN compatível).
- Permissões: `INTERNET` + localização fina/coarse (pedida no fluxo de check-in).

### Gaps do backend (refletidos honestamente na UI)

- `/me/coupons` e emissão de códigos de resgate pós-conclusão **não existem** — a tela de conclusão mostra créditos de guaranás, sem voucher/QR fake.
- Insights (`/dashboard`) é painel administrativo — estatísticas do perfil derivam de `/visits` + `/enrollments` + `/me/balance`.
- O chatbot roda atrás do profile `chatbot` do Compose: `docker compose --profile chatbot up -d chatbot` (e restart do Kong se ele subiu depois).

## ▶️ Rodar

1. Suba o backend (backend README): `docker compose up -d --wait` + profile do chatbot se quiser o Guia IA.
2. Gere um usuário no Swagger (`https://localhost:8443/docs/auth`) ou cadastre pelo app.
3. No Android Studio/CLI: `./gradlew installDebug` com o emulador configurado conforme a seção HTTPS abaixo.

> Antes as telas eram um protótipo de UI estática; agora os dados vêm dos serviços (ver tabela acima).

## 🚀 Como rodar

```bash
# Build de debug
./gradlew assembleDebug

# Instalar no dispositivo/emulador conectado
./gradlew installDebug
```

Requisitos: Android Studio com SDK 37 e JDK 11+.

## 🎨 Identidade visual

- **Verde primário** `#006948` (ações) e **mint** `#85F8C4` (selo "Turismo Sustentável Oficial")
- **Fundo claro** `#F8F9FF` com azul suave em campos (`#EFF4FF`)
- Tipografia e ícones Material (Material Icons Extended)

### Configuração HTTPS e sessão (Android 1)

O build debug usa https://localhost:8443 por padrão. Com ADB, execute
adb reverse tcp:8443 tcp:8443 no dispositivo alvo. Instale o certificado público
do Kong como credencial de usuário no Android. A variante debug aceita essa CA.
A variante release usa somente as CAs do sistema e exige
-PreleaseApiBaseUrl=https://<origem-do-kong> para gerar o pacote.
Use -PapiBaseUrl=https://<origem-do-kong> para substituir a URL do debug.
A URL deve corresponder ao SAN do certificado. A sessão fica fora do backup
e da transferência de dados entre dispositivos.
