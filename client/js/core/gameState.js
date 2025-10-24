/**
 * gameState.js
 * ゲーム状態を一元管理するモジュール
 * 
 * グローバル変数を排除し、状態管理をカプセル化します。
 */

/**
 * ゲーム状態オブジェクト
 */
const state = {
  // WebSocket接続
  ws: null,
  
  // プレイヤー情報
  playerId: null,
  currentRoomId: null,
  resumeToken: sessionStorage.getItem('resumeToken') || null,
  
  // 手札と場の状態
  myHand: [],
  lastMove: null,
  lastMovePlayer: null,
  selectedCards: [],
  
  // プレイヤー情報
  roomPlayers: {}, // { playerId: { seat, name } }
  playerNames: {}, // { playerId: name }
  currentPlayerName: null,
  playerCardsCount: {}, // { playerId: count }
  playerActions: {}, // { playerId: { name, action } }
  
  // ゲームルール状態
  gameStatus: {
    revolution: false,
    jback: false,
    sequence: false,
  },
  
  // ゲーム制御
  isAutoPlay: false,
  gameFinished: false,
};

/**
 * WebSocket接続を設定
 * @param {WebSocket} websocket 
 */
export function setWebSocket(websocket) {
  state.ws = websocket;
}

/**
 * WebSocket接続を取得
 * @returns {WebSocket|null}
 */
export function getWebSocket() {
  return state.ws;
}

/**
 * プレイヤーIDを設定
 * @param {string} id 
 */
export function setPlayerId(id) {
  state.playerId = id;
}

/**
 * プレイヤーIDを取得
 * @returns {string|null}
 */
export function getPlayerId() {
  return state.playerId;
}

/**
 * 現在の部屋IDを設定
 * @param {string} roomId 
 */
export function setCurrentRoomId(roomId) {
  state.currentRoomId = roomId;
}

/**
 * 現在の部屋IDを取得
 * @returns {string|null}
 */
export function getCurrentRoomId() {
  return state.currentRoomId;
}

/**
 * リジュームトークンを設定
 * @param {string} token 
 */
export function setResumeToken(token) {
  state.resumeToken = token;
  if (token) {
    sessionStorage.setItem('resumeToken', token);
  } else {
    sessionStorage.removeItem('resumeToken');
  }
}

/**
 * リジュームトークンを取得
 * @returns {string|null}
 */
export function getResumeToken() {
  return state.resumeToken;
}

/**
 * 手札を設定
 * @param {Array<string>} hand 
 */
export function setMyHand(hand) {
  state.myHand = hand;
}

/**
 * 手札を取得
 * @returns {Array<string>}
 */
export function getMyHand() {
  return state.myHand;
}

/**
 * 手札から指定したカードを削除
 * @param {Array<string>} cards 
 */
export function removeCardsFromHand(cards) {
  cards.forEach(card => {
    const index = state.myHand.indexOf(card);
    if (index > -1) {
      state.myHand.splice(index, 1);
    }
  });
}

/**
 * 最後に出された手を設定
 * @param {string} move 
 * @param {string} playerId 
 */
export function setLastMove(move, playerId) {
  state.lastMove = move;
  state.lastMovePlayer = playerId;
}

/**
 * 最後に出された手を取得
 * @returns {{move: string|null, playerId: string|null}}
 */
export function getLastMove() {
  return {
    move: state.lastMove,
    playerId: state.lastMovePlayer,
  };
}

/**
 * 場をクリア
 */
export function clearField() {
  state.lastMove = null;
  state.lastMovePlayer = null;
}

/**
 * 選択中のカード配列を取得
 * @returns {Array<string>}
 */
export function getSelectedCards() {
  return state.selectedCards;
}

/**
 * 選択中のカード配列を設定
 * @param {Array<string>} cards 
 */
export function setSelectedCards(cards) {
  state.selectedCards = cards;
}

/**
 * カードの選択状態をトグル
 * @param {string} card 
 */
export function toggleCardSelection(card) {
  const index = state.selectedCards.indexOf(card);
  if (index > -1) {
    state.selectedCards.splice(index, 1);
  } else {
    state.selectedCards.push(card);
  }
}

/**
 * 選択をクリア
 */
export function clearSelection() {
  state.selectedCards = [];
}

