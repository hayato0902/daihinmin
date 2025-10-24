/**
 * ロギング機能
 * @module logger
 */

import { CONFIG } from '../config.js';
import { LOG_CLASSES } from './constants.js';

/**
 * ログエントリーの最大数
 */
const MAX_LOG_ENTRIES = CONFIG.LOG_MAX_ENTRIES;

/**
 * ログを出力
 * @param {string} message - ログメッセージ
 * @param {string} className - CSSクラス名
 */
export function log(message, className = '') {
  const logDiv = document.getElementById('log');
  if (!logDiv) {
    console.warn('ログ要素が見つかりません');
    return;
  }

  const time = new Date().toLocaleTimeString('ja-JP');
  const logEntry = document.createElement('div');
  logEntry.className = className;
  logEntry.textContent = `[${time}] ${message}`;
  
  logDiv.appendChild(logEntry);
  
  // ログエントリー数を制限
  while (logDiv.children.length > MAX_LOG_ENTRIES) {
    logDiv.removeChild(logDiv.firstChild);
  }
  
  // 自動スクロール
  if (CONFIG.AUTO_SCROLL_LOG) {
    logDiv.scrollTop = logDiv.scrollHeight;
  }

  // コンソールにも出力（デバッグモード時）
  if (CONFIG.ENABLE_CONSOLE_LOG) {
    const consoleMethod = className === LOG_CLASSES.ERROR ? 'error' : 'log';
    console[consoleMethod](`[${time}] ${message}`);
  }
}

/**
 * ログをクリア
 */
export function clearLog() {
  const logDiv = document.getElementById('log');
  if (logDiv) {
    logDiv.innerHTML = '';
  }
}

/**
 * エラーログ
 * @param {string} message - エラーメッセージ
 */
export function logError(message) {
  log(message, LOG_CLASSES.ERROR);
}

/**
 * 接続ログ
 * @param {string} message - 接続メッセージ
 */
export function logConnected(message) {
  log(message, LOG_CLASSES.CONNECTED);
}

/**
 * 切断ログ
 * @param {string} message - 切断メッセージ
 */
export function logDisconnected(message) {
  log(message, LOG_CLASSES.DISCONNECTED);
}

/**
 * ゲームメッセージログ
 * @param {string} message - ゲームメッセージ
 */
export function logGameMessage(message) {
  log(message, LOG_CLASSES.GAME_MESSAGE);
}

/**
 * 特殊効果ログ
 * @param {string} message - 特殊効果メッセージ
 */
export function logSpecialEffect(message) {
  log(message, LOG_CLASSES.SPECIAL_EFFECT);
}

/**
 * プレイヤー上がりログ
 * @param {string} message - プレイヤー上がりメッセージ
 */
export function logPlayerFinished(message) {
  log(message, LOG_CLASSES.PLAYER_FINISHED);
}

/**
 * ゲーム終了ログ
 * @param {string} message - ゲーム終了メッセージ
 */
export function logGameFinished(message) {
  log(message, LOG_CLASSES.GAME_FINISHED);
}

/**
 * 最終順位ログ
 * @param {string} message - 最終順位メッセージ
 */
export function logFinalRankings(message) {
  log(message, LOG_CLASSES.FINAL_RANKINGS);
}
