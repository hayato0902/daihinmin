/**
 * 定数定義
 * @module constants
 */

/**
 * スート記号マップ
 */
export const SUIT_SYMBOLS_MAP = {
  'S': '♠',
  'H': '♥',
  'D': '♦',
  'C': '♣',
};

/**
 * ランク配列（表示順）
 */
export const RANKS = ['3','4','5','6','7','8','9','T','J','Q','K','A','2'];

/**
 * スート配列
 */
export const SUITS = ['S','H','D','C'];

/**
 * メッセージタイプ
 */
export const MESSAGE_TYPES = {
  // 接続関連
  HELLO: 'HELLO',
  WELCOME: 'WELCOME',
  HEARTBEAT: 'HEARTBEAT',
  PONG: 'PONG',
  
  // 部屋関連
  CREATE_ROOM: 'CREATE_ROOM',
  JOIN: 'JOIN',
  JOIN_OR_CREATE: 'JOIN_OR_CREATE',
  ROOM_CREATED: 'ROOM_CREATED',
  JOINED: 'JOINED',
  PLAYER_JOINED: 'PLAYER_JOINED',
  
  // ゲーム関連
  START: 'START',
  GAME_STARTED: 'GAME_STARTED',
  PLAY: 'PLAY',
  PASS: 'PASS',
  MOVE_PLAYED: 'MOVE_PLAYED',
  MOVE_ACCEPTED: 'MOVE_ACCEPTED',
  START_REQUESTED: 'START_REQUESTED',
  START_ACKNOWLEDGED: 'START_ACKNOWLEDGED',
  
  // 状態関連
  CARDS_REMAINING: 'CARDS_REMAINING',
  FIELD_CLEARED: 'FIELD_CLEARED',
  SPECIAL_EFFECT: 'SPECIAL_EFFECT',
  PLAYER_FINISHED: 'PLAYER_FINISHED',
  GAME_FINISHED: 'GAME_FINISHED',
  FINAL_RANKINGS: 'FINAL_RANKINGS',
  PLAYER_ACTION: 'PLAYER_ACTION',
  
  // その他
  AUTO_PLAY: 'AUTO_PLAY',
  AUTO_PLAY_ENABLED: 'AUTO_PLAY_ENABLED',
  AUTO_PLAY_DISABLED: 'AUTO_PLAY_DISABLED',
  ERROR: 'ERROR',
  EVENT: 'EVENT',
};

/**
 * ログクラス名
 */
export const LOG_CLASSES = {
  CONNECTED: 'connected',
  DISCONNECTED: 'disconnected',
  ERROR: 'error',
  GAME_MESSAGE: 'game-message',
  SPECIAL_EFFECT: 'special-effect',
  PLAYER_FINISHED: 'player-finished',
  GAME_FINISHED: 'game-finished',
  FINAL_RANKINGS: 'final-rankings',
};

/**
 * 特殊効果タイプ
 */
export const SPECIAL_EFFECTS = {
  REVOLUTION: 'REVOLUTION',
  JBACK: 'JBACK',
  EIGHT_CUT: 'EIGHT_CUT',
  SEQUENCE: 'SEQUENCE',
};
