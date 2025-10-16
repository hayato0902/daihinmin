# Project Requirements Document（PRD）

## プロジェクト概要

**名称**：ルール変更対応 AI 搭載・大富豪アプリ  
**目的**：プレイヤーが自由にルール（条件 × 効果）を設定できる大富豪ゲームを、Java バックエンド主導で開発する。フロントエンドは Chrome ブラウザ専用で、UI と入力送信に特化。ゲーム進行・判定・ルール評価はすべてサーバで実施。

---

## 1. スコープと非機能要件

- **対象規模**：最大 3 テーブル ×4 人（計 12 人）
- **レイテンシ**：最大 500ms 程度許容（テーブルゲームとして問題なし）
- **認証**：不要（resumeToken による再接続のみ）
- **ログ永続化**：不要（メモリ上のみ）
- **ブラウザ**：Chrome のみ対応
- **可用性**：単一サーバ構成（スケールアウト非対応）

---

## 2. 技術スタックと構成

- **言語**：Java 21
- **フレームワーク**：Spring Boot 3.x
- **通信方式**：WebSocket（独自平文プロトコル、STOMP 不使用）
- **ビルドツール**：Gradle（Kotlin DSL）
- **実行環境**：ローカル or 学内サーバ（Docker 任意）

### コンポーネント構成

- **WebSocketServer**：メッセージ送受信管理
- **SessionManager**：resumeToken による再接続復元
- **RoomManager**：部屋作成・参加・開始・状態管理
- **GameEngine**：手番進行と合法手の処理
- **RuleEngine**：ルール DSL（条件 × 効果）評価

---

## 3. 通信プロトコル概要（平文）

**形式**：行区切りテキスト。`KEY=VALUE`をスペース区切り。`type`は必須。

例：

```
HELLO name=Alice resumeToken=abcd msgId=1 ts=...
WELCOME playerId=p1 resumeToken=abcd
CREATE_ROOM seats=4 ruleset=MVP
ROOM_CREATED roomId=R1
JOIN roomId=R1 name=Alice
JOINED roomId=R1 playerId=p1 seat=1
START roomId=R1
GAME_STARTED roomId=R1 dealer=p3 order=p3,p4,p1,p2
PLAY roomId=R1 move=SINGLE:8S
MOVE_ACCEPTED by=p1 move=SINGLE:8S
EVENT type=flushTrick reason=rule:8cut
STATE_SYNC state=...
ERROR code=ILLEGAL_MOVE msg="..."
```

### 再接続処理

- `resumeToken` と `playerId` を対応付け。
- 切断後の再接続では `HELLO resumeToken=...` を送信 → サーバが復元 →`WELCOME`→ 完全`STATE_SYNC`送信。

### 心拍（HEARTBEAT）

- クライアント → サーバ：15 秒ごと
- サーバ →PONG 応答、未応答 2 回で再接続を促す。

---

## 4. WebSocket 実装設計

### サーバ側

- `/ws` で 1 本の WebSocket エンドポイントを提供。
- 受信フロー：`handleTextMessage()` → パース → `type`で分岐 → 各マネージャに委譲。
- 送信：`TextMessage`で 1 行テキストを返却。
- 再接続：`SessionManager`が`resumeToken`をキーにプレイヤー復帰。

### クライアント側

- 接続：`new WebSocket("ws://localhost:8080/ws")`
- ハンドシェイク：`HELLO`送信 →`WELCOME`受信
- UI 更新：`MOVE_ACCEPTED / EVENT / STATE_SYNC`を監視
- 切断復旧：再接続 →`HELLO(resumeToken)`

---

## 5. ゲーム進行フロー

```
LOBBY → DEAL → TURN(PLAY/PASS) → TRICK_END(場流れ) → ROUND_END → RESULT
```

- 革命・縛りは TURN 中の状態フラグとして保持。
- `STATE_SYNC` に現在の状態を含めて全員に送信。

---

## 6. RuleEngine DSL 仕様（条件 × 効果）

### トリガー

- `DEAL_COMPLETE`
- `MOVE_APPLIED`

### 述語（条件）

- `anyCard(in, rank|suit|joker)`
- `countCards(in, filter)`
- `isRevolutionActive()`

### 効果

- `flushTrick`
- `setRevolution(bool)`
- `declareWinner(player)`
- `broadcast(event,payload)`

### 構造

```json
{
  "dslVersion": 1,
  "id": "rule.7cut",
  "name": "7切り",
  "trigger": "MOVE_APPLIED",
  "if": { "anyCard": { "rank": 7 } },
  "then": [{ "flushTrick": true }]
}
```

---

## 7. 受け入れ基準（DoD）

- 4 人満席 →`START`→ 対戦進行 →1 人上がり →`RESULT`
- `PLAY`に対しサーバが合法/非法を確実に判定
- `8切り`発動時：`EVENT flushTrick`送信
- 切断 → 再接続 → 手札・手番復元

---

## 8. 非ゴール（対象外）

- 認証・ランキング・観戦・ログ永続化・スケーラビリティ・TLS

---

## 9. リポジトリ構成（提案）

```
server/  # Java 21, Spring Boot, Gradle
  src/main/java/.../ws
  src/main/java/.../engine
  src/main/java/.../rules
  src/test/java/...
client/  # （任意）
  web/   # UI最小, 接続と描画のみ
specs/   # PRD, プロトコル定義, DSLスキーマ
```

---

## 10. テスト観点

- **単体**：`isLegalMove`（役成立・縛り・革命）
- **ルール**：`MOVE_APPLIED`で`8切り→flushTrick`、`countCards(2)==4→declareWinner`
- **E2E**：`HELLO→JOIN→START→PLAY→STATE_SYNC` の流れ
- **再接続**：切断 →`HELLO(resumeToken)`→`WELCOME`→`STATE_SYNC`

---

## 11. 拡張予定

- トリガー追加：`TURN_START`, `TRICK_END`, `ROUND_END`, `RECONNECT`
- 効果追加：`skipNextPlayer`, `reverseOrder`, `setSuitLock`
- AI プレイヤー導入：`GameEngine`で同一ルール評価を適用

---

**この PRD をそのまま Copilot に読み込ませることで、サーバ基盤・ルールエンジン・WebSocket 通信を正確に生成できる。**