/**
 * 部屋のプレイヤー情報を追加/更新
 * @param {string} playerId 
 * @param {Object} playerInfo - { seat, name }
 */
export function setRoomPlayer(playerId, playerInfo) {
  state.roomPlayers[playerId] = playerInfo;
  if (playerInfo.name) {
    state.playerNames[playerId] = playerInfo.name;
  }
}

/**
 * 部屋のプレイヤー情報を取得
 * @returns {Object}
 */
export function getRoomPlayers() {
  return state.roomPlayers;
}

/**
 * プレイヤー名を設定
 * @param {string} playerId 
 * @param {string} name 
 */
export function setPlayerName(playerId, name) {
  state.playerNames[playerId] = name;
}

/**
 * プレイヤー名を取得
 * @param {string} playerId 
 * @returns {string}
 */
export function getPlayerName(playerId) {
  if (!playerId) return null;
  if (state.playerNames[playerId]) {
    return state.playerNames[playerId];
  }
  if (state.roomPlayers[playerId]) {
    return state.roomPlayers[playerId].name;
  }
  return playerId;
}

/**
 * 現在のプレイヤー名を設定
 * @param {string} name 
 */
export function setCurrentPlayerName(name) {
  state.currentPlayerName = name;
}

/**
 * 現在のプレイヤー名を取得
 * @returns {string|null}
 */
export function getCurrentPlayerName() {
  return state.currentPlayerName;
}

/**
 * プレイヤーのカード枚数を設定
 * @param {string} playerId 
 * @param {number} count 
 */
export function setPlayerCardsCount(playerId, count) {
  state.playerCardsCount[playerId] = count;
}

/**
 * プレイヤーのカード枚数を取得
 * @param {string} playerId 
 * @returns {number}
 */
export function getPlayerCardsCount(playerId) {
  return state.playerCardsCount[playerId] || 0;
}

/**
 * 全プレイヤーのカード枚数を取得
 * @returns {Object}
 */
export function getAllPlayerCardsCount() {
  return state.playerCardsCount;
}

/**
 * プレイヤーの行動を設定
 * @param {string} playerId 
 * @param {Object} action - { name, action }
 */
export function setPlayerAction(playerId, action) {
  state.playerActions[playerId] = action;
}

/**
 * プレイヤーの行動を取得
 * @returns {Object}
 */
export function getPlayerActions() {
  return state.playerActions;
}

/**
 * ゲーム状態を更新
 * @param {Object} status - { revolution, jback, sequence }
 */
export function updateGameStatus(status) {
  if (status.revolution !== undefined) {
    state.gameStatus.revolution = status.revolution;
  }
  if (status.jback !== undefined) {
    state.gameStatus.jback = status.jback;
  }
  if (status.sequence !== undefined) {
    state.gameStatus.sequence = status.sequence;
  }
}

/**
 * ゲーム状態を取得
 * @returns {Object}
 */
export function getGameStatus() {
  return state.gameStatus;
}

/**
 * 自動プレイ状態を設定
 * @param {boolean} enabled 
 */
export function setAutoPlay(enabled) {
  state.isAutoPlay = enabled;
}

/**
 * 自動プレイ状態を取得
 * @returns {boolean}
 */
export function isAutoPlayEnabled() {
  return state.isAutoPlay;
}

/**
 * ゲーム終了フラグを設定
 * @param {boolean} finished 
 */
export function setGameFinished(finished) {
  state.gameFinished = finished;
}

/**
 * ゲーム終了フラグを取得
 * @returns {boolean}
 */
export function isGameFinished() {
  return state.gameFinished;
}

/**
 * ゲーム状態を初期化（新規ゲーム開始時）
 */
export function resetGameState() {
  state.myHand = [];
  state.lastMove = null;
  state.lastMovePlayer = null;
  state.selectedCards = [];
  state.currentPlayerName = null;
  state.playerCardsCount = {};
  state.playerActions = {};
  state.gameStatus = {
    revolution: false,
    jback: false,
    sequence: false,
  };
  state.isAutoPlay = false;
  state.gameFinished = false;
}

/**
 * 状態オブジェクト全体を取得（デバッグ用）
 * @returns {Object}
 */
export function getState() {
  return state;
}
